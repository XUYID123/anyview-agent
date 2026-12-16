"""Bounded specialist review workflow with adaptive, corrective, and reflective RAG."""
# 角色子图：按问题复杂度选择检索策略，必要时补查知识并修订一次，输出带来源的候选结论。

import re
from typing import Any, TypedDict

from langchain_core.messages import HumanMessage, SystemMessage
from langgraph.graph import END, START, StateGraph

from app.agent.prompts import SYSTEM_PROMPT
from app.agent.schemas import CritiqueResult, RetrievalGrade
from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse, RagTrace
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.schemas import KnowledgeSource
from app.model.deepseek import DeepSeekModel
from app.observability.review_trace import traced


# 固定三个关注方向；并发风险归入 performance，三个角色共享相同模型和子图模板。
ROLES = ("correctness", "security", "performance")
ROLE_PREFIX = {"correctness": "COR", "security": "SEC", "performance": "PER"}
ROLE_INSTRUCTIONS = {
    "correctness": "检查逻辑正确性、边界输入和失败用例，只报告可由代码或输出支持的问题。",
    "security": "检查输入处理、危险 API、敏感信息及越权风险；只报告具体代码路径上的风险。",
    "performance": "检查算法复杂度、资源使用和并发风险；未执行程序，不声称实测性能。",
}


# 单角色临时状态：query/route 控制检索，sources/trace 保留证据，draft/critique 和计数限制修订。
class SpecialistState(TypedDict, total=False):
    request: dict[str, Any]
    memory_context: str
    knowledge_versions: dict[str, str]
    role: str
    query: str
    route: str
    sources: list[dict[str, Any]]
    trace: list[dict[str, Any]]
    draft: dict[str, Any]
    critique: dict[str, Any]
    self_retries: int
    corrective_used: bool
    result: dict[str, Any]


