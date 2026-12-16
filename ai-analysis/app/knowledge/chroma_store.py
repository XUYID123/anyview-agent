"""本地 Chroma 存储；运行路径不访问旧 SQLite 知识索引。"""
from hashlib import sha256
import json
from pathlib import Path
from threading import RLock
from uuid import uuid4
import chromadb
from chromadb.config import Settings as ChromaSettings
from app.knowledge.common import normalize_language
from app.knowledge.snapshots import SnapshotRegistry
from app.knowledge.splitter import KnowledgeChunk

# 客户端按绝对路径共享，四库使用不同的不可变 collection。
_CLIENTS = {}
_CLIENT_LOCK = RLock()


def persistent_client(path: Path):
    """统一客户端缓存键，禁用遥测；不启动服务器，不创建默认向量模型。"""
    key = str(path.resolve())
    with _CLIENT_LOCK:
        if key not in _CLIENTS:
            _CLIENTS[key] = chromadb.PersistentClient(path=key, settings=ChromaSettings(anonymized_telemetry=False))
        return _CLIENTS[key]


def language_where(language: str | None) -> dict | None:
    """向量与 BM25 先使用同一语言过滤条件，再召回/评分。"""
    return {"language_filter": {"$in": list(dict.fromkeys(["general", normalize_language(language)]))}} if language else None


def encode_metadata(chunk: KnowledgeChunk) -> dict:
    """标签数组存为 JSON；规范化语言仅用于过滤，引用保留原语言值。"""
    return {"chunk_id": chunk.chunk_id, "title": chunk.title, "source": chunk.source,
            "section": chunk.section, "language": chunk.language, "language_filter": normalize_language(chunk.language),
            "category": chunk.category, "tags": json.dumps(chunk.tags, ensure_ascii=False),
            "document_id": sha256(chunk.source.encode("utf-8")).hexdigest(),
            "content_hash": sha256(chunk.content.encode("utf-8")).hexdigest()}


def decode_chunk(chunk_id: str, document: str, metadata: dict) -> KnowledgeChunk:
    """校验身份和正文哈希，拒绝损坏或错位的引用。"""
    if metadata["chunk_id"] != chunk_id or metadata["content_hash"] != sha256(document.encode("utf-8")).hexdigest():
        raise ValueError("corrupt Chroma chunk")
    if metadata["document_id"] != sha256(metadata["source"].encode("utf-8")).hexdigest():
        raise ValueError("corrupt Chroma document identity")
    return KnowledgeChunk(chunk_id=chunk_id, content=document, tags=tuple(json.loads(metadata["tags"])),
                          **{key: metadata[key] for key in ("title", "source", "language", "category", "section")})


class ChromaStore:
    """单库适配器；写入仅用于新 collection，manifest 决定发布可见性。"""

    def __init__(self, path: Path, registry: SnapshotRegistry, knowledge_base: str, page_size: int = 256):
        """多个适配器复用同一客户端；path 属性指向本库 manifest。"""
        self.client = persistent_client(path)
        self.registry, self.knowledge_base = registry, knowledge_base
        self.path = registry.path(knowledge_base)
        self.page_size = page_size

    def metadata(self, version: str | None = None) -> dict:
        """状态只读 manifest，不加载正文或向量。"""
        return self.registry.get(self.knowledge_base, version)

    def collection(self, metadata: dict):
        """显式禁用 embedding_function，避免自动编码改变模型空间。"""
        return self.client.get_collection(metadata["collection"], embedding_function=None)

    def create(self, version: str):
        """构建 UUID 区分失败重试；不修改已经发布的版本。"""
        return self.client.create_collection(
            f"anyview_{self.knowledge_base}_{version}_{uuid4().hex}", embedding_function=None,
            # 小型不可变版本也必须落盘；每次批量 add 后同步 HNSW，不能依赖默认 1000 条阈值。
            configuration={"hnsw": {"space": "cosine", "sync_threshold": 1, "batch_size": 1}},
            metadata={"knowledge_base": self.knowledge_base, "snapshot_version": version})

    def add(self, collection, records) -> None:
        """显式分批写 embeddings、原正文、元数据，不超过 SDK 批次上限。"""
        size = min(self.page_size, self.client.get_max_batch_size())
        for offset in range(0, len(records), size):
            batch = records[offset:offset + size]
            collection.add(ids=[chunk.chunk_id for chunk, _ in batch], documents=[chunk.content for chunk, _ in batch],
                           metadatas=[encode_metadata(chunk) for chunk, _ in batch], embeddings=[vector for _, vector in batch])

    def documents(self, metadata: dict, language: str | None = None):
        """BM25 冷启动分页只取 documents/metadatas，不请求 embeddings。"""
        collection = self.collection(metadata)
        offset = 0
        while True:
            page = collection.get(limit=self.page_size, offset=offset, where=language_where(language), include=["documents", "metadatas"])
            for index, chunk_id in enumerate(page["ids"]):
                yield decode_chunk(chunk_id, page["documents"][index], page["metadatas"][index])
            if len(page["ids"]) < self.page_size:
                break
            offset += self.page_size

    def get(self, metadata: dict, ids: list[str], embeddings: bool = False) -> dict:
        """按 ID 分批读向量，仅用于复用和有限关键词候选，不在检索时全库读向量。"""
        result = {}
        if not ids:
            return result
        collection = self.collection(metadata)
        include = ["documents", "metadatas"] + (["embeddings"] if embeddings else [])
        for offset in range(0, len(ids), self.page_size):
            page = collection.get(ids=ids[offset:offset + self.page_size], include=include)
            for index, chunk_id in enumerate(page["ids"]):
                chunk = decode_chunk(chunk_id, page["documents"][index], page["metadatas"][index])
                vector = page["embeddings"][index].tolist() if embeddings else None
                result[chunk_id] = (chunk, vector)
        return result

    def query(self, metadata: dict, vector: list[float], language: str | None, limit: int):
        """Chroma 执行近邻搜索与语言过滤，返回有限候选及 1-cosine distance。"""
        if not metadata["chunk_count"]:
            return []
        data = self.collection(metadata).query(query_embeddings=[vector], n_results=min(limit, metadata["chunk_count"]),
                                              where=language_where(language), include=["documents", "metadatas", "distances"])
        return [(decode_chunk(chunk_id, data["documents"][0][i], data["metadatas"][0][i]),
                 1.0 - float(data["distances"][0][i])) for i, chunk_id in enumerate(data["ids"][0])]

    def cleanup_unpublished(self) -> None:
        """仅应用启动时清理未引用的暂存 collection，历史引用永久保留。"""
        referenced = {meta["collection"] for meta in self.registry.read(self.knowledge_base)["versions"].values()}
        prefix = f"anyview_{self.knowledge_base}_"
        for collection in self.client.list_collections():
            if collection.name.startswith(prefix) and collection.name not in referenced:
                self.client.delete_collection(collection.name)
