"""确定性教学主图：常规 RAG + 一次诊断，按需执行一次受限 ReAct/Agentic RAG。"""

import asyncio
from dataclasses import dataclass, field
from hashlib import sha256
import json
from typing import Any, Protocol, Sequence, TypedDict
from uuid import uuid4
from weakref import WeakValueDictionary

from langchain_core.exceptions import OutputParserException
from langchain_core.messages import BaseMessage
from langgraph.checkpoint.base import BaseCheckpointSaver
from langgraph.graph import END, START, StateGraph
from openai import APIError
from pydantic import ValidationError

from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse, Diagnosis, RagTrace, Suggestion
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.schemas import KnowledgeSource
from app.observability.langsmith_tracing import LangSmithTracing
from app.observability.review_trace import event, traced
from app.settings import Settings
from app.tutoring.feedback import SandboxFeedbackParser
from app.tutoring.knowledge import QuestionKnowledge, QuestionKnowledgeProvider, TutoringRetriever
from app.tutoring.policy import TeachingPolicy
from app.tutoring.prompts import TutoringPromptBuilder, build_submission_diff
from app.tutoring.schemas import DiagnosisDecision, ErrorType, FeedbackSummary, HintPlan, TutoringResponse


class TutoringModel(Protocol):
    """模型业务接口；测试替身与 DeepSeek 适配器都只需要实现这一方法。"""

    async def diagnose_tutoring(self, messages: Sequence[BaseMessage]) -> DiagnosisDecision:
        ...


# 所有瞬态字段在 prepare 重置，只有 history 跨轮保留，避免新作业误用旧决定或引用。
class TutoringState(TypedDict, total=False):
    request: dict[str, Any]
    review_id: str
    code_version: str
    knowledge_versions: dict[str, str]
    feedback: dict
    question: dict | None
    context: dict
    sources: list[dict]
    history: list[dict]
    last_files: list[dict[str, str]]
    hint_level: int
    decision: dict
    model_calls: int
    tool_steps: int
    error_kind: str
    http_status: int
    response: dict
    events: list[dict]
    limitations: list[str]


@dataclass
class ReviewOutcome:
    """内部可追溯结果；前端五字段响应与诊断过程/引用严格分开。"""

    response: TutoringResponse
    review_id: str
    thread_id: str
    http_status: int = 200
    code_version: str = ""
    knowledge_versions: dict[str, str] = field(default_factory=dict)
    sources: list[KnowledgeSource] = field(default_factory=list)
    decision: DiagnosisDecision | None = None
    events: list[dict] = field(default_factory=list)
    limitations: list[str] = field(default_factory=list)
    # 可选云端根追踪 ID；不加入学生五字段 JSON，HTTP 层通过响应头提供。
    langsmith_run_id: str = ""


class TutoringServiceError(RuntimeError):
    """兼容旧接口的服务故障；HTTP 状态来自确定性映射，不暴露供应商正文。"""

    def __init__(self, outcome: ReviewOutcome) -> None:
        self.outcome = outcome
        super().__init__(outcome.response.error_type.value)


