"""Strictly scoped retrievers for the three RAG strategies."""
# 知识库注册表：选择指定库、固定审核快照，校验引用属于本轮使用的版本。

from app.knowledge.schemas import KnowledgeMode, KnowledgeSource
from app.knowledge.service import KnowledgeNotReady, KnowledgeService
from app.observability.review_trace import traced


# 按用途隔离知识服务；只有前三个审核库参与代码审核的版本固定。
class KnowledgeRegistry:
    REVIEW_MODES = ("adaptive", "corrective", "self")

    # 注册三套审核知识库，以及可选的简历库；各服务仍使用独立索引。
    def __init__(
        self,
        adaptive: KnowledgeService,
        corrective: KnowledgeService,
        self_review: KnowledgeService,
        resume: KnowledgeService | None = None,
    ) -> None:
        self._services = {"adaptive": adaptive, "corrective": corrective, "self": self_review}
        if resume is not None:
            self._services["resume"] = resume

    # 通过知识库名称取指定服务，避免角色在检索时混用不同用途的库。
    def __getitem__(self, mode: KnowledgeMode) -> KnowledgeService:
        return self._services[mode]

    @property
    def modes(self) -> tuple[KnowledgeMode, ...]:
        """返回实际注册的库名；调用方无需假定可选的简历库一定存在。"""
        return tuple(self._services)

    # 依次读取各服务当前索引元数据，返回按库名组织的状态。
    def status(self) -> dict[str, dict]:
        return {mode: service.status() for mode, service in self._services.items()}

    # 确认三套审核库就绪并固定版本；resume 不参与审核版本，任一审核库缺失就停止准备。
    def snapshot_versions(self) -> dict[str, str]:
        statuses = self.status()
        missing = [mode for mode in self.REVIEW_MODES
                   if not statuses[mode]["ready"] or not statuses[mode].get("snapshot_version")]
        if missing:
            raise KnowledgeNotReady("Knowledge indexes missing or outdated: " + ", ".join(missing) + "; run python -m app.knowledge.ingest")
        return {mode: statuses[mode]["snapshot_version"] for mode in self.REVIEW_MODES}

    # 依次更新注册的全部知识库，返回每个库的索引构建结果。
    def reload_all(self) -> dict[str, dict]:
        return {mode: service.reload() for mode, service in self._services.items()}

    # 先检查库名和本轮固定版本，再交给对应服务核验片段及正文身份。
    @traced("tool", "knowledge.validate_source")
    def validate_source(self, source: KnowledgeSource, pinned: dict[str, str]) -> bool:
        mode = source.knowledge_base
        if mode not in self._services or pinned.get(mode) != source.snapshot_version:
            return False
        return self._services[mode].validate_source(source)
