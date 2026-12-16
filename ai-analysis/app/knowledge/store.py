"""知识存储兼容导出；旧 SQLite 写入器已移除，迁移只读入口见 migrate.py。"""
# 在线知识服务统一使用 ChromaStore，不再构造原 VectorStore。
from app.knowledge.chroma_store import ChromaStore

__all__ = ["ChromaStore"]
