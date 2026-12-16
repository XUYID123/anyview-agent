"""Knowledge search and citation contracts."""
# 知识检索契约：定义查询参数以及可追溯知识来源、分数和关联图片信息。

from typing import Literal

from pydantic import BaseModel, Field


# 库名仅允许四个固定值，防止接口随意选择未知知识服务。
KnowledgeMode = Literal["adaptive", "corrective", "self", "resume"]


# 检索请求：指定查询、语言、返回数量、目标库和可选历史快照。
class KnowledgeSearchRequest(BaseModel):
    query: str = Field(min_length=1, max_length=5_000)
    language: str | None = Field(default=None, max_length=32)
    top_k: int = Field(default=5, ge=1, le=10)
    knowledge_base: KnowledgeMode = "adaptive"
    snapshot_version: str | None = None


# 可追溯知识证据：正文/来源身份、库版本、各路排序分数及关联图片编号。
class KnowledgeSource(BaseModel):
    # 引用编号用于模型输出；片段/文档/正文哈希与快照用于服务端真实性核对。
    citation_id: str = ""
    chunk_id: str = ""
    document_id: str = ""
    content_hash: str = ""
    knowledge_base: str = ""
    snapshot_version: str = ""
    title: str
    source: str
    category: str = "general"
    language: str = "general"
    # score 保留 RRF 融合值；各路原始分数另存，不能将这些分数当成正确概率。
    score: float = 0.0
    excerpt: str = ""
    section: str = ""
    vector_score: float = 0.0
    keyword_score: float = 0.0
    rerank_score: float | None = None
    asset_ids: list[str] = Field(default_factory=list)


# 检索响应容器：没有相关资料时 items 为空列表。
class KnowledgeSearchResponse(BaseModel):
    items: list[KnowledgeSource] = Field(default_factory=list)
