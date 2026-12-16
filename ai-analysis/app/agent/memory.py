"""上下文保留和混合摘要记忆策略。"""
# 会话记忆：将旧摘要与近期分析记录送入模型，超过轮数阈值后压缩历史。

from collections.abc import Iterable
from typing import Any

from langchain_core.messages import HumanMessage, SystemMessage

from app.agent.prompts import SUMMARY_PROMPT
from app.model.deepseek import DeepSeekModel
from app.settings import Settings


# 管理送入模型的历史长度；图检查点的保存与删除不由此类负责。
class HybridMemoryManager:
    """最近对话保留原始记录，较早记录压缩为可持久化摘要。"""

    # 保存摘要模型以及触发阈值和保留轮数；管理器本身不持有 SQLite 连接。
    def __init__(self, model: DeepSeekModel, settings: Settings) -> None:
        self.model = model
        self.trigger_turns = settings.summary_trigger_turns
        self.keep_turns = settings.recent_turns_to_keep

    # 将已有摘要与近期结构化分析记录拼成模型上下文；没有历史时返回明确的占位说明。
    def build_context(
        self,
        summary: str,
        turns: Iterable[dict[str, Any]],
    ) -> str:
        # 历史记录由摘要表示，最近记录保留结构化明细。
        recent = list(turns)
        sections: list[str] = []
        if summary:
            sections.append(f"历史摘要：\n{summary}")
        if recent:
            sections.append("最近分析记录：\n" + self._format_turns(recent))
        return "\n\n".join(sections) or "暂无历史上下文。"

    # 未超过阈值时原样返回；超过后将旧摘要和更早记录一起压缩，保留最近 keep_turns 条。
    async def compact_if_needed(
        self,
        summary: str,
        turns: list[dict[str, Any]],
    ) -> tuple[str, list[dict[str, Any]]]:
        # 只有原始记录达到阈值后才调用模型摘要，避免频繁产生额外请求。
        # 只有记录数严格超过阈值才摘要；默认第 9 条触发，而不是达到第 8 条就触发。
        if len(turns) <= self.trigger_turns:
            return summary, turns

        # 以最近保留数量为界切开旧记录和近期记录，旧摘要会与旧记录一起再压缩。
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
        # 用一份精简摘要替换旧记录，同时保留最近几轮原始记录。
        new_summary = await self.model.summarize(messages)
        return new_summary, recent_turns

    # 从响应抽取摘要和诊断类别，截断错误提示；此记录不含源码，但图的 request 检查点仍可能含源码。
    @staticmethod
    def build_turn(
        exercise_id: int,
        language: str,
        response: dict[str, Any],
        error_hint: str,
    ) -> dict[str, Any]:
        # Do not persist the full source code in conversation memory.
        # 这里只构造精简历史条目；不删除 Checkpointer 中包含完整请求的旧快照。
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

    # 将一组结构化记录按顺序格式化为可读文本，供上下文构造与摘要提示共用。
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

