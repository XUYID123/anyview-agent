from collections.abc import Sequence
from typing import Any

from langchain_core.messages import BaseMessage
from langchain_openai import ChatOpenAI

from app.interfaces.schemas import CodeReviewResponse
from app.settings import Settings


class ModelNotConfiguredError(RuntimeError):
    pass


class DeepSeekModel:
    """Model adapter. The agent layer does not depend on provider-specific APIs."""

    def __init__(self, settings: Settings) -> None:
        if not settings.deepseek_api_key:
            raise ModelNotConfiguredError(
                "DEEPSEEK_API_KEY is not configured"
            )

        common = {
            "api_key": settings.deepseek_api_key,
            "base_url": settings.deepseek_base_url,
            "temperature": 0.2,
            "timeout": settings.model_timeout_seconds,
            "max_retries": 2,
        }
        self._review_model = ChatOpenAI(
            model=settings.deepseek_model,
            **common,
        )
        self._summary_model = ChatOpenAI(
            model=settings.deepseek_summary_model,
            **common,
        )
        self._structured_review_model = self._review_model.with_structured_output(
            CodeReviewResponse
        )

    async def review(
        self, messages: Sequence[BaseMessage]
    ) -> CodeReviewResponse:
        result = await self._structured_review_model.ainvoke(messages)
        if isinstance(result, CodeReviewResponse):
            return result
        return CodeReviewResponse.model_validate(result)

    async def summarize(self, messages: Sequence[BaseMessage]) -> str:
        result = await self._summary_model.ainvoke(messages)
        content: Any = result.content
        if isinstance(content, str):
            return content.strip()
        return str(content).strip()

