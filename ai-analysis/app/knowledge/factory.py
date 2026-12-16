"""统一构造 API 与命令行使用的知识库服务。"""
# 组件工厂：依据统一配置组装独立知识库，共享向量模型和重排模型实例。

from pathlib import Path

from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.service import KnowledgeService
from app.knowledge.chroma_store import ChromaStore
from app.knowledge.snapshots import SnapshotRegistry
from app.knowledge.bm25 import BM25Cache
from app.model.embedding import LocalEmbeddings
from app.model.reranker import LocalReranker
from app.settings import Settings


# 从配置创建 adaptive 库；其他库复用其客户端、manifest 管理器、模型和 BM25 缓存。
def create_knowledge_service(settings: Settings) -> KnowledgeService:
    return KnowledgeService(
        root=Path(settings.knowledge_base_path),
        embeddings=LocalEmbeddings(settings.embedding_model, settings.embedding_cache_path),
        model_id=settings.embedding_model,
        store=ChromaStore(Path(settings.chroma_persist_path), SnapshotRegistry(Path(settings.knowledge_snapshot_path)),
                          "adaptive", settings.knowledge_chroma_page_size),
        bm25_cache=BM25Cache(settings.knowledge_bm25_cache_entries),
        top_k=settings.knowledge_top_k, chunk_size=settings.knowledge_chunk_size,
        overlap=settings.knowledge_chunk_overlap,
        min_similarity=settings.knowledge_min_similarity,
        knowledge_base="adaptive",
        reranker=_create_reranker(settings),
        rerank_candidates=settings.knowledge_rerank_candidates,
        rerank_mode=settings.knowledge_rerank_mode,
        rerank_min_margin=settings.knowledge_rerank_min_margin,
        max_chunks_per_source=settings.knowledge_max_chunks_per_source,
    )


# 检查四套知识目录分别不同，再共享组件构造四个隔离的知识服务。
def create_knowledge_registry(settings: Settings, adaptive: KnowledgeService | None = None) -> KnowledgeRegistry:
    roots = [Path(settings.knowledge_base_path).resolve(),
             Path(settings.corrective_knowledge_base_path).resolve(),
             Path(settings.self_knowledge_base_path).resolve(),
             Path(settings.resume_knowledge_base_path).resolve()]
    # 知识目录必须不同；索引由库名隔离，不再使用旧四个 SQLite 路径。
    if len(set(roots)) != 4:
        raise ValueError("Adaptive, corrective, self, and resume knowledge paths must be distinct")
    # 若调用方已经创建 adaptive，就复用其模型实例；其他库共用同一模型锁与缓存。
    adaptive = adaptive if adaptive is not None else create_knowledge_service(settings)
    embeddings = adaptive.embeddings
    reranker = adaptive.reranker if adaptive is not None else _create_reranker(settings)
    common = dict(
        embeddings=embeddings, model_id=settings.embedding_model,
        reranker=reranker, rerank_candidates=settings.knowledge_rerank_candidates,
        rerank_mode=settings.knowledge_rerank_mode,
        rerank_min_margin=settings.knowledge_rerank_min_margin,
        max_chunks_per_source=settings.knowledge_max_chunks_per_source,
        top_k=settings.knowledge_top_k, chunk_size=settings.knowledge_chunk_size,
        overlap=settings.knowledge_chunk_overlap,
        min_similarity=settings.knowledge_min_similarity,
        bm25_cache=adaptive.bm25,
    )
    # Chroma 四库共享客户端；collection 和 manifest 库名负责数据隔离。
    def store_for(mode: str) -> ChromaStore:
        """沿用 adaptive 的实际存储目录，兼容测试替换的服务实例。"""
        return ChromaStore(Path(adaptive.store.client.get_settings().persist_directory),
                           adaptive.store.registry, mode, settings.knowledge_chroma_page_size)
    return KnowledgeRegistry(
        adaptive=adaptive,
        corrective=KnowledgeService(
            root=Path(settings.corrective_knowledge_base_path),
            store=store_for("corrective"),
            knowledge_base="corrective", **common,
        ),
        self_review=KnowledgeService(
            root=Path(settings.self_knowledge_base_path),
            store=store_for("self"),
            knowledge_base="self", **common,
        ),
        resume=KnowledgeService(
            root=Path(settings.resume_knowledge_base_path),
            store=store_for("resume"),
            knowledge_base="resume", **common,
        ),
    )


# 开关关闭时返回 None，使服务只使用 RRF；开启则创建延迟加载的重排适配器。
def _create_reranker(settings: Settings) -> LocalReranker | None:
    if not settings.knowledge_rerank_enabled:
        return None
    return LocalReranker(settings.knowledge_reranker_model, settings.embedding_cache_path)