# 三个角色共用的审核流程模板，实际职责由 role 指令区分。
class SpecialistWorkflow:
    # 编译可复用的角色子图，配置条件边和最多一次的自检修订；子图不单独使用 Checkpointer。
    def __init__(self, model: DeepSeekModel, knowledge: KnowledgeRegistry) -> None:
        self.model = model
        self.knowledge = knowledge
        workflow = StateGraph(SpecialistState)
        for name, func in (
            ("plan", self._plan), ("retrieve", self._retrieve),
            ("grade", self._grade), ("corrective", self._corrective),
            ("draft", self._draft), ("self_check", self._self_check),
            ("self_retrieve", self._self_retrieve), ("revise", self._revise),
            ("finish", self._finish),
        ):
            workflow.add_node(name, traced("node", f"specialist.{name}")(func))
        workflow.add_edge(START, "plan")
        # 条件边根据状态返回下个节点名：初始路由、检索相关性和自检结果决定实际执行路径。
        workflow.add_conditional_edges("plan", lambda s: "draft" if s["route"] == "none" else "retrieve")
        workflow.add_edge("retrieve", "grade")
        workflow.add_conditional_edges("grade", lambda s: "draft" if s["critique"]["retrieval_relevant"] else "corrective")
        workflow.add_edge("corrective", "draft")
        workflow.add_edge("draft", "self_check")
        workflow.add_conditional_edges("self_check", self._after_self_check)
        workflow.add_edge("self_retrieve", "revise")
        workflow.add_edge("revise", "self_check")
        workflow.add_edge("finish", END)
        self.graph = workflow.compile()

    # 为一次角色审核初始化请求、历史、快照、来源和计数器；运行子图并提取 result。
    async def run(self, request: CodeReviewRequest, role: str, memory_context: str,
                  knowledge_versions: dict[str, str]) -> dict[str, Any]:
        state = await self.graph.ainvoke({
            "request": request.model_dump(mode="json"), "role": role,
            "memory_context": memory_context, "knowledge_versions": knowledge_versions,
            "sources": [], "trace": [], "self_retries": 0, "corrective_used": False,
        })
        return state["result"]

    # 根据编译错误、文件数、用例数、调用链和代码长度选 none/single/iterative，并记录路由原因。
    def _plan(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        query = self._knowledge_query(request, state["role"])
        # 规则优先识别局部编译错误；none 跳过初次检索，后续自检仍允许补查。
        if (request.compile_output and re.search(r"syntax|expected|not declared|cannot find symbol|编译错误", request.compile_output, re.I)
                and not request.failed_cases and not request.call_chain and len(request.files) <= 1):
            route, reason = "none", "局部编译错误可先依据代码与编译输出判断"
        elif len(request.files) > 1 or len(request.failed_cases) > 1 or request.call_chain or (sum(len(f.content) for f in request.files) if request.files else len(request.code)) > 4_000:
            route, reason = "iterative", "跨文件、多个失败用例或较长代码需要分步查证"
        else:
            route, reason = "single", "常规问题使用单次知识检索"
        return {
            "query": query, "route": route,
            "trace": self._trace(state, "adaptive", route, reason, "adaptive"),
        }

    # 在固定 adaptive 快照上检索一条或最多两条查询，将去重后的来源和过程轨迹写回状态。
    async def _retrieve(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        queries = [state["query"]]
        # 第二条 query 取题目、失败输出和调用链，不是根据首轮检索结果动态改写问题。
        if state["route"] == "iterative":
            second = " ".join(filter(None, [request.question_content[:1000],
                " ".join(f"{c.expected} {c.actual}" for c in request.failed_cases)[:1500],
                " ".join(request.call_chain)[:500]]))
            if second and second != state["query"]:
                queries.append(second)
        sources = list(state["sources"])
        # 最多检索两次，始终使用准备阶段固定的版本；每次命中都按片段身份去重。
        for query in queries[:2]:
            found = await self.knowledge["adaptive"].search(
                query, request.language, self.knowledge["adaptive"].top_k,
                state["knowledge_versions"]["adaptive"],
            )
            sources = self._append_sources(sources, found, state["role"])
        return {"sources": sources, "trace": self._trace(state, "retrieve", state["route"],
            f"检索 {len(queries[:2])} 次，得到 {len(sources)} 个去重片段", "adaptive", sources)}

    # 让模型判断召回片段是否帮助回答本轮 query；没有片段时直接判不相关，触发纠错分支。
    async def _grade(self, state: SpecialistState) -> dict[str, Any]:
        sources = [KnowledgeSource.model_validate(item) for item in state["sources"]]
        grade = await self.model.grade_retrieval(state["query"], sources) if sources else RetrievalGrade(relevant=False, reason="没有检索结果")
        return {
            "critique": {"retrieval_relevant": grade.relevant, "reason": grade.reason},
            "trace": self._trace(state, "grade", "pass" if grade.relevant else "corrective",
                                 grade.reason, "adaptive", state["sources"]),
        }

    # 查询中补入修复与边界关键词，从独立纠错库补检索并评分；不足时仍保留限制轨迹继续生成。
    async def _corrective(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        # 纠错库用于补充修复案例；旧的弱相关来源仍保留，评分不足会记入轨迹而不是直接拒答。
        query = (state["query"] + " 错误原因 修复方式 边界条件")[:5000]
        found = await self.knowledge["corrective"].search(
            query, request.language, self.knowledge["corrective"].top_k,
            state["knowledge_versions"]["corrective"],
        )
        sources = self._append_sources(state["sources"], found, state["role"])
        grade = await self.model.grade_retrieval(query, found) if found else RetrievalGrade(relevant=False, reason="纠错库没有匹配内容")
        return {
            "sources": sources, "corrective_used": True,
            "trace": self._trace(state, "corrective", "pass" if grade.relevant else "insufficient",
                                 grade.reason, "corrective", sources),
        }

    # 把请求、角色指令、历史和知识来源组成消息，调用模型生成符合响应契约的候选结论。
    async def _draft(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        sources = [KnowledgeSource.model_validate(item) for item in state["sources"]]
        draft = await self.model.review(self._messages(request, state["role"], state["memory_context"], sources))
        return {"draft": draft.model_dump(mode="json")}

    # 对每条诊断和建议检查证据支持性；没有候选时跳过模型调用，记录需要修订的条数。
    async def _self_check(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        draft = CodeReviewResponse.model_validate(state["draft"])
        sources = [KnowledgeSource.model_validate(item) for item in state["sources"]]
        # 仅在有结论时支付自检调用成本；自检输入是文本，未同时传入生成时使用的图片。
        if draft.diagnoses or draft.suggestions:
            critique = await self.model.critique(self._review_text(request, ""), draft, sources)
        else:
            critique = CritiqueResult()
        unsupported = [item for item in critique.items if not item.supported]
        return {
            "critique": {"items": [item.model_dump(mode="json") for item in critique.items]},
            "trace": self._trace(state, "self_check", "revise" if unsupported else "pass",
                                 f"{len(unsupported)} 项候选结论缺少充分依据", "self", sources),
        }

    # 根据不足项及修订计数决定结束、直接修订或先补查知识；最多允许一轮修订。
    @staticmethod
    def _after_self_check(state: SpecialistState) -> str:
        unsupported = [item for item in state["critique"].get("items", []) if not item["supported"]]
        # 终止条件：没有不足项或已经修订一次，保证不会无限补检索和反思。
        if not unsupported or state["self_retries"] >= 1:
            return "finish"
        return "self_retrieve" if any(item["needs_knowledge"] for item in unsupported) else "revise"

    # 补查审核证据规则；规则仍不相关且尚未用纠错库时，再补一次纠错来源。
    async def _self_retrieve(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        query = (state["query"] + " 代码审核规则 证据要求")[:5000]
        found = await self.knowledge["self"].search(
            query, request.language, self.knowledge["self"].top_k,
            state["knowledge_versions"]["self"],
        )
        sources = self._append_sources(state["sources"], found, state["role"])
        trace = self._trace(state, "self_retrieve", "retrieved", f"得到 {len(found)} 个自检规则片段", "self", sources)
        grade = await self.model.grade_retrieval(query, found) if found else RetrievalGrade(relevant=False, reason="自检库没有匹配内容")
        corrected = False
        # 自检规则不足时最多补用纠错库；corrective_used 防止重复触发同类补查。
        if not grade.relevant and not state.get("corrective_used", False):
            extra = await self.knowledge["corrective"].search(
                query, request.language, self.knowledge["corrective"].top_k,
                state["knowledge_versions"]["corrective"],
            )
            sources = self._append_sources(sources, extra, state["role"])
            corrected = True
            trace.append(RagTrace(agent=state["role"], stage="corrective", trigger="self_evidence_weak",
                knowledge_base="corrective", snapshot_version=state["knowledge_versions"]["corrective"],
                citation_ids=[s["citation_id"] for s in sources if s["knowledge_base"] == "corrective"],
                detail=grade.reason).model_dump(mode="json"))
        return {"sources": sources, "trace": trace,
                "corrective_used": state.get("corrective_used", False) or corrected}

    # 把证据不足的原因加入提示，重新生成候选，并增加修订计数；并非直接修改用户源码。
    async def _revise(self, state: SpecialistState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        sources = [KnowledgeSource.model_validate(item) for item in state["sources"]]
        feedback = "\n".join(item["reason"] for item in state["critique"].get("items", []) if not item["supported"])
        draft = await self.model.review(self._messages(request, state["role"], state["memory_context"], sources,
            feedback=f"上一版诊断存在证据不足：{feedback[:2500]}。请修订或删除无依据结论。"))
        return {"draft": draft.model_dump(mode="json"), "self_retries": state["self_retries"] + 1}

    # 仅保留合法引用；自检不支持的诊断降为待验证，不支持的建议删除，打包角色结果与轨迹。
    def _finish(self, state: SpecialistState) -> dict[str, Any]:
        response = CodeReviewResponse.model_validate(state["draft"])
        critique = {(item["kind"], item["index"]): item for item in state["critique"].get("items", [])}
        allowed = {item["citation_id"] for item in state["sources"]}
        invalid = False
        supported_suggestions = []
        # 逐项依据自检表核对；诊断保留但可降级，建议必须明确获得支持才输出。
        for kind, findings in (("diagnosis", response.diagnoses), ("suggestion", response.suggestions)):
            for index, finding in enumerate(findings):
                refs = list(dict.fromkeys(ref for ref in finding.knowledge_ids if ref in allowed))
                bad_refs = any(ref not in allowed for ref in finding.knowledge_ids)
                invalid |= bad_refs
                finding.knowledge_ids = refs
                if kind == "diagnosis":
                    finding.agent = state["role"]
                    supported = critique.get((kind, index), {}).get("supported", False)
                    # verified 是模型自检支持且引用编号合法，不表示真实执行通过；待验证置信度上限是程序约定。
                    finding.status = "verified" if supported and not bad_refs else "unverified"
                    if finding.status == "unverified":
                        finding.confidence = min(finding.confidence, 0.4)
                else:
                    finding.agent = state["role"]
                    if critique.get((kind, index), {}).get("supported", False) and not bad_refs:
                        supported_suggestions.append(finding)
        response.suggestions = supported_suggestions
        if invalid:
            response.limitations += " 已移除不存在的知识引用。"
        return {"result": {
            "response": response.model_dump(mode="json"),
            "knowledge_sources": state["sources"], "rag_trace": state["trace"],
        }}

    # 按知识库、快照和片段 ID 去重；给新来源加角色/库前缀，避免并行角色的引用编号冲突。
    @staticmethod
    def _append_sources(existing: list[dict[str, Any]], found: list[KnowledgeSource], role: str) -> list[dict[str, Any]]:
        items = list(existing)
        # 来源去重键包含库和版本，避免不同库的相同片段编号发生碰撞。
        seen = {(item["knowledge_base"], item["snapshot_version"], item["chunk_id"]) for item in items}
        for source in found:
            key = (source.knowledge_base, source.snapshot_version, source.chunk_id)
            if key in seen:
                continue
            seen.add(key)
            prefix = {"adaptive": "A", "corrective": "C", "self": "S"}[source.knowledge_base]
            copy = source.model_copy(update={"citation_id": f"{ROLE_PREFIX[role]}-{prefix}{len(items) + 1}"})
            items.append(copy.model_dump(mode="json"))
        return items

    # 保留已有轨迹，追加本阶段的角色、触发原因、知识版本和该库引用编号。
    @staticmethod
    def _trace(state: SpecialistState, stage: str, trigger: str, detail: str, mode: str,
               sources: list[dict[str, Any] | KnowledgeSource] | None = None) -> list[dict[str, Any]]:
        source_items = [KnowledgeSource.model_validate(item) for item in (sources or [])]
        entry = RagTrace(agent=state["role"], stage=stage, trigger=trigger, detail=detail,
            knowledge_base=mode, snapshot_version=state["knowledge_versions"][mode],
            citation_ids=[item.citation_id for item in source_items if item.knowledge_base == mode])
        return [*state.get("trace", []), entry.model_dump(mode="json")]

    # 优先使用错误输出、题目、用例和调用链，否则取代码样本；加角色与语言并截断查询长度。
    @staticmethod
    def _knowledge_query(request: CodeReviewRequest, role: str) -> str:
        values = [request.compile_output, request.run_output, request.question_content,
                  " ".join(f"{c.expected} {c.actual}" for c in request.failed_cases),
                  " ".join(request.call_chain)]
        code_sample = request.code[:2000] if not request.files else " ".join(item.content[:1000] for item in request.files[:2])
        query = " ".join(value for value in values if value).strip() or code_sample
        return f"{role} {request.language} {query}"[:5000]

    # 把单文件或多文件、历史、题目、输出及失败用例组织为文本；字符截断意味着超长输入可能不完整。
    @staticmethod
    def _review_text(request: CodeReviewRequest, memory_context: str) -> str:
        files = request.files or []
        if not files:
            file_text = f"文件 {request.source_path}:\n```{request.language}\n{request.code}\n```"
        else:
            # 多文件文本全部提供给生成模型，changed 只作为提示标记，不负责截取修改行。
            file_text = "\n\n".join(f"文件 {f.path} (changed={f.changed}):\n```{request.language}\n{f.content}\n```" for f in files)
        cases = "\n".join(f"- input={c.input}; expected={c.expected}; actual={c.actual}" for c in request.failed_cases)
        return (f"历史上下文：\n{memory_context or '无'}\n\n题目：{request.question_content or '未提供'}\n"
                f"语言：{request.language}\n代码版本：{request.revision or '由服务端计算'}\n"
                f"调用链：{' -> '.join(request.call_chain) or '未提供'}\n{file_text[:70000]}\n"
                f"编译输出：{request.compile_output or '无'}\n运行输出：{request.run_output or '无'}\n"
                f"失败用例：{cases or '无'}")[:100000]

    # 生成系统指令和用户消息；正文加入来源与修订反馈，图片以 image_url 块传给生成模型。
    def _messages(self, request: CodeReviewRequest, role: str, memory_context: str,
                  sources: list[KnowledgeSource], feedback: str = "") -> list[Any]:
        content: list[dict[str, Any]] = [{"type": "text", "text": (
            self._review_text(request, memory_context) + "\n\n相关知识：\n"
            + self.knowledge["adaptive"].format_context(sources)
            + "\n\n" + feedback
            + "\n请给出该审核领域的候选诊断，逐项标注文件和行号、触发条件、代码依据、修改建议及引用编号。"
        )}]
        # 图片只加入生成消息；这些输入是否可由供应商处理取决于实际模型能力。
        for image in request.images:
            content.append({"type": "image_url", "image_url": {"url": str(image.url), "detail": image.detail}})
        return [SystemMessage(content=SYSTEM_PROMPT + "\n" + ROLE_INSTRUCTIONS[role]), HumanMessage(content=content)]
