from collections.abc import Iterable
from typing import Any

from langchain_core.messages import HumanMessage, SystemMessage

from app.agent.prompts import SUMMARY_PROMPT
from app.model.deepseek import DeepSeekModel
from app.settings import Settings


class HybridMemoryManager:
    """Recent turns stay raw; older turns are compacted into a durable summary."""

    def __init__(self, model: DeepSeekModel, settings: Settings) -> None:
        self.model = model
        self.trigger_turns = settings.summary_trigger_turns
        self.keep_turns = settings.recent_turns_to_keep

    def build_context(
        self,
        summary: str,
        turns: Iterable[dict[str, Any]],
    ) -> str:
        recent = list(turns)
        sections: list[str] = []
        if summary:
            sections.append(f"历史摘要：\n{summary}")
        if recent:
            sections.append("最近分析记录：\n" + self._format_turns(recent))
        return "\n\n".join(sections) or "暂无历史上下文。"

    async def compact_if_needed(
        self,
        summary: str,
        turns: list[dict[str, Any]],
    ) -> tuple[str, list[dict[str, Any]]]:
        if len(turns) <= self.trigger_turns:
            return summary, turns

        split_at = max(0, len(turns) - self.keep_turns)
        old_turns = turns[:split_at]
        recent_turns = turns[split_at:]
        old_context = self._format_turns(old_turns)
        previous = summary or "无历史摘要。"
        messages = [
            SystemMessage(content=SUMMARY_PROMPT),
            HumanMessage(
                content=(
                    f"已有摘要：\n{previous}\n\n"
                    f"需要压缩的旧记录：\n{old_context}"
                )
            ),
        ]
        new_summary = await self.model.summarize(messages)
        return new_summary, recent_turns

    @staticmethod
    def build_turn(
        exercise_id: int,
        language: str,
        response: dict[str, Any],
        error_hint: str,
    ) -> dict[str, Any]:
        # Do not persist the full source code in conversation memory.
        return {
            "exercise_id": exercise_id,
            "language": language,
            "error_hint": error_hint[:1_000],
            "assistant_summary": response.get("summary", "")[:2_000],
            "diagnosis_categories": [
                item.get("category", "")
                for item in response.get("diagnoses", [])
            ],
        }

    @staticmethod
    def _format_turns(turns: Iterable[dict[str, Any]]) -> str:
        lines: list[str] = []
        for index, turn in enumerate(turns, start=1):
            lines.append(
                f"{index}. exercise={turn.get('exercise_id')} "
                f"language={turn.get('language')} "
                f"error={turn.get('error_hint', '')} "
                f"summary={turn.get('assistant_summary', '')} "
                f"categories={turn.get('diagnosis_categories', [])}"
            )
        return "\n".join(lines)