class HomeworkReviewService:
    """核心编排器只依赖业务组件，不拥有沙箱、不调用旧 SpecialistWorkflow。"""

    def __init__(self, model: TutoringModel, knowledge: KnowledgeRegistry,
                 checkpointer: BaseCheckpointSaver, settings: Settings,
                 questions: QuestionKnowledgeProvider | None = None,
                 tracing: LangSmithTracing | None = None) -> None:
        self.model, self.settings = model, settings
        # 应用生命周期传入共享客户端；测试或内部直接调用也可独立构建关闭状态的观察器。
        self.tracing = tracing or LangSmithTracing(settings)
        self.feedback_parser = SandboxFeedbackParser()
        self.questions = questions or QuestionKnowledgeProvider(settings.tutoring_question_path)
        self.retriever = TutoringRetriever(knowledge, settings.tutoring_rag_top_k, settings.tutoring_initial_rerank)
        self.prompts, self.policy = TutoringPromptBuilder(settings), TeachingPolicy()
        # 弱引用避免每个匿名会话永久占用一把锁；当前请求持有强引用保证锁不会中途消失。
        self._locks: WeakValueDictionary[str, asyncio.Lock] = WeakValueDictionary()
        graph = StateGraph(TutoringState)
        for name, method in (
            ("prepare", self._prepare), ("initial_rag", self._initial_rag),
            ("diagnose", self._diagnose), ("retrieve_more", self._retrieve_more),
            ("render", self._render), ("remember", self._remember),
        ):
            graph.add_node(name, traced("node", "tutoring." + name)(method))
        graph.add_edge(START, "prepare")
        graph.add_edge("prepare", "initial_rag")
        graph.add_edge("initial_rag", "diagnose")
        graph.add_conditional_edges("diagnose", self._next_step,
                                   {"retrieve_more": "retrieve_more", "render": "render"})
        graph.add_edge("retrieve_more", "diagnose")
        graph.add_edge("render", "remember")
        graph.add_edge("remember", END)
        self.graph = graph.compile(checkpointer=checkpointer)

    async def review(self, request: CodeReviewRequest) -> TutoringResponse:
        """供内部简单调用；HTTP 层使用 review_detailed 以区分成功与服务错误。"""
        return (await self.review_detailed(request)).response

    async def review_detailed(self, request: CodeReviewRequest) -> ReviewOutcome:
        """串行处理同一会话并设置整个请求的截止时间；其他会话仍可并发。"""
        thread = request.thread_id or (
            f"student:{request.student_id}:exercise:{request.exercise_id}" if request.student_id is not None
            else f"anonymous:{uuid4().hex}"
        )
        # 与旧多 Agent 图的状态物理隔离；题目/学生也进入命名空间，避免同 thread 串题。
        key = "tutoring-v1:" + sha256(json.dumps(
            [thread, request.student_id, request.exercise_id, request.question_id], ensure_ascii=False).encode()).hexdigest()
        lock = self._locks.get(key)
        if lock is None:
            lock = asyncio.Lock()
            self._locks[key] = lock
        review_id = uuid4().hex
        if request.scene_mode == "exam":
            event("decision", "tutoring.exam_gate", "blocked", {"review_id": review_id})
            response = TutoringResponse(
                status="blocked",
                error_type=ErrorType.NONE,
                hint_suggestions=["当前处于考试/测验模式，AI 代码诊断已禁用，请独立完成作答与调试。"],
                knowledge_points=[],
                encouragement="请专注独立排查与测试自己的程序。",
            )
            return ReviewOutcome(response, review_id, thread, 200, limitations=["exam_mode_disabled"])
        # 根追踪覆盖锁等待及整次图执行；每次审核独立，连续会话通过哈希 session_id 关联。
        with self.tracing.review(request, review_id, key) as run:
            run_id = str(run.id) if run is not None else ""
            try:
                async with asyncio.timeout(self.settings.tutoring_timeout_seconds):
                    async with lock:
                        state = await self.graph.ainvoke(
                            {"request": request.model_dump(mode="json"), "review_id": review_id},
                            config={"configurable": {"thread_id": key}, "recursion_limit": 15},
                        )
            except TimeoutError:
                # 截止时间到达会取消异步图执行；检查点保留，下一次请求重置瞬态字段。
                event("fallback", "tutoring.deadline", "timeout", {"review_id": review_id})
                response = self.policy.unavailable(ErrorType.TIMEOUT)
                self.tracing.finish(run, outputs=response.model_dump(mode="json"),
                                    metadata={"http_status": 504}, error="ModelTimeout")
                return ReviewOutcome(response, review_id, thread, 504, langsmith_run_id=run_id)
            outcome = ReviewOutcome(
                response=TutoringResponse.model_validate(state["response"]), review_id=review_id, thread_id=thread,
                http_status=state["http_status"], code_version=state["code_version"],
                knowledge_versions=state["knowledge_versions"],
                sources=[KnowledgeSource.model_validate(s) for s in state["sources"]],
                decision=DiagnosisDecision.model_validate(state["decision"]) if state["decision"] else None,
                events=state["events"], limitations=state["limitations"], langsmith_run_id=run_id,
            )
            # 学生作业 fail 是正常业务结果；只有 HTTP 服务错误将根追踪标记为 error。
            self.tracing.finish(run, outputs=outcome.response.model_dump(mode="json"),
                metadata={"http_status": outcome.http_status, "status": outcome.response.status,
                          "error_type": outcome.response.error_type.value,
                          "model_calls": state["model_calls"], "tool_steps": state["tool_steps"],
                          "code_version": outcome.code_version, "knowledge_versions": outcome.knowledge_versions},
                error=outcome.response.error_type.value if outcome.http_status >= 400 else None)
            return outcome

    async def _prepare(self, state: TutoringState) -> dict:
        """归一化反馈、固定知识版本、构造有限上下文，不产生模型调用。"""
        request = CodeReviewRequest.model_validate(state["request"])
        feedback = await asyncio.to_thread(self.feedback_parser.parse, request)
        question = self.questions.get_for(request)
        history = [h for h in state.get("history", []) if h.get("language") == request.language][-3:]
        consecutive_fails = 0
        for item in reversed(history):
            if item.get("status") == "fail":
                consecutive_fails += 1
            else:
                break
        hint_level = min(3, consecutive_fails + 1)
        raw = [(f.path, f.content) for f in request.files] or [(request.source_path, request.code)]
        submission_diff = build_submission_diff(state.get("last_files", []), raw)
        context = self.prompts.build_context(
            request, feedback, question, history,
            submission_diff=submission_diff, hint_level=hint_level,
        )
        code_hash = sha256(json.dumps(sorted(raw), ensure_ascii=False).encode()).hexdigest()
        limitations = [*feedback.notes]
        if question is None:
            limitations.append("question_catalog_missing: 未找到该题的已配置考点，未编造标准题解。")
        if any(f["truncated"] for f in context["files"]):
            limitations.append("source_context_truncated: 本轮只检查有限的源码上下文。")
        if request.images:
            limitations.append("images_not_analyzed: 教学轻量流程只分析文本，请补充图片中的题目约束。")
        versions = await self.retriever.pin_versions()
        if "adaptive" not in versions:
            limitations.append("adaptive_rag_unavailable: 当前按源码和已有反馈分析。")
        return {"feedback": feedback.model_dump(mode="json"), "question": question.model_dump(mode="json") if question else None,
                "context": context, "code_version": code_hash, "knowledge_versions": versions,
                "sources": [], "decision": {}, "model_calls": 0, "tool_steps": 0,
                "error_kind": "", "http_status": 200, "response": {}, "events": [],
                "limitations": limitations, "history": history, "hint_level": hint_level}

    async def _initial_rag(self, state: TutoringState) -> dict:
        """明确已通过无需检索；所有失败（含编译失败）执行一次有限常规 RAG。"""
        feedback = FeedbackSummary.model_validate(state["feedback"])
        if feedback.passed:
            return {}
        request = CodeReviewRequest.model_validate(state["request"])
        question = QuestionKnowledge.model_validate(state["question"]) if state["question"] else None
        query = self.retriever.build_query(request, question, feedback.error_type.value)
        sources = await self.retriever.search(query, request.language, state["knowledge_versions"])
        record = {"stage": "initial_rag", "knowledge_base": "adaptive", "query": query,
                  "snapshot_version": state["knowledge_versions"].get("adaptive", ""),
                  "citation_ids": [s.citation_id for s in sources]}
        limitations = state["limitations"] + ([] if sources else ["adaptive_rag_no_verified_hits: 未获取可核验片段。"])
        return {"sources": [s.model_dump(mode="json") for s in sources], "events": [record], "limitations": limitations}

    async def _diagnose(self, state: TutoringState) -> dict:
        """明确通过直接短路；所有失败（含编译失败）由模型分析，最多调用两次。"""
        feedback = FeedbackSummary.model_validate(state["feedback"])
        if feedback.passed:
            decision = DiagnosisDecision(error_type=ErrorType.NONE, evidence_kind="run_output", confidence=1)
            return {"decision": decision.model_dump(mode="json")}
        sources = [KnowledgeSource.model_validate(s) for s in state["sources"]]
        remaining = max(0, self.settings.tutoring_react_steps - state["tool_steps"])
        messages = self.prompts.messages(state["context"], sources, remaining)
        calls = state["model_calls"] + 1
        try:
            decision = await self.model.diagnose_tutoring(messages)
            # 对协议实现也作校验，不假定第三方模型替身一定返回正确类型。
            decision = DiagnosisDecision.model_validate(decision)
        except (APIError, ValidationError, OutputParserException, TimeoutError) as error:
            kind, http = (ErrorType.TIMEOUT, 504) if isinstance(error, TimeoutError) else (
                (ErrorType.OUTPUT, 502) if isinstance(error, (ValidationError, OutputParserException))
                else (ErrorType.SERVICE, 503)
            )
            event("fallback", "tutoring.model", "error", {"error_type": type(error).__name__,
                  "status_code": getattr(error, "status_code", None), "model_calls": calls})
            return {"error_kind": kind.value, "http_status": http, "model_calls": calls,
                    "limitations": [*state["limitations"], f"model_failure:{type(error).__name__}"]}
        # 只记录公开动作和简短理由；隐藏思维链不会作为下一轮 prompt 或日志要求。
        record = {"stage": "model_action", "action": decision.action,
                  "public_reason": decision.public_reason, "model_call": calls, "tools_remaining": remaining}
        event("decision", "tutoring.action", "selected", record)
        return {"decision": decision.model_dump(mode="json"), "model_calls": calls,
                "events": [*state["events"], record]}

    def _next_step(self, state: TutoringState) -> str:
        """工具动作、剩余额度和可用库同时满足才进入受限 ReAct 循环。"""
        if (not state["error_kind"] and state["decision"].get("action") == "search_knowledge"
                and state["tool_steps"] < self.settings.tutoring_react_steps
                and state["model_calls"] < 1 + self.settings.tutoring_react_steps
                and "corrective" in state["knowledge_versions"]):
            return "retrieve_more"
        return "render"

    async def _retrieve_more(self, state: TutoringState) -> dict:
        """模型选 Action → 检索工具 → Observation → 再诊断；不是无限自主代理。"""
        request = CodeReviewRequest.model_validate(state["request"])
        query = state["decision"]["query"].strip()
        extra = await self.retriever.search(query, request.language, state["knowledge_versions"], "corrective")
        # 同库/版本/块去重；两个库相同正文仍保留各自的可核验身份。
        sources = { (s["knowledge_base"], s["snapshot_version"], s["chunk_id"]): s for s in state["sources"] }
        sources.update({(s.knowledge_base, s.snapshot_version, s.chunk_id): s.model_dump(mode="json") for s in extra})
        record = {"stage": "agentic_rag", "knowledge_base": "corrective", "query": query,
                  "snapshot_version": state["knowledge_versions"]["corrective"],
                  "citation_ids": [s.citation_id for s in extra]}
        # 第二次输入只追加工具观察，不重放第一轮模型的长文字。
        context = dict(state["context"])
        context["tool_observation"] = {"tool": "search_knowledge", "query": query,
                                       "matched_sources": len(extra), "tools_exhausted": True}
        return {"sources": list(sources.values()), "tool_steps": state["tool_steps"] + 1,
                "context": context, "events": [*state["events"], record],
                "limitations": state["limitations"] + ([] if extra else ["corrective_rag_no_verified_hits: 补充检索未获取可核验片段。"])}

    async def _render(self, state: TutoringState) -> dict:
        """输出前执行确定性教学策略，防止答案泄漏、无效引用和历史问题污染。"""
        if state["error_kind"]:
            response = self.policy.unavailable(ErrorType(state["error_kind"]))
            return {"response": response.model_dump(mode="json")}
        feedback = FeedbackSummary.model_validate(state["feedback"])
        decision = self.policy.normalize(DiagnosisDecision.model_validate(state["decision"]), feedback,
                                        state["context"], {s["citation_id"] for s in state["sources"]})
        question = QuestionKnowledge.model_validate(state["question"]) if state["question"] else None
        response = self.policy.render(decision, feedback, question, hint_level=state.get("hint_level", 1))
        records = state["events"]
        if decision.action == "search_knowledge":
            record = {"stage": "action_blocked", "reason": "retrieval_budget_exhausted_or_index_unavailable"}
            event("decision", "tutoring.action", "blocked", record)
            records = [*records, record]
        if any(f["truncated"] for f in state["context"]["files"]) and response.status != "pass":
            response.hint_suggestions = ["本次只分析了部分源码文本；请缩小到最小复现代码，避免遗漏关键分支。",
                                         *response.hint_suggestions][:3]
        if state["context"]["images_not_analyzed"] and response.status != "pass":
            response.hint_suggestions = ["本次未分析图片，请将其中关键的题目约束和报错补充为文本。",
                                         *response.hint_suggestions][:3]
        return {"decision": decision.model_dump(mode="json"), "response": response.model_dump(mode="json"), "events": records}

    def _remember(self, state: TutoringState) -> dict:
        """仅保留最近三条有限的教学结论，不额外调用摘要模型，也不保存模型公开理由。"""
        if state["http_status"] != 200:
            return {}
        request = CodeReviewRequest.model_validate(state["request"])
        turn = {"language": request.language, "status": state["response"]["status"],
                "error_type": state["response"]["error_type"], "hints": state["response"]["hint_suggestions"]}
        last_files = [{"path": f["path"], "content": f["content"]} for f in state["context"].get("files", [])]
        return {"history": [*state["history"], turn][-3:], "last_files": last_files}


