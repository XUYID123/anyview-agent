"""LangChain BM25Retriever + jieba，按不可变快照与语言建立有界内存缓存。"""
from collections import OrderedDict
from dataclasses import dataclass
from threading import RLock
import re
from hashlib import sha256
import jieba
from langchain_community.retrievers import BM25Retriever
from langchain_core.documents import Document
import numpy as np
from app.knowledge.common import normalize_language
from app.knowledge.splitter import KnowledgeChunk

# 固定词典/分词规则和 BM25 参数；升级规则后需要发布新快照。
# 固定工程词表避免领域词被拆散；词表摘要进入 signature，禁止在线动态加词。
_DOMAIN_TERMS = ("空指针", "死循环", "线程安全", "内存泄漏", "竞态条件", "除零", "数组越界", "边界条件", "幂等性")
_DOMAIN_SIGNATURE = sha256("\n".join(_DOMAIN_TERMS).encode("utf-8")).hexdigest()[:16]
LEXICAL_VERSION = f"jieba-{jieba.__version__}:identifier-v1:domain-{_DOMAIN_SIGNATURE}:rank_bm25-0.2.2:k1-1.5:b-0.75"
_SEGMENTS = re.compile(r"[\u3400-\u9fff]+|[a-zA-Z_][a-zA-Z_0-9]*|[0-9]+")
_TOKENIZER = jieba.Tokenizer()
_TOKEN_LOCK = RLock()
_INITIALIZED = False


def tokenize(text: str) -> list[str]:
    """中文使用 jieba 固定词典；英文代码标识符完整保留并转小写。"""
    terms = []
    global _INITIALIZED
    with _TOKEN_LOCK:
        # 加载和工程词注册只发生一次，并受同一把锁保护。
        if not _INITIALIZED:
            for word in _DOMAIN_TERMS:
                _TOKENIZER.add_word(word, freq=100000)
            _INITIALIZED = True
        for part in _SEGMENTS.findall(text):
            if "\u3400" <= part[0] <= "\u9fff":
                terms.extend(word for word in _TOKENIZER.lcut(part, HMM=False) if word.strip())
            else:
                terms.append(part.lower())
    return terms


@dataclass(frozen=True)
class BM25Entry:
    """只读缓存：查询不修改 retriever.k 和词频统计。"""
    retriever: BM25Retriever | None
    chunks: tuple[KnowledgeChunk, ...]
    terms: tuple[frozenset[str], ...]

    def scores(self, query: str) -> dict[str, float]:
        """使用真实 get_scores，词项交集判定匹配，允许零分与负分。"""
        words = tokenize(query)
        if not words or self.retriever is None:
            return {}
        values = self.retriever.vectorizer.get_scores(words)
        if len(values) != len(self.chunks) or not np.isfinite(values).all():
            raise ValueError("invalid BM25 scores")
        query_terms = set(words)
        return {chunk.chunk_id: float(value) for chunk, terms, value in zip(self.chunks, self.terms, values)
                if query_terms.intersection(terms)}

    def candidates(self, query: str, limit: int, values: dict[str, float] | None = None) -> list[tuple[KnowledgeChunk, float]]:
        """按真实分数稳定排序，排除无词项交集的 invoke 兜底结果。"""
        values = self.scores(query) if values is None else values
        matches = [(chunk, values[chunk.chunk_id]) for chunk in self.chunks if chunk.chunk_id in values]
        return sorted(matches, key=lambda item: (-item[1], item[0].chunk_id))[:limit]


class BM25Cache:
    """缓存上限为语料实例数；构建锁防止并发冷查询重复构建。"""

    def __init__(self, max_entries: int = 16):
        """同一共享缓存服务四个库，每项对应一种版本和语言条件。"""
        if max_entries < 1:
            raise ValueError("BM25 cache limit must be positive")
        self.max_entries = max_entries
        self._entries = OrderedDict()
        self._lock = RLock()
        self.build_count = 0

    def get(self, store, metadata: dict, language: str | None = None) -> BM25Entry:
        """先按语言过滤，再分页取 documents/metadatas，不请求 embeddings。"""
        language = normalize_language(language) if language else None
        key = (store.knowledge_base, metadata["snapshot_version"], language, LEXICAL_VERSION)
        with self._lock:
            if key in self._entries:
                self._entries.move_to_end(key)
                return self._entries[key]
            chunks = tuple(store.documents(metadata, language))
            terms = tuple(frozenset(tokenize(chunk.embedding_text())) for chunk in chunks)
            retriever = None
            # 空语料/全空词项绕过 rank_bm25 初始化，避免除零。
            if chunks and any(terms):
                retriever = BM25Retriever.from_documents(
                    [Document(page_content=chunk.embedding_text(), metadata={"chunk_id": chunk.chunk_id}) for chunk in chunks],
                    preprocess_func=tokenize, bm25_params={"k1": 1.5, "b": 0.75}, k=20)
            entry = BM25Entry(retriever, chunks, terms)
            self._entries[key] = entry
            self.build_count += 1
            while len(self._entries) > self.max_entries:
                self._entries.popitem(last=False)
            return entry

    def discard(self, knowledge_base: str, version: str) -> None:
        """失败构建不能留下指向已删除 collection 的缓存。"""
        with self._lock:
            for key in list(self._entries):
                if key[:2] == (knowledge_base, version):
                    del self._entries[key]
