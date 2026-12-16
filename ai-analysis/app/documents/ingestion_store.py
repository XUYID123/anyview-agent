"""文档入库任务仓库：SQLite 状态就是本地持久化队列。"""

from contextlib import closing
from datetime import datetime, timezone
from pathlib import Path
import sqlite3
from typing import Literal

from pydantic import BaseModel, Field

from app.documents.contracts import ParserChoice, ParserName
from app.knowledge.schemas import KnowledgeMode


IngestionStatus = Literal["UPLOADED", "PARSING", "PARSED", "INDEXING", "READY", "FAILED"]


def utc_now() -> str:
    """所有任务时间采用 UTC，便于不同环境比较。"""
    return datetime.now(timezone.utc).isoformat()


class DocumentIngestionResponse(BaseModel):
    """对外任务状态；文件内部绝对路径不出现在响应中。"""

    document_id: str
    knowledge_base: KnowledgeMode
    filename: str
    status: IngestionStatus = "UPLOADED"
    sha256: str
    media_type: str = "application/octet-stream"
    parser: ParserName | None = None
    attempts: int = 0
    source: str
    warnings: list[str] = Field(default_factory=list)
    failed_stage: str | None = None
    error_type: str | None = None
    error: str | None = None
    index: dict | None = None
    created_at: str
    updated_at: str


class IngestionTask(DocumentIngestionResponse):
    """私有执行参数随任务持久化，重启时无需再次向客户端取文件。"""

    original_filename: str
    requested_parser: ParserChoice = "auto"
    language: str = "auto"
    complex_layout: bool = False
    title: str
    knowledge_language: str = "general"
    category: str = "general"
    tags: str = ""

    def public(self) -> DocumentIngestionResponse:
        """只投影公共字段，避免把处理控制参数当成最终解析结果。"""
        return DocumentIngestionResponse.model_validate(self.model_dump())


class IngestionStore:
    """使用短事务领取任务；文件操作和解析不占用数据库事务。"""

    def __init__(self, path: Path):
        self.path = path
        path.parent.mkdir(parents=True, exist_ok=True)
        with closing(sqlite3.connect(path, timeout=30)) as db, db:
            db.execute("""CREATE TABLE IF NOT EXISTS document_ingestion (
                document_id TEXT PRIMARY KEY, status TEXT NOT NULL,
                created_at TEXT NOT NULL, payload TEXT NOT NULL
            )""")
            db.execute("CREATE INDEX IF NOT EXISTS document_ingestion_queue ON document_ingestion(status, created_at)")

    def create(self, task: IngestionTask) -> None:
        """原文件保存完成后才登记可领取任务。"""
        with closing(sqlite3.connect(self.path, timeout=30)) as db, db:
            db.execute("INSERT INTO document_ingestion VALUES (?, ?, ?, ?)", (
                task.document_id, task.status, task.created_at, task.model_dump_json(),
            ))

    def get(self, document_id: str) -> IngestionTask | None:
        """按服务生成的文档 ID 查询，SQL 参数与文本分开。"""
        with closing(sqlite3.connect(self.path, timeout=30)) as db:
            row = db.execute("SELECT payload FROM document_ingestion WHERE document_id=?", (document_id,)).fetchone()
        return IngestionTask.model_validate_json(row[0]) if row else None

    def save(self, task: IngestionTask) -> None:
        """每个阶段都写入状态，进程退出后仍保留进度与失败信息。"""
        task.updated_at = utc_now()
        with closing(sqlite3.connect(self.path, timeout=30)) as db, db:
            db.execute("UPDATE document_ingestion SET status=?, payload=? WHERE document_id=?", (
                task.status, task.model_dump_json(), task.document_id,
            ))

    def claim(self) -> IngestionTask | None:
        """在一个写事务内取最早的待处理任务，避免重复领取。"""
        with closing(sqlite3.connect(self.path, timeout=30)) as db, db:
            db.execute("BEGIN IMMEDIATE")
            row = db.execute("SELECT payload FROM document_ingestion WHERE status='UPLOADED' ORDER BY created_at LIMIT 1").fetchone()
            if row is None:
                return None
            task = IngestionTask.model_validate_json(row[0])
            task.status, task.updated_at = "PARSING", utc_now()
            task.attempts += 1
            db.execute("UPDATE document_ingestion SET status=?, payload=? WHERE document_id=?", (
                task.status, task.model_dump_json(), task.document_id,
            ))
            return task

    def retry(self, document_id: str) -> IngestionTask:
        """只有失败任务可以重新排队；同一文档 ID 和原文件继续使用。"""
        with closing(sqlite3.connect(self.path, timeout=30)) as db, db:
            db.execute("BEGIN IMMEDIATE")
            row = db.execute("SELECT payload FROM document_ingestion WHERE document_id=?", (document_id,)).fetchone()
            if row is None:
                raise KeyError(document_id)
            task = IngestionTask.model_validate_json(row[0])
            if task.status != "FAILED":
                raise ValueError("only failed documents can be retried")
            task.status, task.updated_at = "UPLOADED", utc_now()
            task.error = task.error_type = task.failed_stage = None
            db.execute("UPDATE document_ingestion SET status=?, payload=? WHERE document_id=?", (
                task.status, task.model_dump_json(), task.document_id,
            ))
            return task

    def recover(self) -> None:
        """单进程启动时重新排队未完成任务，已保存的解析产物可直接复用。"""
        with closing(sqlite3.connect(self.path, timeout=30)) as db, db:
            rows = db.execute("SELECT payload FROM document_ingestion WHERE status IN ('PARSING','PARSED','INDEXING')").fetchall()
            for row in rows:
                task = IngestionTask.model_validate_json(row[0])
                task.status, task.updated_at = "UPLOADED", utc_now()
                db.execute("UPDATE document_ingestion SET status=?, payload=? WHERE document_id=?", (
                    task.status, task.model_dump_json(), task.document_id,
                ))