class LegacyReviewAdapter:
    """旧 code-reviews JSON 外壳兼容；核心仍是单一教学工作流，不运行旧多 Agent。"""

    def __init__(self, service: HomeworkReviewService) -> None:
        self.service = service

    async def review(self, request: CodeReviewRequest) -> CodeReviewResponse:
        """保留旧字段，同时禁止 suggested_fix/example/excerpt 透传代码答案。"""
        outcome = await self.service.review_detailed(request)
        if outcome.http_status != 200:
            raise TutoringServiceError(outcome)
        response = outcome.response
        decision = outcome.decision
        citations = decision.knowledge_ids if decision else []
        if response.status == "blocked":
            return CodeReviewResponse(
                summary="考试模式下已禁用 AI 诊断。",
                diagnoses=[],
                suggestions=[],
                tests_to_try=[],
                limitations="；".join(outcome.limitations + ["考试/测验模式下禁用 AI 辅导。"]),
                thread_id=outcome.thread_id,
                review_id=outcome.review_id,
                code_version=outcome.code_version,
                knowledge_versions=outcome.knowledge_versions,
                knowledge_sources=[],
                rag_trace=[],
                agent_count=1,
            )
        diagnoses = []
        if response.status == "fail":
            location = next((h for h in (decision.hints if decision else []) if h.line), None)
            files = request.files or []
            path = files[location.file_index].path if location and files else ("" if files else request.source_path)
            diagnoses = [Diagnosis(category=response.error_type.value, reason=response.hint_suggestions[0],
                evidence="依据本轮提供的代码/沙箱反馈进行诊断；未执行学生代码。",
                trigger_condition="请使用题目范围内的最小失败用例核对。",
                suggested_fix="通过提示定位后自行修改，并重新运行测试。", file_path=path,
                line=location.line if location else None, knowledge_ids=citations, agent="tutoring_workflow")]
        # 旧响应也只发引用身份，不向学生泄漏知识库中的示例正确代码或题解正文。
        safe_sources = [s.model_copy(update={"title": "参考知识资料", "section": "", "excerpt": ""}) for s in outcome.sources]
        traces = [RagTrace(agent="tutoring_workflow", stage=e["stage"], trigger=e.get("action", "workflow"),
                    knowledge_base=e.get("knowledge_base", ""), snapshot_version=e.get("snapshot_version", ""),
                    citation_ids=e.get("citation_ids", []), detail="受限教学工作流记录。") for e in outcome.events]
        return CodeReviewResponse(summary=f"{response.error_type.value}：{response.encouragement}", diagnoses=diagnoses,
            suggestions=[Suggestion(priority="MEDIUM", action=hint, agent="tutoring_workflow", knowledge_ids=citations)
                         for hint in response.hint_suggestions], tests_to_try=response.hint_suggestions,
            limitations="；".join(outcome.limitations + ["本接口仅提供启发式引导；未执行代码、未提供完整答案。"]),
            thread_id=outcome.thread_id, review_id=outcome.review_id, code_version=outcome.code_version,
            knowledge_versions=outcome.knowledge_versions, knowledge_sources=safe_sources, rag_trace=traces, agent_count=1)
