from typing import Any, TypedDict
from uuid import uuid4

from langchain_core.messages import HumanMessage, SystemMessage
from langgraph.checkpoint.base import BaseCheckpointSaver
from langgraph.graph import END, START, StateGraph

from app.agent.memory import HybridMemoryManager
from app.agent.prompts import SYSTEM_PROMPT
from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse
from app.model.deepseek import DeepSeekModel


class ReviewState(TypedDict, total=False):
    request: dict[str, Any]
    summary: str
    turns: list[dict[str, Any]]
    response: dict[str, Any]


class CodeReviewAgent:
    def __init__(
        self,
        model: DeepSeekModel,
        memory: HybridMemoryManager,
        checkpointer: BaseCheckpointSaver,
    ) -> None:
        self._model = model
        self.memory = memory
        workflow = StateGraph(ReviewState)
        workflow.add_node("review_code", self._review_code)
        workflow.add_edge(START, "review_code")
        workflow.add_edge("review_code", END)
        self.graph = workflow.compile(checkpointer=checkpointer)

    async def review(
        self,
        request: CodeReviewRequest,
    ) -> CodeReviewResponse:
        thread_id = request.thread_id or self._default_thread_id(request)
        result = await self.graph.ainvoke(
            {"request": request.model_dump(mode="json")},
            config={"configurable": {"thread_id": thread_id}},
        )
        return CodeReviewResponse.model_validate(result["response"])

    async def _review_code(self, state: ReviewState) -> dict[str, Any]:
        request = CodeReviewRequest.model_validate(state["request"])
        summary = state.get("summary", "")
        turns = list(state.get("turns", []))
        context = self.memory.build_context(summary, turns)
        messages = self._build_messages(request, context)
        response = await self._model.review(messages)

        response_dict = response.model_dump(mode="json")
        error_hint = request.compile_output or request.run_output
        turns.append(
            self.memory.build_turn(
                exercise_id=request.exercise_id,
                language=request.language,
                response=response_dict,
                error_hint=error_hint,
            )
        )
        summary, turns = await self.memory.compact_if_needed(summary, turns)
        return {
            "summary": summary,
            "turns": turns,
            "response": response_dict,
        }

    def _build_messages(
        self,
        request: CodeReviewRequest,
        context: str,
    ) -> list[Any]:
        content: list[dict[str, Any]] = [
            {
                "type": "text",
                "text": self._build_review_text(request, context),
            }
        ]
        for image in request.images:
            content.append(
                {
                    "type": "image_url",
                    "image_url": {
                        "url": str(image.url),
                        "detail": image.detail,
                    },
                }
            )
        return [
            SystemMessage(content=SYSTEM_PROMPT),
            HumanMessage(content=content),
        ]

    @staticmethod
    def _build_review_text(
        request: CodeReviewRequest,
        context: str,
    ) -> str:
        failed_cases = "\n".join(
            f"- input={case.input}; expected={case.expected}; actual={case.actual}"
            for case in request.failed_cases
        ) or "无失败用例。"
        return f"""
历史上下文：
{context}

题目信息：
{request.question_content or "未提供题目内容。"}

语言：{request.language}

学生代码：
```{request.language}
{request.code}
```

编译输出：
{request.compile_output or "无编译输出。"}

运行输出：
{request.run_output or "无运行输出。"}

失败用例：
{failed_cases}

请分析最可能的错误位置、原因和修复方向，不要直接给出完整标准答案。
""".strip()

    @staticmethod
    def _default_thread_id(request: CodeReviewRequest) -> str:
        if request.student_id is not None:
            return f"student:{request.student_id}:exercise:{request.exercise_id}"
        return f"anonymous:exercise:{request.exercise_id}:{uuid4()}"

