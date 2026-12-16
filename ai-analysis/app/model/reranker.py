"""Lazy local cross-encoder for reranking retrieved knowledge chunks."""
# 本地重排适配层：联合读取问题与候选正文，重新估计候选的相关性排序。

from math import isfinite
from threading import Lock
from app.observability.review_trace import traced


# 给召回候选排序的本地模型封装；分数是排序依据，不是审核正确概率。
class LocalReranker:
    # 保存模型、缓存和线程设置，使用锁保护延迟加载及共享推理实例。
    def __init__(self, model_name: str, cache_dir: str, threads: int = 2) -> None:
        self.model_name = model_name
        self.cache_dir = cache_dir
        self.threads = threads
        self._model = None
        self._lock = Lock()

    # 候选为空直接返回；否则加载 Cross-Encoder，计算问题与各正文的配对分数并校验数量和有限性。
    @traced("tool", "reranker.rerank")
    def rerank(self, query: str, documents: list[str]) -> list[float]:
        if not documents:
            return []
        with self._lock:
            if self._model is None:
                from fastembed.rerank.cross_encoder import TextCrossEncoder

                self._model = TextCrossEncoder(
                    model_name=self.model_name, cache_dir=self.cache_dir, threads=self.threads,
                )
            scores = [float(score) for score in self._model.rerank(query, documents, batch_size=16)]
        if len(scores) != len(documents) or not all(isfinite(score) for score in scores):
            raise ValueError("reranker returned invalid scores")
        return scores
