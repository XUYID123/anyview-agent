"""历史三角色审核图；默认 API 已切换到 app.tutoring.workflow，仅保留实验与旧回归。"""
# 审核主图：准备同一份版本化上下文，运行三个并行角色，再仲裁并更新会话记忆。

from hashlib import sha256
import json
from typing import Any, TypedDict
from uuid import uuid4

from langgraph.checkpoint.base import BaseCheckpointSaver
from langgraph.graph import END, START, StateGraph

from app.agent.memory import HybridMemoryManager
from app.agent.specialist import ROLES, SpecialistWorkflow
from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse, Diagnosis, Suggestion
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.schemas import KnowledgeSource
from app.model.deepseek import DeepSeekModel
from app.observability.review_trace import traced


# 主图状态字段：request 是完整本轮输入；summary/turns 为历史；三个 result 是并行分支独立输出。
class ReviewState(TypedDict, total=False):
    request: dict[str, Any]
    review_id: str
    summary: str
    turns: list[dict[str, Any]]
    code_version: str
    knowledge_versions: dict[str, str]
    changed_files: list[str]
    correctness_result: dict[str, Any]
    security_result: dict[str, Any]
    performance_result: dict[str, Any]
    response: dict[str, Any]


# 面向接口的审核协调器：持久化主图负责组织角色结果，不直接编译或执行用户程序。
class CodeReviewAgent:
    # 注入模型、记忆、知识库和持久化组件；建立准备 → 三角色并行 → 仲裁 → 更新记忆的主图。
    def __init__(self, model: DeepSeekModel, memory: HybridMemoryManager,
                 knowledge: KnowledgeRegistry, checkpointer: BaseCheckpointSaver) -> None:
        self._model = model
        self.memory = memory
        self.knowledge = knowledge
        self.specialist = SpecialistWorkflow(model, knowledge)
        # 定义节点及有向边：三个角色从同一准备节点出发，下一阶段才汇总它们的结果。
        workflow = StateGraph(ReviewState)
        workflow.add_node("prepare_context", traced("node", "main.prepare_context")(self._prepare_context))
        for role in ROLES:
            workflow.add_node(role, traced("node", f"main.{role}")(self._role_node(role)))
        workflow.add_node("arbitrate", traced("node", "main.arbitrate")(self._arbitrate))
        workflow.add_node("update_memory", traced("node", "main.update_memory")(self._update_memory))
        workflow.add_edge(START, "prepare_context")
        for role in ROLES:
            workflow.add_edge("prepare_context", role)
            workflow.add_edge(role, "arbitrate")
        workflow.add_edge("arbitrate", "update_memory")
        workflow.add_edge("update_memory", END)
        # 编译时挂接持久化器；主图状态（包括 request 源码）会进入会话检查点。
        self.graph = workflow.compile(checkpointer=checkpointer)

    # 选择会话键并异步运行主图；将持久化状态中的响应还原为对外对象，补上 thread_id。
    async def review(self, request: CodeReviewRequest) -> CodeReviewResponse:
        thread_id = request.thread_id or self._default_thread_id(request)
        result = await self.graph.ainvoke(
            {"request": request.model_dump(mode="json")},
            config={"configurable": {"thread_id": thread_id}},
        )
        response = CodeReviewResponse.model_validate(result["response"])
        response.thread_id = thread_id
        return response

    # 从请求计算源码内容哈希并固定三套审核知识快照，返回本轮需要写回主图的状态字段。
    def _prepare_context(self, state: ReviewState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        files = request.files or []
        # 多文件按路径排序再求哈希，使相同文件集合不因提交顺序不同而改变版本。
        if files:
            payload = [(item.path, item.content) for item in sorted(files, key=lambda item: item.path)]
            changed = [item.path for item in files if item.changed]
        else:
            payload = [(request.source_path, request.code)]
            changed = [request.source_path]
        # 代码版本只由路径和源码决定；本轮知识版本另行固定，避免更新资料导致引用混用。
        code_hash = sha256(json.dumps(payload, ensure_ascii=False).encode("utf-8")).hexdigest()
        return {
            "review_id": request.request_id or uuid4().hex,
            "code_version": code_hash,
            "knowledge_versions": self.knowledge.snapshot_versions(),
            "changed_files": changed,
        }

    # 为指定角色创建节点闭包；每个节点读取相同上下文，但只写自己的结果字段，避免并行写冲突。
    def _role_node(self, role: str):
        # 还原请求、组合历史摘要和近期记录，调用角色子图；结果写入对应的 role_result。
        async def run(state: ReviewState) -> dict[str, Any]:
            request = CodeReviewRequest.model_validate(state["request"])
            context = self.memory.build_context(state.get("summary", ""), state.get("turns", []))
            result = await self.specialist.run(request, role, context, state["knowledge_versions"])
            return {f"{role}_result": result}
        return run

    # 合并三角色输出，核验来源，再用模型选候选并执行文件/行号/引用规则检查，返回最终响应。
    async def _arbitrate(self, state: ReviewState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        role_results = [state[f"{role}_result"] for role in ROLES]
        sources = {}
        trace = []
        candidates = []
        suggestions = []
        limitations = []
        # 收集各角色候选、建议、限制、来源和轨迹；候选 ID 由程序分配以便仲裁选择。
        for role, result in zip(ROLES, role_results):
            response = CodeReviewResponse.model_validate(result["response"])
            for index, finding in enumerate(response.diagnoses):
                candidates.append({"id": f"{role}:{index}", "finding": finding.model_dump(mode="json")})
            suggestions.extend(response.suggestions)
            if response.limitations.strip():
                limitations.append(f"{role}: {response.limitations.strip()}")
            for item in result["knowledge_sources"]:
                source = KnowledgeSource.model_validate(item)
                sources[source.citation_id] = source
            trace.extend(result["rag_trace"])

        # 核对来源属于固定快照且内容一致；存在真实引用不等于该引用语义上支持诊断。
        valid_sources = {key: source for key, source in sources.items()
                         if self.knowledge.validate_source(source, state["knowledge_versions"])}
        if len(valid_sources) != len(sources):
            limitations.append("已移除快照或内容校验失败的知识来源。")

        # 有候选才请求仲裁；过滤模型输出的不存在 ID，并把冲突或弱证据候选留为待验证。
        if candidates:
            plan = await self._model.arbitrate(candidates)
            candidate_ids = {item["id"] for item in candidates}
            keep = [item for item in plan.keep_ids if item in candidate_ids]
            uncertain = [item for item in plan.uncertain_ids if item in candidate_ids and item not in keep]
            selected = set(keep + uncertain)
            summary = plan.summary or f"完成 {len(ROLES)} 个审核领域的分析。"
        else:
            keep, uncertain, selected = [], [], set()
            summary = "未发现具备充分依据的代码问题。"

        # 建立路径到本轮源码的映射，供后续行号和文件范围检查。
        file_map = {item.path: item.content for item in request.files} if request.files else {request.source_path: request.code}
        diagnoses = []
        seen_issue_keys: dict[tuple[str, int | None, str, str], Diagnosis] = {}
        for item in candidates:
            if item["id"] not in selected:
                continue
            finding = Diagnosis.model_validate(item["finding"])
            if not finding.file_path and len(file_map) == 1:
                finding.file_path = next(iter(file_map))
            code = file_map.get(finding.file_path)
            # 检查定位是否落在现有文件中；这只证明行号合法，不证明 evidence 对应那段源码。
            valid_line = code is not None and finding.line is not None and 1 <= finding.line <= len(code.splitlines())
            if finding.end_line is not None and valid_line:
                # 检查定位是否落在现有文件中；这只证明行号合法，不证明 evidence 对应那段源码。
                valid_line = finding.line <= finding.end_line <= len(code.splitlines())
            refs = list(dict.fromkeys(ref for ref in finding.knowledge_ids if ref in valid_sources))
            valid_refs = len(refs) == len(finding.knowledge_ids)
            finding.knowledge_ids = refs
            # 先记录必填解释是否完整，再补默认提示；补了占位文字仍要降级原本不完整的诊断。
            complete = bool(finding.trigger_condition.strip() and finding.suggested_fix.strip())
            if not finding.trigger_condition.strip():
                finding.trigger_condition = "需补充可复现的输入或状态"
            if not finding.suggested_fix.strip():
                finding.suggested_fix = "先确认触发路径，再针对原因修改代码"
            if item["id"] in uncertain or not valid_line or not valid_refs or not complete:
                finding.status = "unverified"
            if finding.status == "unverified":
                finding.confidence = min(finding.confidence, 0.4)
            # 按路径、行号、类别和去空白后的原因去重，重复条目合并知识引用。
            issue_key = (finding.file_path, finding.line, finding.category.lower(), "".join(finding.reason.lower().split()))
            if issue_key in seen_issue_keys:
                previous = seen_issue_keys[issue_key]
                previous.knowledge_ids = list(dict.fromkeys([*previous.knowledge_ids, *finding.knowledge_ids]))
                if finding.status == "verified":
                    previous.status = "verified"
                    previous.confidence = max(previous.confidence, finding.confidence)
                continue
            seen_issue_keys[issue_key] = finding
            diagnoses.append(finding)

        # 建议按 action 去重并过滤非法引用；此处没有模型级的建议冲突仲裁。
        final_suggestions = []
        seen_actions = set()
        for suggestion in suggestions:
            refs = list(dict.fromkeys(ref for ref in suggestion.knowledge_ids if ref in valid_sources))
            if len(refs) != len(suggestion.knowledge_ids):
                continue
            key = suggestion.action.strip().lower()
            if key and key not in seen_actions:
                seen_actions.add(key)
                suggestion.knowledge_ids = refs
                final_suggestions.append(suggestion)

        if any(item.status == "unverified" for item in diagnoses):
            limitations.append("部分诊断缺少可核对的代码行号或充分依据，已标为待验证。")
        # 统一构造响应；当前没有汇总角色分支的 tests_to_try，因此该字段使用默认值。
        response = CodeReviewResponse(
            summary=summary, diagnoses=diagnoses, suggestions=final_suggestions,
            review_id=state["review_id"],
            limitations=" ".join(limitations), code_version=state["code_version"],
            knowledge_versions=state["knowledge_versions"], rag_trace=trace,
            knowledge_sources=list(valid_sources.values()), agent_count=len(ROLES),
        )
        return {"response": response.model_dump(mode="json")}

    # 追加本轮精简诊断记录，必要时请求模型压缩旧历史；返回新的摘要和近期记录。
    async def _update_memory(self, state: ReviewState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        summary = state.get("summary", "")
        turns = list(state.get("turns", []))
        turns.append(self.memory.build_turn(
            exercise_id=request.exercise_id,
            language=request.language,
            response=state["response"],
            error_hint=request.compile_output or request.run_output,
        ))
        summary, turns = await self.memory.compact_if_needed(summary, turns)
        return {"summary": summary, "turns": turns}

    # 有学生编号时按学生和练习隔离会话；匿名请求用随机键，避免意外共享历史。
    @staticmethod
    def _default_thread_id(request: CodeReviewRequest) -> str:
        if request.student_id is not None:
            return f"student:{request.student_id}:exercise:{request.exercise_id}"
        return f"anonymous:exercise:{request.exercise_id}:{uuid4()}"
