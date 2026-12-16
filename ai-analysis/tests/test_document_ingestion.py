"""正式入库回归：使用真实本地解析和 SQLite，向量模型使用可控替身。"""

import asyncio
from contextlib import asynccontextmanager
from hashlib import sha256
from pathlib import Path
import time

from fastapi import FastAPI
from fastapi.testclient import TestClient
from langchain_core.embeddings import Embeddings
import pytest

from app.documents.contracts import DocumentParserUnavailable
from app.documents.ingestion import DocumentIngestionService
from app.documents.preprocessing import DocumentPreprocessor
from app.interfaces.document_ingestion_routes import router as ingestion_router
from app.interfaces.routes import router
from app.knowledge.assets import ImageAssetStore
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.service import KnowledgeService
from app.settings import Settings


class TestEmbeddings(Embeddings):
    """固定非零向量；开关仅模拟索引阶段故障，不访问真实模型。"""

    __test__ = False

    def __init__(self):
        self.fail = False

    def embed_documents(self, texts):
        if self.fail:
            raise RuntimeError("embedding unavailable")
        return [self.embed_query(text) for text in texts]

    def embed_query(self, text):
        return [1.0, 0.0]


class CountingPreprocessor:
    """保留真实 TXT/CSV 解析，仅控制不可用故障和调用计数。"""

    def __init__(self, settings):
        self.delegate = DocumentPreprocessor(settings)
        self.calls = 0
        self.fail = False

    async def preprocess(self, *args, **kwargs):
        self.calls += 1
        if self.fail:
            raise DocumentParserUnavailable("parser unavailable")
        return await self.delegate.preprocess(*args, **kwargs)


def make_ingestion(tmp_path):
    """把全部持久化路径放入测试目录，隔离生产简历和已有索引。"""
    settings = Settings(
        _env_file=None, internal_token="test-token", document_max_bytes=1000,
        document_storage_path=str(tmp_path / "documents"),
        document_ingestion_index_path=str(tmp_path / "tasks.sqlite3"),
        knowledge_asset_path=str(tmp_path / "assets"),
        knowledge_asset_index_path=str(tmp_path / "assets.sqlite3"),
    )
    embeddings = TestEmbeddings()
    services = {
        mode: KnowledgeService(tmp_path / "knowledge" / mode, embeddings, tmp_path / f"{mode}.sqlite3", "test-model", knowledge_base=mode)
        for mode in ("adaptive", "corrective", "self", "resume")
    }
    registry = KnowledgeRegistry(services["adaptive"], services["corrective"], services["self"], services["resume"])
    parser = CountingPreprocessor(settings)
    assets = ImageAssetStore(settings)
    service = DocumentIngestionService(settings, parser, registry, assets)
    return service, registry, embeddings, parser, settings


@pytest.mark.asyncio
async def test_ingestion_persists_original_and_publishes_retrievable_markdown(tmp_path):
    service, registry, _, parser, _ = make_ingestion(tmp_path)
    content = "# 标题\n\n检查空指针。".encode()
    submitted = await service.ingest("../../资料.md", content, knowledge_base="self", knowledge_language="java")
    assert submitted.status == "UPLOADED"
    assert service.files.path(submitted.document_id, "original.bin").read_bytes() == content
    assert not (registry["self"].root / submitted.source).exists()
    assert await service.process_pending_once()
    record = await service.get(submitted.document_id)
    assert record.status == "READY" and record.parser == "plain_text" and parser.calls == 1
    assert record.sha256 == sha256(content).hexdigest() and record.attempts == 1
    assert service.files.path(record.document_id, "document.md").read_text(encoding="utf-8").startswith("---\ntitle: 资料")
    results = await registry["self"].search("空指针", "java", 1)
    assert results[0].source == record.source
    assert registry["adaptive"].status()["document_count"] == 0
    restarted, _, _, _, _ = make_ingestion(tmp_path)
    assert (await restarted.get(record.document_id)).status == "READY"


@pytest.mark.asyncio
async def test_parser_failure_preserves_input_and_retry_completes(tmp_path):
    service, registry, _, parser, _ = make_ingestion(tmp_path)
    parser.fail = True
    submitted = await service.ingest("a.txt", b"hello")
    await service.process_pending_once()
    failed = await service.get(submitted.document_id)
    assert failed.status == "FAILED" and failed.failed_stage == "PARSING"
    assert failed.error_type == "DocumentParserUnavailable"
    assert service.files.path(failed.document_id, "original.bin").read_bytes() == b"hello"
    assert not (registry["adaptive"].root / failed.source).exists()
    parser.fail = False
    assert (await service.retry(failed.document_id)).status == "UPLOADED"
    await service.process_pending_once()
    assert (await service.get(failed.document_id)).status == "READY"
    assert (await service.get(failed.document_id)).attempts == 2


@pytest.mark.asyncio
async def test_index_failure_rolls_back_source_and_retry_reuses_parse(tmp_path):
    service, registry, embeddings, parser, _ = make_ingestion(tmp_path)
    registry["adaptive"].publish_markdown("baseline.md", "# 基线\n旧资料")
    old_version = registry["adaptive"].status()["snapshot_version"]
    embeddings.fail = True
    submitted = await service.ingest("new.md", b"# New\nnew content")
    await service.process_pending_once()
    failed = await service.get(submitted.document_id)
    assert failed.status == "FAILED" and failed.failed_stage == "INDEXING"
    assert service.files.path(failed.document_id, "document.md").exists()
    assert not (registry["adaptive"].root / failed.source).exists()
    assert registry["adaptive"].status()["snapshot_version"] == old_version
    # 普通 reload 也不能收录失败文档；旧片段向量可复用。
    assert registry["adaptive"].reload()["document_count"] == 1
    embeddings.fail = False
    await service.retry(failed.document_id)
    await service.process_pending_once()
    assert (await service.get(failed.document_id)).status == "READY"
    assert parser.calls == 1
    assert registry["adaptive"].status()["document_count"] == 2


