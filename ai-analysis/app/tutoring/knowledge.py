"""题目教学元数据与现有 Chroma/BM25 检索之间的适配层。"""

import asyncio
import json
from pathlib import Path

from pydantic import BaseModel, ConfigDict, Field

from app.interfaces.schemas import CodeReviewRequest
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.schemas import KnowledgeSource
from app.knowledge.service import KnowledgeNotReady
from app.observability.review_trace import event, traced
from app.tutoring.schemas import KNOWLEDGE_LABELS, KnowledgePoint


# 只保存标准考点和易错说明，不定义 standard_answer/solution 字段。
class QuestionKnowledge(BaseModel):
    model_config = ConfigDict(extra="forbid")
    exercise_id: int
    question_id: int | None = None
    title: str = Field(max_length=120)
    knowledge_points: list[KnowledgePoint] = Field(default_factory=list, max_length=8)
    pitfalls: list[str] = Field(default_factory=list, max_length=6)


class QuestionKnowledgeProvider:
    """本地 JSON 模拟按题目 ID 查询；未来可替换成题目服务客户端。"""

    def __init__(self, path: str | Path) -> None:
        # 启动时校验整个目录；重复键和不合法字段直接报配置错误，不能静默覆盖题目。
        self.path = Path(path)
        self._records: dict[tuple[int, int | None], QuestionKnowledge] = {}
        if self.path.exists():
            if self.path.stat().st_size > 1_000_000:
                raise ValueError("tutoring question catalog exceeds 1 MB")
            for row in json.loads(self.path.read_text(encoding="utf-8")):
                record = QuestionKnowledge.model_validate(row)
                if any(len(item) > 180 for item in record.pitfalls):
                    raise ValueError("question pitfall exceeds 180 characters")
                key = (record.exercise_id, record.question_id)
                if key in self._records:
                    raise ValueError("duplicate tutoring question key")
                self._records[key] = record

    def get_for(self, request: CodeReviewRequest) -> QuestionKnowledge | None:
        """有 question_id 时精确匹配组合键，不能把另一题的资料误套到本题。"""
        return self._records.get((request.exercise_id, request.question_id))


class TutoringRetriever:
    """常规只检索 adaptive；模型申请补充时才检索 corrective，同轮固定快照。"""

    def __init__(self, registry: KnowledgeRegistry, top_k: int = 2, initial_rerank: bool = False) -> None:
        self.registry, self.top_k, self.initial_rerank = registry, top_k, initial_rerank

    async def pin_versions(self) -> dict[str, str]:
        """只固定本工作流会用到的两个库，self/resume 不参与教学审核。"""
        def read():
            versions = {}
            for mode in ("adaptive", "corrective"):
                status = self.registry[mode].status()
                if status.get("ready") and status.get("snapshot_version"):
                    versions[mode] = status["snapshot_version"]
            return versions
        return await asyncio.to_thread(read)

    @traced("tool", "tutoring.search_knowledge")
    async def search(self, query: str, language: str, versions: dict[str, str],
                     mode: str = "adaptive", rerank: bool | None = None) -> list[KnowledgeSource]:
        """同步索引校验也放工作线程；常规 adaptive 检索默认跳过高耗时 CPU 重排，仅按需补检时放开。"""
        if mode not in {"adaptive", "corrective"} or mode not in versions:
            event("fallback", "tutoring.rag", "unavailable", {"knowledge_base": mode})
            return []
        try:
            kwargs = {}
            effective_rerank = self.initial_rerank if (rerank is None and mode == "adaptive") else rerank
            if effective_rerank is False:
                kwargs["rerank"] = False
            elif effective_rerank is True:
                kwargs["rerank"] = True
            sources = await self.registry[mode].search(
                query=query[:1000], language=language, top_k=self.top_k,
                snapshot_version=versions[mode], **kwargs,
            )
            # 只接受本轮快照中可核验的原始来源；不能仅凭模型返回的 citation_id 建立引用。
            checked = await asyncio.to_thread(
                lambda: [source for source in sources if self.registry.validate_source(source, versions)]
            )
            return checked[:self.top_k]
        except KnowledgeNotReady:
            event("fallback", "tutoring.rag", "unavailable", {"knowledge_base": mode})
            return []

    @staticmethod
    def build_query(request: CodeReviewRequest, question: QuestionKnowledge | None,
                    error_type: str) -> str:
        """题目、考点和已有错误组成短查询，避免每次检索都携带整份源码。"""
        topics = " ".join(KNOWLEDGE_LABELS[p] for p in question.knowledge_points) if question else ""
        return " ".join([
            request.language, question.title if question else request.question_content[:350],
            topics, error_type, request.compile_output[-200:], request.run_output[-200:],
        ]).strip()[:1000]
