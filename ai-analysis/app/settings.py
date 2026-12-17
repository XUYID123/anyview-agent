"""AI analysis service configuration."""
# 配置中心：声明环境变量对应的参数、默认值和取值限制，供所有服务组件复用。

from functools import lru_cache
from pathlib import Path
from typing import Literal

from pydantic import Field, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


# 所有相对持久化路径统一以 ai-analysis 目录为基准，避免启动目录变化生成第二份数据。
SERVICE_ROOT = Path(__file__).resolve().parent.parent

# 集中声明配置字段；Field 的上下界在加载时校验，敏感值从环境配置读取。
class Settings(BaseSettings):
    # 远端生成模型配置：密钥为空时审核不可用，摘要可配置不同模型。
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"
    deepseek_model: str = "deepseek-flash"
    deepseek_summary_model: str = "deepseek-flash"

    # 会话 SQLite 保留；四个旧知识索引路径仅供显式迁移命令使用。
    checkpoint_path: str = "./data/checkpoints.sqlite3"
    checkpointer_backend: Literal["sqlite", "memory"] = "sqlite"
    chroma_persist_path: str = "./chroma_db"
    knowledge_snapshot_path: str = "./data/knowledge_snapshots"
    knowledge_bm25_cache_entries: int = Field(default=16, ge=1, le=256)
    knowledge_chroma_page_size: int = Field(default=256, ge=1, le=1000)
    knowledge_base_path: str = str(Path(__file__).resolve().parent.parent / "knowledge_base")
    knowledge_index_path: str = "./data/knowledge.sqlite3"
    corrective_knowledge_base_path: str = str(Path(__file__).resolve().parent.parent / "knowledge_base_corrective")
    corrective_knowledge_index_path: str = "./data/corrective_knowledge.sqlite3"
    self_knowledge_base_path: str = str(Path(__file__).resolve().parent.parent / "knowledge_base_self")
    self_knowledge_index_path: str = "./data/self_knowledge.sqlite3"
    resume_knowledge_base_path: str = str(Path(__file__).resolve().parent.parent / "knowledge_base_resume")
    resume_knowledge_index_path: str = "./data/resume_knowledge.sqlite3"
    # 图像资产独立存储；local 使用文件和 SQLite，s3 使用对象存储与签名地址。
    knowledge_asset_backend: Literal["local", "s3"] = "local"
    knowledge_asset_path: str = "./data/knowledge_assets"
    knowledge_asset_index_path: str = "./data/knowledge_assets.sqlite3"
    knowledge_asset_max_image_bytes: int = Field(default=10_000_000, ge=1_000, le=100_000_000)
    knowledge_asset_s3_bucket: str = ""
    knowledge_asset_s3_prefix: str = "knowledge-assets"
    knowledge_asset_s3_endpoint_url: str = ""
    knowledge_asset_s3_region: str = ""
    knowledge_asset_presign_seconds: int = Field(default=300, ge=30, le=3600)
    # 检索预算及模型参数：重排决定候选顺序，Top-K 决定实际送给审核模型的片段数量。
    knowledge_top_k: int = Field(default=3, ge=1, le=10)
    embedding_model: str = "BAAI/bge-small-zh-v1.5"
    embedding_cache_path: str = "./data/models"
    knowledge_rerank_enabled: bool = True
    knowledge_rerank_mode: Literal["always", "auto", "off"] = "auto"
    knowledge_rerank_min_margin: float = Field(default=0.008, ge=0.0, le=1.0)
    knowledge_max_chunks_per_source: int = Field(default=1, ge=0, le=10)
    knowledge_reranker_model: str = "BAAI/bge-reranker-base"
    knowledge_rerank_candidates: int = Field(default=20, ge=10, le=100)
    # 切块大小和重叠以字符计算；相似度阈值仅作用于向量召回，不限制关键词召回。
    knowledge_chunk_size: int = Field(default=450, ge=100, le=800)
    knowledge_chunk_overlap: int = Field(default=60, ge=0)
    knowledge_min_similarity: float = Field(default=0.45, ge=0, le=1)
    # 内部接口鉴权可选；45 秒是每次模型调用的超时，不是整个审核流程总时限。
    internal_token: str = ""
    model_timeout_seconds: float = 45.0
    # 模型重试显式执行，才能逐次记录超时、错误与等待时间；默认仍为最多两次重试。
    model_max_retries: int = Field(default=2, ge=0, le=5)
    # 仅带评估编号的请求记录完整源码/上下文，普通请求默认不产出评估日志。
    evaluation_trace_enabled: bool = False
    evaluation_trace_path: str = "./data/evaluation_traces"
    # LangSmith 是可选的远端追踪服务；读取本地 .env 后显式传给 SDK，不依赖修改进程环境。
    langsmith_tracing: bool = False
    langsmith_api_key: str = ""
    langsmith_endpoint: str = "https://api.smith.langchain.com"
    langsmith_project: str = "anyview-tutoring-dev"
    langsmith_workspace_id: str = ""
    # 默认仅发送调用结构/指标；需要查看代码、Prompt、知识正文及回答时再显式关闭隐藏。
    langsmith_hide_inputs: bool = True
    langsmith_hide_outputs: bool = True
    langsmith_flush_timeout_seconds: float = Field(default=5, ge=0.1, le=30)
    # 教学审核预算与旧多角色预算分开；默认一次诊断，最多一次补充检索后再诊断。
    tutoring_react_steps: int = Field(default=1, ge=0, le=1)
    tutoring_max_output_tokens: int = Field(default=1200, ge=256, le=4096)
    tutoring_model_max_retries: int = Field(default=0, ge=0, le=1)
    tutoring_thinking: Literal["disabled", "enabled", "provider_default"] = "disabled"
    tutoring_timeout_seconds: float = Field(default=70, ge=1, le=180)
    tutoring_context_chars: int = Field(default=32000, ge=8000, le=64000)
    tutoring_code_chars: int = Field(default=16000, ge=1000, le=40000)
    tutoring_rag_top_k: int = Field(default=2, ge=1, le=3)
    tutoring_initial_rerank: bool = False
    tutoring_question_path: str = "./resources/tutoring_questions.json"
    # 远端文档解析配置：轮询间隔和任务截止时间独立于生成模型超时。
    mineru_api_url: str = ""
    mineru_api_key: str = ""
    mineru_tier: str = "standard"
    mineru_poll_interval_seconds: float = 2.0
    mineru_poll_timeout_seconds: float = 600.0
    document_max_bytes: int = Field(default=25_000_000, ge=1_000, le=100_000_000)
    # 正式入库：原文件/解析产物与知识目录分开，SQLite 同时保存任务状态和待处理队列。
    document_storage_path: str = "./data/documents"
    document_ingestion_index_path: str = "./data/documents.sqlite3"
    # 历史压缩策略：默认超过 8 条时压缩，保留最近 4 条。
    summary_trigger_turns: int = 8
    recent_turns_to_keep: int = 4

    # 自动读取 .env 和环境变量；未声明的配置项被忽略，便于兼容额外服务配置。
    model_config = SettingsConfigDict(env_file=str(SERVICE_ROOT / ".env"), env_file_encoding="utf-8", extra="ignore")

    @field_validator("checkpoint_path", "chroma_persist_path", "knowledge_snapshot_path",
                     "knowledge_base_path", "corrective_knowledge_base_path", "self_knowledge_base_path", "resume_knowledge_base_path",
                     "knowledge_index_path", "corrective_knowledge_index_path", "self_knowledge_index_path", "resume_knowledge_index_path",
                     "embedding_cache_path", "knowledge_asset_path", "knowledge_asset_index_path",
                     "document_storage_path", "document_ingestion_index_path", "evaluation_trace_path",
                     "tutoring_question_path", mode="after")
    @classmethod
    def resolve_storage_path(cls, value: str) -> str:
        """绝对路径原样定位；相对路径统一锚定服务根目录，不依赖当前工作目录。"""
        path = Path(value).expanduser()
        return str((path if path.is_absolute() else SERVICE_ROOT / path).resolve())


# 创建并缓存配置对象；BaseSettings 读取环境变量和 .env，避免每次请求重新解析。
@lru_cache
def get_settings() -> Settings:
    return Settings()