@pytest.mark.asyncio
async def test_restart_recovers_inflight_task_and_worker_drains_it(tmp_path):
    service, _, _, _, _ = make_ingestion(tmp_path)
    record = await service.ingest("resume.txt", b"resume")
    # 模拟进程在领取任务后被终止，数据库已写 PARSING 但尚无解析产物。
    assert service.store.claim().status == "PARSING"
    restarted, _, _, _, _ = make_ingestion(tmp_path)
    await restarted.start()
    try:
        for _ in range(100):
            current = await restarted.get(record.document_id)
            if current.status in {"READY", "FAILED"}:
                break
            await asyncio.sleep(0.02)
        assert current.status == "READY" and current.attempts == 2
    finally:
        await restarted.stop()


@pytest.mark.asyncio
async def test_concurrent_submissions_do_not_drop_documents(tmp_path):
    service, registry, _, _, _ = make_ingestion(tmp_path)
    records = await asyncio.gather(service.ingest("a.txt", b"first"), service.ingest("b.txt", b"second"))
    await asyncio.gather(service.process_pending_once(), service.process_pending_once())
    completed = await asyncio.gather(*(service.get(record.document_id) for record in records))
    assert all(record.status == "READY" for record in completed)
    assert registry["adaptive"].status()["document_count"] == 2


@pytest.mark.asyncio
async def test_optional_resume_and_unsupported_file_do_not_publish(tmp_path):
    """未注册的库在保存前拒绝；不支持的格式保留输入并记录解析失败。"""
    service, registry, _, _, settings = make_ingestion(tmp_path)
    review_only = KnowledgeRegistry(registry["adaptive"], registry["corrective"], registry["self"])
    service = DocumentIngestionService(settings, service.preprocessor, review_only, service.assets)
    with pytest.raises(KeyError):
        await service.ingest("a.txt", b"hello", knowledge_base="resume")
    assert list(service.files.root.iterdir()) == []
    record = await service.ingest("unknown.xyz", b"unrecognized content")
    with pytest.raises(FileNotFoundError):
        await service.artifact(record.document_id, "document.md")
    await service.process_pending_once()
    failed = await service.get(record.document_id)
    assert failed.status == "FAILED" and failed.error_type == "UnsupportedDocumentType"
    assert failed.failed_stage == "PARSING"
    assert service.files.path(record.document_id, "original.bin").exists()
    assert not (registry["adaptive"].root / record.source).exists()


def test_ingestion_http_lifecycle_artifacts_auth_and_preview(tmp_path):
    service, _, _, _, settings = make_ingestion(tmp_path)

    @asynccontextmanager
    async def lifespan(app):
        await service.start()
        try:
            yield
        finally:
            await service.stop()

    app = FastAPI(lifespan=lifespan)
    app.state.settings, app.state.document_ingestion = settings, service
    app.state.document_preprocessor = DocumentPreprocessor(settings)
    app.include_router(router)
    app.include_router(ingestion_router)
    headers = {"X-Internal-Token": "test-token"}
    with TestClient(app) as client:
        assert client.post("/api/v1/documents/ingest", files={"file": ("a.txt", b"x")}).status_code == 401
        assert client.post("/api/v1/documents/ingest", headers=headers, files={"file": ("a.txt", b"")}).status_code == 422
        assert client.post("/api/v1/documents/ingest", headers=headers, files={"file": ("a.txt", b"x" * 1001)}).status_code == 413
        # 预览不会创建任何入库任务或原文件目录。
        assert client.post("/api/v1/documents/preprocess", headers=headers, files={"file": ("a.txt", b"preview")}).status_code == 200
        assert list(service.files.root.iterdir()) == []
        response = client.post("/api/v1/documents/ingest", headers=headers, files={"file": ("a.csv", b"name,score\nAlice,90\n")})
        assert response.status_code == 202
        document_id = response.json()["document_id"]
        url = f"/api/v1/documents/{document_id}"
        for _ in range(100):
            state = client.get(url, headers=headers).json()
            if state["status"] in {"READY", "FAILED"}:
                break
            time.sleep(0.02)
        assert state["status"] == "READY" and state["parser"] == "spreadsheet"
        assert client.get(url + "/original", headers=headers).content == b"name,score\nAlice,90\n"
        assert "Alice" in client.get(url + "/markdown", headers=headers).text
        assert client.get(url + "/result", headers=headers).json()["elements"][0]["type"] == "Table"
        assert client.post(url + "/retry", headers=headers).status_code == 409
        assert client.get("/api/v1/documents/unknown", headers=headers).status_code == 404
        assert client.get(url + "/original").status_code == 401


def test_publish_markdown_restores_existing_file_on_index_failure(tmp_path):
    _, registry, embeddings, _, _ = make_ingestion(tmp_path)
    kb = registry["resume"]
    kb.publish_markdown("resume.md", "# Old\nold resume")
    old_version = kb.status()["snapshot_version"]
    embeddings.fail = True
    with pytest.raises(RuntimeError):
        kb.publish_markdown("resume.md", "# New\nnew resume")
    assert (kb.root / "resume.md").read_text(encoding="utf-8") == "# Old\nold resume"
    assert kb.status()["snapshot_version"] == old_version
    with pytest.raises(ValueError):
        kb.publish_markdown("../escaped.md", "x")
