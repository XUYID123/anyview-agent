"""本地文本向量模型；查询和文档使用同一模型空间。"""
# 本地向量适配层：以相同模型空间编码文档和问题，供语义召回使用。

from threading import Lock

from langchain_core.embeddings import Embeddings
from app.observability.review_trace import traced


# 实现 LangChain Embeddings 契约，内部复用延迟加载的本地 FastEmbed 模型。
class LocalEmbeddings(Embeddings):
    # 只保存模型名称、缓存目录与锁；实例化时不下载或加载模型。
    def __init__(self, model_name: str, cache_dir: str) -> None:
        self.model_name = model_name
        self.cache_dir = cache_dir
        self._model = None
        self._lock = Lock()

    # 首次使用才导入并创建 FastEmbed 模型，之后复用；每次本地推理配置两个线程。
    def _load(self):
        # 延迟下载和加载，健康检查及查看索引状态不触发模型下载。
        if self._model is None:
            from fastembed import TextEmbedding

            self._model = TextEmbedding(
                model_name=self.model_name, cache_dir=self.cache_dir, threads=2,
            )
        return self._model

    # 锁内按 passage_embed 编码，转为浮点列表显式传给 Chroma，模型缓存和锁继续复用。
    def embed_documents(self, texts: list[str]) -> list[list[float]]:
        with self._lock:
            return [v.tolist() for v in self._load().passage_embed(texts, batch_size=16)]

    # 锁内按查询模式编码一条文本；查询与文档使用同一模型但对应不同编码入口。
    @traced("tool", "embedding.embed_query")
    def embed_query(self, text: str) -> list[float]:
        with self._lock:
            return next(iter(self._load().query_embed(text))).tolist()
