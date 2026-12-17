"""Chroma 近邻召回、内存 BM25、RRF 融合与不可变快照发布。"""
import asyncio
import base64
from collections import Counter
from datetime import datetime, timezone
from hashlib import sha256
import json
from pathlib import Path
from threading import RLock
from typing import Literal
from langchain_core.embeddings import Embeddings
from chromadb.errors import ChromaError
import numpy as np
from app.documents.storage import atomic_write
from app.knowledge.assets import asset_ids_in_text
from app.knowledge.bm25 import BM25Cache, LEXICAL_VERSION
from app.knowledge.chroma_store import ChromaStore
from app.knowledge.common import normalize_language, normalize_vectors
from app.knowledge.loader import load_markdown_documents
from app.knowledge.schemas import KnowledgeSource
from app.knowledge.snapshots import SnapshotRegistry
from app.knowledge.splitter import split_documents
from app.model.reranker import LocalReranker
from app.observability.review_trace import traced


class KnowledgeNotReady(RuntimeError):
    """缺失快照、模型配置不兼容或重排组件不可用。"""


class KnowledgeService:
    """单库服务；保持外部路由、知识来源、版本固定和正文发布接口。"""

    def __init__(self, root: Path, embeddings: Embeddings, index_path: Path | None = None,
                 model_id: str = "BAAI/bge-small-zh-v1.5", top_k: int = 3, chunk_size: int = 450,
                 overlap: int = 60, min_similarity: float = 0.45, knowledge_base: str = "adaptive",
                 reranker: LocalReranker | None = None, rerank_candidates: int = 20,
                 store: ChromaStore | None = None, bm25_cache: BM25Cache | None = None,
                 rerank_mode: Literal["always", "auto", "off"] = "always",
                 rerank_min_margin: float = 0.008, max_chunks_per_source: int = 0):
        """index_path 仅兼容内部旧构造器并定位其父目录；绝不打开该 SQLite 文件。"""
        if not 0 <= overlap < chunk_size:
            raise ValueError("chunk overlap must be smaller than chunk size")
        self.root, self.embeddings, self.model_id = root.resolve(), embeddings, model_id
        self.top_k, self.chunk_size, self.overlap = top_k, chunk_size, overlap
        self.min_similarity, self.knowledge_base = min_similarity, knowledge_base
        self.reranker, self.rerank_candidates = reranker, rerank_candidates
        self.rerank_mode, self.rerank_min_margin = rerank_mode, rerank_min_margin
        self.max_chunks_per_source = max_chunks_per_source
        if store is None:
            parent = index_path.resolve().parent if index_path is not None else self.root.parent
            store = ChromaStore(parent / "chroma_db", SnapshotRegistry(parent / "snapshots"), knowledge_base)
        self.store, self.bm25 = store, bm25_cache or BM25Cache()
        self._rebuild_lock = RLock()
        # 向量 signature 与关键词 signature 分开记录，便于精确判断向量是否可以复用。
        self.embedding_signature = f"bge-passage-query-v1:{model_id}:{chunk_size}:{overlap}"
        self.signature = f"rag-chroma-v1:{self.embedding_signature}:{LEXICAL_VERSION}"
        self.journal = self.store.path.with_suffix(".publication.json")

    def _status(self, metadata: dict) -> dict:
        """状态只依据轻量元数据，不下载模型、不加载全库正文或向量。"""
        return {"ready": metadata.get("signature") == self.signature and bool(metadata.get("snapshot_version"))
                         and metadata.get("lexical_version") == LEXICAL_VERSION,
                "document_count": metadata.get("document_count", 0), "chunk_count": metadata.get("chunk_count", 0),
                "embedding_model": self.model_id, "indexed_at": metadata.get("indexed_at"),
                "snapshot_version": metadata.get("snapshot_version", ""), "lexical_version": metadata.get("lexical_version", ""),
                "reranker_model": self.reranker.model_name if self.reranker else None,
                "rerank_candidates": self.rerank_candidates if self.reranker else 0}

    def status(self) -> dict:
        """保持既有 status API 字段。"""
        metadata = self.store.metadata()
        result = self._status(metadata)
        if result["ready"]:
            try:
                # count 是轻量检查，不读取向量/正文，也不构建 BM25。
                result["ready"] = self.store.collection(metadata).count() == metadata["chunk_count"]
            except ChromaError:
                result["ready"] = False
        return result

    def reload(self) -> dict:
        """切块→按 ID 复用→向量化→暂存 Chroma→验证 BM25→原子发布。"""
        with self._rebuild_lock:
            if not self.root.is_dir():
                raise ValueError("knowledge directory does not exist")
            documents = load_markdown_documents(self.root)
            chunks = split_documents(documents, self.chunk_size, self.overlap)
            source_hashes = {doc.source: sha256((self.root / doc.source).read_bytes()).hexdigest() for doc in documents}
            previous = self.store.metadata()
            # ID 含正文和元数据；模型/切块 signature 一致时才按 ID 分批取旧向量。
            cached = self.store.get(previous, [chunk.chunk_id for chunk in chunks], embeddings=True) if previous.get("embedding_signature") == self.embedding_signature else {}
            changed = [chunk for chunk in chunks if chunk.chunk_id not in cached]
            dimension = previous.get("dimension") if cached else None
            if changed:
                vectors = self.embeddings.embed_documents([chunk.embedding_text() for chunk in changed])
                if len(vectors) != len(changed):
                    raise ValueError("embedding count does not match chunk count")
                vectors = normalize_vectors(vectors, dimension)
                dimension = vectors.shape[1]
                cached.update({chunk.chunk_id: (chunk, vector.tolist()) for chunk, vector in zip(changed, vectors)})
            records = [(chunk, cached[chunk.chunk_id][1]) for chunk in chunks]
            if records:
                normalize_vectors([vector for _, vector in records], dimension)
                dimension = len(records[0][1])
            # 确定性版本不依赖索引时间；同一模型配置/切块/文件哈希重复入库直接复用版本。
            version = sha256(json.dumps([self.signature, sorted(c.chunk_id for c in chunks), source_hashes], sort_keys=True).encode("utf-8")).hexdigest()[:24]
            historical = self.store.registry.read(self.knowledge_base)["versions"].get(version)
            statistics = {"embedded_chunks": len(changed), "reused_chunks": len(chunks) - len(changed)}
            if historical:
                self.validate_snapshot(historical, {c.chunk_id for c in chunks})
                result = {**self._status(historical), **statistics}
                try:
                    self.store.registry.publish(self.knowledge_base, historical)
                except Exception:
                    # 已有版本重新激活后也以指针的实际提交结果为准。
                    if self.store.registry.read(self.knowledge_base)["current"] != version:
                        raise
                return result
            metadata = {"signature": self.signature, "embedding_signature": self.embedding_signature,
                        "lexical_version": LEXICAL_VERSION, "embedding_model": self.model_id, "dimension": dimension or 0,
                        "chunk_size": self.chunk_size, "chunk_overlap": self.overlap,
                        "document_count": len(documents), "chunk_count": len(chunks), "source_hashes": source_hashes,
                        "indexed_at": datetime.now(timezone.utc).isoformat(), "snapshot_version": version}
            return self.publish_records(metadata, records, statistics=statistics)

    def validate_snapshot(self, metadata: dict, expected_ids: set[str] | None = None) -> None:
        """核对写入数量/ID/正文哈希，再构建全语料和各语言 BM25；不用向量分页。"""
        if self.store.collection(metadata).count() != metadata["chunk_count"]:
            raise ValueError("incomplete Chroma snapshot")
        entry = self.bm25.get(self.store, metadata)
        ids = {chunk.chunk_id for chunk in entry.chunks}
        if len(ids) != metadata["chunk_count"] or (expected_ids is not None and ids != expected_ids):
            raise ValueError("incomplete BM25 snapshot")
        for language in {normalize_language(chunk.language) for chunk in entry.chunks}:
            self.bm25.get(self.store, metadata, language)
        if entry.chunks:
            # 只读取一个向量验证索引实际可查询，写入时已完成所有向量的有限值/维度检查。
            sample = self.store.get(metadata, [entry.chunks[0].chunk_id], embeddings=True)
            vector = normalize_vectors([sample[entry.chunks[0].chunk_id][1]], metadata["dimension"])[0].tolist()
            hits = self.store.query(metadata, vector, None, 1)
            if not hits or not np.isfinite(hits[0][1]):
                raise ValueError("Chroma query validation failed")

    def publish_records(self, metadata: dict, records, activate: bool = True, statistics: dict | None = None) -> dict:
        """新版本写入与验证全部先完成；提交后只返回预先组装的结果，不再执行易失败的读取。"""
        if len(records) != metadata["chunk_count"]:
            raise ValueError("chunk count mismatch")
        if records:
            normalize_vectors([vector for _, vector in records], metadata["dimension"])
        collection = self.store.create(metadata["snapshot_version"])
        metadata = {**metadata, "collection": collection.name}
        try:
            self.store.add(collection, records)
            self.validate_snapshot(metadata, {chunk.chunk_id for chunk, _ in records})
            result = {**self._status(metadata), **(statistics or {})}
            self.store.registry.publish(self.knowledge_base, metadata, activate=activate)
        except Exception:
            # 若文件替换已完成但调用方随后报错，以 manifest 中的提交事实为准。
            committed = self.store.registry.read(self.knowledge_base)
            mapped = committed["versions"].get(metadata["snapshot_version"], {})
            if mapped.get("collection") == collection.name and (not activate or committed["current"] == metadata["snapshot_version"]):
                return result
            # 只清理未提交构建；已发布历史从不改写、从不自动删除。
            self.bm25.discard(self.knowledge_base, metadata["snapshot_version"])
            self.store.client.delete_collection(collection.name)
            raise
        return result

    def _source_path(self, source: str) -> Path:
        """发布只允许知识目录内的相对 Markdown 路径。"""
        relative = Path(source)
        path = self.root / relative
        if relative.is_absolute() or ".." in relative.parts or relative.suffix.lower() != ".md" or not path.resolve().is_relative_to(self.root):
            raise ValueError("knowledge source must be a relative Markdown path")
        return path

    def published_document(self, source: str, markdown_hash: str) -> dict | None:
        """入库恢复依据已提交快照的源文件哈希，识别发布成功但 READY 未落盘的任务。"""
        metadata = self.store.metadata()
        if metadata.get("signature") == self.signature and metadata.get("source_hashes", {}).get(source) == markdown_hash:
            return self._status(metadata)
        return None

    def recover(self) -> None:
        """启动先恢复正文发布日志：提交前撤回、提交后保留，再清理孤立 collection。"""
        with self._rebuild_lock:
            if self.journal.exists():
                data = json.loads(self.journal.read_text(encoding="utf-8"))
                # 恢复依据提交事实，不以本次启动的新模型 signature 判断过去是否提交。
                if self.store.metadata().get("source_hashes", {}).get(data["source"]) != data["sha256"]:
                    path = self._source_path(data["source"])
                    if data["previous"] is None:
                        path.unlink(missing_ok=True)
                    else:
                        atomic_write(path, base64.b64decode(data["previous"]))
                self.journal.unlink(missing_ok=True)
            self.store.cleanup_unpublished()

    def publish_markdown(self, source: str, markdown: str) -> dict:
        """持久化撤回日志，失败恢复原正文；提交后清理日志失败不影响发布结果。"""
        path = self._source_path(source)
        raw = markdown.encode("utf-8")
        with self._rebuild_lock:
            previous = path.read_bytes() if path.exists() else None
            journal = {"source": source, "sha256": sha256(raw).hexdigest(),
                       "previous": base64.b64encode(previous).decode("ascii") if previous is not None else None}
            atomic_write(self.journal, json.dumps(journal).encode("utf-8"))
            try:
                atomic_write(path, raw)
                result = self.reload()
            except Exception:
                if previous is None:
                    path.unlink(missing_ok=True)
                else:
                    atomic_write(path, previous)
                self.journal.unlink(missing_ok=True)
                raise
            # manifest 已提交，此后绝不能因清理失败再撤回已发布 Markdown。
            try:
                self.journal.unlink(missing_ok=True)
            except OSError:
                pass
            return result

    @traced("tool", "knowledge.search")
    async def search(self, query: str, language: str | None = None, top_k: int = 5,
                     snapshot_version: str | None = None, rerank: bool | None = None) -> list[KnowledgeSource]:
        """同步 Chroma、BM25 和模型调用放在线程，保护异步事件循环。"""
        try:
            return await asyncio.to_thread(self._search, query, language, top_k, snapshot_version, rerank)
        except (ChromaError, OSError, ValueError) as exc:
            # 索引损坏/维度异常返回不可用，不回退旧 SQLite 或别的快照。
            raise KnowledgeNotReady(f"Local knowledge snapshot unavailable: {type(exc).__name__}") from exc

    @staticmethod
    def format_context(items: list[KnowledgeSource]) -> str:
        """沿用 Agent 引用格式；模型看到原始正文与固定版本。"""
        if not items:
            return "未检索到相关知识，不要编造知识引用。"
        return "\n\n".join(f"[{item.citation_id}] {item.title} / {item.section}\n来源：{item.knowledge_base}/{item.source} @ {item.snapshot_version}\n{item.excerpt}" for item in items)

    def validate_source(self, source: KnowledgeSource) -> bool:
        """在指定历史版本按 chunk_id 核对，禁止把当前库正文当作旧版本证据。"""
        if source.knowledge_base != self.knowledge_base or not source.snapshot_version:
            return False
        try:
            metadata = self.store.metadata(source.snapshot_version)
            found = self.store.get(metadata, [source.chunk_id])
        except (KeyError, ChromaError, OSError, ValueError):
            return False
        if source.chunk_id not in found:
            return False
        chunk = found[source.chunk_id][0]
        return all(getattr(chunk, field) == getattr(source, field) for field in ("source", "title", "section", "language", "category")) and chunk.content == source.excerpt and sha256(chunk.source.encode("utf-8")).hexdigest() == source.document_id and sha256(chunk.content.encode("utf-8")).hexdigest() == source.content_hash and asset_ids_in_text(chunk.content) == source.asset_ids

    def _search(self, query: str, language: str | None, top_k: int, snapshot_version: str | None = None,
                rerank: bool | None = None):
        """两路有界候选同版本去重后 RRF；阈值只作用向量路。"""
        if not query.strip():
            return []
        try:
            metadata = self.store.metadata(snapshot_version)
        except KeyError as exc:
            raise KnowledgeNotReady(str(exc)) from exc
        if not self._status(metadata)["ready"]:
            raise KnowledgeNotReady("Knowledge snapshot missing/outdated; explicitly migrate or rebuild")
        language = normalize_language(language) if language else None
        entry = self.bm25.get(self.store, metadata, language)
        if not entry.chunks:
            return []
        vector = normalize_vectors([self.embeddings.embed_query(query[:5000])], metadata["dimension"])[0]
        limit = max(top_k * 4, self.rerank_candidates if self.reranker else 0, 20)
        vector_hits = self.store.query(metadata, vector.tolist(), language, limit)
        if not all(np.isfinite(score) for _, score in vector_hits):
            raise KnowledgeNotReady("Chroma returned invalid distances")
        vector_scores = {chunk.chunk_id: score for chunk, score in vector_hits}
        vector_rank = [chunk for chunk, score in vector_hits if score >= self.min_similarity]
        keyword_scores = entry.scores(query)
        keyword_hits = entry.candidates(query, limit, keyword_scores)
        chunks = {chunk.chunk_id: chunk for chunk, _ in vector_hits + keyword_hits}
        fused = Counter()
        for ranking in (vector_rank, [chunk for chunk, _ in keyword_hits]):
            for rank, chunk in enumerate(ranking, 1):
                # 服务已固定知识库和版本，此处按 chunk_id 去重即三元组去重。
                fused[chunk.chunk_id] += 1 / (60 + rank)
        candidate_cap = max(top_k, self.rerank_candidates) if self.reranker else (limit if self.max_chunks_per_source > 0 else top_k)
        ranked = sorted(fused.items(), key=lambda item: (-item[1], item[0]))[:candidate_cap]
        # 关键词独立命中的少数候选只按 ID 取向量，以保留真实 vector_score；没有全库扫描。
        missing = [chunk_id for chunk_id, _ in ranked if chunk_id not in vector_scores]
        for chunk_id, (_, raw) in self.store.get(metadata, missing, embeddings=True).items():
            vector_scores[chunk_id] = float(normalize_vectors([raw], metadata["dimension"])[0] @ vector)
        rerank_scores = {}
        should_rerank = (
            bool(self.reranker and ranked) if rerank is True
            else False if rerank is False
            else self._should_rerank(ranked, vector_rank, keyword_hits)
        )
        if should_rerank:
            try:
                scores = self.reranker.rerank(query[:2000], [chunks[chunk_id].embedding_text() for chunk_id, _ in ranked])
            except Exception as exc:
                raise KnowledgeNotReady(f"Reranker {self.reranker.model_name} is unavailable") from exc
            if len(scores) != len(ranked) or not np.isfinite(scores).all():
                raise KnowledgeNotReady("Reranker returned invalid scores")
            rerank_scores = {chunk_id: float(score) for (chunk_id, _), score in zip(ranked, scores)}
            ranked.sort(key=lambda item: (-rerank_scores[item[0]], -item[1], item[0]))
        result = []
        for order, (chunk_id, score) in enumerate(self._select_top_k(ranked, chunks, top_k), 1):
            chunk = chunks[chunk_id]
            result.append(KnowledgeSource(citation_id=f"K{order}", chunk_id=chunk_id,
                document_id=sha256(chunk.source.encode("utf-8")).hexdigest(), content_hash=sha256(chunk.content.encode("utf-8")).hexdigest(),
                knowledge_base=self.knowledge_base, snapshot_version=metadata["snapshot_version"], title=chunk.title,
                source=chunk.source, language=chunk.language, category=chunk.category, section=chunk.section, excerpt=chunk.content,
                asset_ids=asset_ids_in_text(chunk.content), score=round(score, 6), vector_score=round(vector_scores[chunk_id], 4),
                keyword_score=round(keyword_scores.get(chunk_id, 0.0), 4),
                rerank_score=round(rerank_scores[chunk_id], 6) if chunk_id in rerank_scores else None))
        return result

    def _should_rerank(self, ranked, vector_rank, keyword_hits) -> bool:
        """按需触发 Cross-Encoder：双路 Top-1 一致且 RRF 分差足够大时跳过重排。"""
        if not self.reranker or not ranked or self.rerank_mode == "off":
            return False
        if self.rerank_mode == "always":
            return True
        if len(ranked) <= 1:
            return False
        if vector_rank and keyword_hits and vector_rank[0].chunk_id == keyword_hits[0][0].chunk_id:
            if ranked[0][1] - ranked[1][1] >= self.rerank_min_margin:
                return False
        return True

    def _select_top_k(self, ranked, chunks, top_k: int):
        """优先按文档来源多样化选取 Top-K；不足时再从剩余候选中回填。"""
        if self.max_chunks_per_source <= 0 or len(ranked) <= 1:
            return ranked[:top_k]
        selected, overflow, per_source = [], [], Counter()
        for item in ranked:
            source = chunks[item[0]].source
            if per_source[source] < self.max_chunks_per_source:
                per_source[source] += 1
                selected.append(item)
                if len(selected) == top_k:
                    return selected
            else:
                overflow.append(item)
        return (selected + overflow)[:top_k]


# 保留旧内部导入名；实现统一使用同一个校验函数。
_normalize = normalize_vectors
