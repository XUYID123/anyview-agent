"""真实 PersistentClient、BM25Retriever、jieba 验收；模型替身不下载外部权重。"""
import asyncio
import base64
from concurrent.futures import ThreadPoolExecutor
from dataclasses import asdict
from hashlib import sha256
import json
import os
from pathlib import Path
import sqlite3
import subprocess
import sys
from langchain_community.retrievers import BM25Retriever
import pytest
from app.documents.storage import atomic_write
from app.knowledge.bm25 import BM25Cache, BM25Entry, tokenize
from app.knowledge.common import normalize_vectors
from app.knowledge.factory import create_knowledge_registry
from app.knowledge.migrate import migrate_database
from app.knowledge.rollback import activate_previous_snapshot
from app.knowledge.service import KnowledgeService
from app.knowledge.service import KnowledgeNotReady
from app.knowledge.splitter import KnowledgeChunk
from app.settings import Settings, SERVICE_ROOT
from tests.test_document_ingestion import make_ingestion
from tests.test_knowledge import FakeEmbeddings, make_service, write_document


def test_real_process_restart_and_pinned_history(tmp_path):
    """独立进程建库并退出，再在父进程读取，避免仅重建 Python 对象伪装重启。"""
    root = tmp_path / "docs"
    write_document(root, "old.md", "zero")
    code = "from pathlib import Path; from tests.test_knowledge import make_service; import sys; s=make_service(Path(sys.argv[1])); s.reload()"
    subprocess.run([sys.executable, "-c", code, str(tmp_path)], cwd=SERVICE_ROOT, check=True,
                   capture_output=True, timeout=60, env=os.environ.copy())
    service = make_service(tmp_path)
    metadata = service.store.metadata()
    old = service._search("denominator", "java", 1)[0]
    assert old.vector_score == 1 and old.keyword_score == 0
    assert isinstance(service.bm25.get(service.store, metadata, "java").retriever, BM25Retriever)
    write_document(root, "old.md", "null")
    service.reload()
    assert service._search("denominator", "java", 1, old.snapshot_version)[0].excerpt == old.excerpt
    assert service.validate_source(old)
    assert not service.validate_source(old.model_copy(update={"content_hash": "forged"}))


def test_four_libraries_shared_client_and_stable_paths(tmp_path, monkeypatch):
    """任意启动目录使用相同配置；四库同一客户端、不同 collection/manifest。"""
    settings = Settings(_env_file=None, chroma_persist_path=str(tmp_path / "chroma"),
        knowledge_snapshot_path=str(tmp_path / "snapshots"), knowledge_rerank_enabled=False,
        knowledge_base_path=str(tmp_path / "adaptive"), corrective_knowledge_base_path=str(tmp_path / "corrective"),
        self_knowledge_base_path=str(tmp_path / "self"), resume_knowledge_base_path=str(tmp_path / "resume"))
    registry = create_knowledge_registry(settings)
    clients, collections = set(), set()
    for mode in registry.modes:
        service = registry[mode]
        service.embeddings = FakeEmbeddings()
        write_document(service.root, "same.md", f"zero {mode}", "java")
        service.reload()
        clients.add(id(service.store.client))
        collections.add(service.store.metadata()["collection"])
        result = service._search("denominator", "java", 1)
        assert result[0].knowledge_base == mode and mode in result[0].excerpt
    assert len(clients) == 1 and len(collections) == 4
    before = Settings(_env_file=None).chroma_persist_path
    monkeypatch.chdir(tmp_path)
    assert Settings(_env_file=None).chroma_persist_path == before == str(SERVICE_ROOT / "chroma_db")


def test_language_filter_applied_before_bm25_and_vector(tmp_path):
    """general + java 的 BM25 不包含 python；c++ 别名与原始语言元数据兼容。"""
    for name, language in (("common", "general"), ("j", "java"), ("p", "python"), ("c", "c++")):
        write_document(tmp_path / "docs", name + ".md", f"zero {name}", language)
    service = make_service(tmp_path)
    service.reload()
    entry = service.bm25.get(service.store, service.store.metadata(), "java")
    assert {chunk.language for chunk in entry.chunks} == {"general", "java"}
    assert {item.language for item in service._search("denominator", "java", 10)} == {"general", "java"}
    assert {item.language for item in service._search("denominator", "cpp", 10)} == {"general", "c++"}


def test_metadata_original_excerpt_assets_and_fusion_dedup(tmp_path):
    """融合两路同片段只返回一项；正文没有人为拼入的标题/标签。"""
    root = tmp_path / "docs"
    root.mkdir()
    raw = "---\ntitle: 标题\nlanguage: java\ncategory: runtime\ntags: 审核,空指针\n---\n\n## 节\nzero ![图](asset://" + "a" * 32 + ")"
    (root / "a.md").write_text(raw, encoding="utf-8")
    service = make_service(tmp_path)
    service.reload()
    item = service._search("zero", "java", 10)[0]
    assert len(service._search("zero", "java", 10)) == 1
    assert item.category == "runtime" and item.title == "标题" and "标题" not in item.excerpt
    assert item.score == round(2 / 61, 6)
    assert item.document_id == sha256(b"a.md").hexdigest()
    assert item.content_hash == sha256(item.excerpt.encode()).hexdigest()
    assert item.asset_ids == ["a" * 32]
    chunk_id = item.chunk_id
    stored = service.store.collection(service.store.metadata()).get(ids=[chunk_id], include=["metadatas", "documents"])
    assert json.loads(stored["metadatas"][0]["tags"]) == ["审核", "空指针"]
    assert stored["documents"][0] == item.excerpt and service.validate_source(item)


@pytest.mark.parametrize("second", [False, True])
def test_keyword_hit_with_zero_or_negative_score_and_no_vector_match(tmp_path, second):
    """少量文档下 Okapi IDF 为零/负数，词项相交仍应召回，不能套用旧 score>0。"""
    write_document(tmp_path / "docs", "one.md", "rare_identifier zero")
    if second:
        write_document(tmp_path / "docs", "two.md", "null")
    service = make_service(tmp_path)
    service.reload()
    result = service._search("rare_identifier", "java", 5)
    assert len(result) == 1 and result[0].source == "one.md"
    assert result[0].vector_score == 0 and result[0].keyword_score <= 0
    assert service._search("no_matching_identifier", "java", 5) == []


def test_jieba_same_preprocessor_and_empty_terms(tmp_path):
    """中文按词切分，英文下划线/驼峰标识符保留，不丢弃 java/python 标签词。"""
    assert "空指针" in tokenize("检查空指针")
    assert tokenize("check_null getUser Java Python") == ["check_null", "getuser", "java", "python"]
    assert tokenize("!!!") == []
    service = make_service(tmp_path)
    service.root.mkdir()
    assert service.reload()["chunk_count"] == 0
    assert service._search("empty", "java", 5) == []
    # 全空词项语料独立处理，rank_bm25 不初始化空 IDF 表。
    empty = KnowledgeChunk("id", "", "", "general", "general", "", "!!!", ())
    entry = BM25Entry(None, (empty,), (frozenset(),))
    assert entry.candidates("abc", 5) == []


def test_bm25_pagination_without_embeddings_lru_and_concurrent_build(tmp_path, monkeypatch):
    """并发冷访问只构建一次，分页明确排除 embeddings，LRU 不修改共享 retriever.k。"""
    for i in range(7):
        write_document(tmp_path / "docs", f"{i}.md", f"zero item_{i}")
    service = make_service(tmp_path)
    service.store.page_size = 2
    service.reload()
    cache = BM25Cache(2)
    metadata = service.store.metadata()
    collection = service.store.collection(metadata)
    real_get, includes = collection.get, []
    def get(**kwargs):
        """记录真实 SDK 分页参数，仍调用真实 collection.get。"""
        includes.append(kwargs["include"])
        return real_get(**kwargs)
    monkeypatch.setattr(collection, "get", get)
    monkeypatch.setattr(service.store, "collection", lambda _: collection)
    with ThreadPoolExecutor(max_workers=8) as pool:
        entries = list(pool.map(lambda _: cache.get(service.store, metadata, "java"), range(8)))
    assert cache.build_count == 1 and len({id(entry) for entry in entries}) == 1
    assert len(includes) == 4 and all(value == ["documents", "metadatas"] for value in includes)
    entry = entries[0]
    expected_k = entry.retriever.k
    with ThreadPoolExecutor(max_workers=8) as pool:
        hits = list(pool.map(lambda n: entry.candidates("zero", n), [1, 2, 3, 4] * 2))
    assert [len(result) for result in hits] == [1, 2, 3, 4] * 2
    assert entry.retriever.k == expected_k
    cache.get(service.store, metadata, "python")
    cache.get(service.store, metadata, None)
    assert len(cache._entries) == 2
    assert cache.get(service.store, metadata, "java") is not entry


def test_query_uses_chroma_candidates_not_full_embeddings(tmp_path, monkeypatch):
    """查询走 query_embeddings 与 where；冷 BM25 正文分页和候选按 ID 读取分开。"""
    for i in range(25):
        write_document(tmp_path / "docs", f"{i}.md", "zero")
    service = make_service(tmp_path)
    service.reload()
    service.bm25 = BM25Cache()
    collection = service.store.collection(service.store.metadata())
    real_get, real_query = collection.get, collection.query
    query_calls = []
    def get(**kwargs):
        """任何向量读取必须带有限 ids；禁止查询阶段全库 vectors 扫描。"""
        if "embeddings" in kwargs["include"]:
            assert kwargs.get("ids") and len(kwargs["ids"]) <= 20
        return real_get(**kwargs)
    def query(**kwargs):
        """记录真实近邻查询配置。"""
        query_calls.append(kwargs)
        return real_query(**kwargs)
    monkeypatch.setattr(collection, "get", get)
    monkeypatch.setattr(collection, "query", query)
    monkeypatch.setattr(service.store, "collection", lambda _: collection)
    assert len(service._search("denominator", "java", 3)) == 3
    assert query_calls[0]["n_results"] == 20
    assert query_calls[0]["query_embeddings"] and query_calls[0]["where"]
    assert collection._embedding_function is None


@pytest.mark.parametrize("bad", [[[0, 0]], [[float("nan"), 1]], [[float("inf"), 1]], [[1, 2], [1]]])
def test_reject_invalid_vectors(bad):
    """无效向量在写入前被拒绝，不能破坏已发布版本。"""
    with pytest.raises(ValueError):
        normalize_vectors(bad)


def test_count_and_dimension_validation_keep_old_snapshot(tmp_path, monkeypatch):
    """编码返回数量/维度变化必须失败，旧 collection 和版本保持可查。"""
    write_document(tmp_path / "docs", "a.md", "zero")
    service = make_service(tmp_path)
    service.reload()
    old = service.status()["snapshot_version"]
    write_document(tmp_path / "docs", "b.md", "null")
    monkeypatch.setattr(service.embeddings, "embed_documents", lambda _: [])
    with pytest.raises(ValueError, match="count"):
        service.reload()
    # 保留 a 的三维向量后，b 的二维向量不能混入同一版本。
    monkeypatch.setattr(service.embeddings, "embed_documents", lambda _: [[1, 0]])
    with pytest.raises(ValueError, match="dimension"):
        service.reload()
    assert service.status()["snapshot_version"] == old


@pytest.mark.parametrize("stage", ["add", "bm25", "manifest"])
def test_failure_before_commit_rolls_back_and_removes_staging(tmp_path, monkeypatch, stage):
    """Chroma、BM25 或 manifest 提交失败都撤回正式正文，保留旧版本。"""
    service = make_service(tmp_path)
    service.publish_markdown("a.md", "# Old\nzero")
    version = service.status()["snapshot_version"]
    def fail(*args, **kwargs):
        """模拟提交前故障。"""
        raise RuntimeError(stage)
    if stage == "add":
        monkeypatch.setattr(service.store, "add", fail)
    elif stage == "bm25":
        monkeypatch.setattr(service.bm25, "get", fail)
    else:
        monkeypatch.setattr(service.store.registry, "publish", fail)
    with pytest.raises(RuntimeError):
        service.publish_markdown("new.md", "# New\nnull")
    assert not (service.root / "new.md").exists()
    assert service.status()["snapshot_version"] == version
    assert len(service.store.client.list_collections()) == 1


def test_crash_journal_restores_unpublished_markdown_and_keeps_published(tmp_path):
    """模拟进程在正文替换后退出：根据 manifest 判断提交前/后，清理孤立构建。"""
    service = make_service(tmp_path)
    old = b"# Old\nzero"
    service.publish_markdown("a.md", old.decode())
    orphan = service.store.create("orphan")
    new = b"# New\nnull"
    atomic_write(service.journal, json.dumps({"source": "a.md", "sha256": sha256(new).hexdigest(),
        "previous": base64.b64encode(old).decode()}).encode())
    atomic_write(service.root / "a.md", new)
    service.recover()
    assert (service.root / "a.md").read_bytes() == old
    assert orphan.name not in {collection.name for collection in service.store.client.list_collections()}
    service.publish_markdown("a.md", new.decode())
    atomic_write(service.journal, json.dumps({"source": "a.md", "sha256": sha256(new).hexdigest(),
        "previous": base64.b64encode(old).decode()}).encode())
    service.recover()
    assert (service.root / "a.md").read_bytes() == new and not service.journal.exists()


@pytest.mark.asyncio
async def test_committed_task_not_ready_recovers_without_reparse_or_new_version(tmp_path):
    """发布成功但 READY 未写入任务库，重启后只补状态，不重做 OCR 或重建索引。"""
    ingestion, registry, _, parser, _ = make_ingestion(tmp_path)
    record = await ingestion.ingest("a.txt", b"zero")
    await ingestion.process_pending_once()
    task = ingestion.store.get(record.document_id)
    assert task.status == "READY"
    version = registry["adaptive"].status()["snapshot_version"]
    task.status, task.index = "INDEXING", None
    ingestion.store.save(task)
    restarted, new_registry, _, new_parser, _ = make_ingestion(tmp_path)
    restarted.store.recover()
    await restarted.process_pending_once()
    assert (await restarted.get(record.document_id)).status == "READY"
    assert new_parser.calls == 0 and new_registry["adaptive"].status()["snapshot_version"] == version


def legacy_database(path, snapshots, current):
    """测试专用旧表夹具；迁移组件本身必须始终只读。"""
    with sqlite3.connect(path) as db:
        db.execute("CREATE TABLE rag_meta(key TEXT PRIMARY KEY,value TEXT)")
        db.execute("CREATE TABLE rag_versions(version TEXT PRIMARY KEY,metadata TEXT)")
        db.execute("CREATE TABLE rag_version_chunks(version TEXT,id TEXT,payload TEXT,vector TEXT)")
        db.execute("INSERT INTO rag_meta VALUES ('snapshot_version',?)", (json.dumps(current),))
        for version, records in snapshots:
            meta = {"snapshot_version": version, "signature": "rag-v1:test-model:450:60", "document_count": len(records), "indexed_at": "legacy"}
            db.execute("INSERT INTO rag_versions VALUES (?,?)", (version, json.dumps(meta)))
            for chunk, vector in records:
                db.execute("INSERT INTO rag_version_chunks VALUES (?,?,?,?)", (version, chunk.chunk_id, json.dumps(asdict(chunk)), json.dumps(vector)))


@pytest.mark.asyncio
async def test_ready_write_failure_requeues_committed_task(tmp_path, monkeypatch):
    """真实入库的 READY 保存故障只重排补状态，正式文档继续存在。"""
    ingestion, registry, _, parser, _ = make_ingestion(tmp_path)
    original_save = ingestion.store.save
    failed = False
    def save(task):
        """仅第一次 READY 写入失败，其余写入仍使用真实 SQLite 任务库。"""
        nonlocal failed
        if task.status == "READY" and not failed:
            failed = True
            raise OSError("ready write interrupted")
        return original_save(task)
    monkeypatch.setattr(ingestion.store, "save", save)
    record = await ingestion.ingest("a.txt", b"zero")
    await ingestion.process_pending_once()
    assert (await ingestion.get(record.document_id)).status == "UPLOADED"
    version = registry["adaptive"].status()["snapshot_version"]
    assert (registry["adaptive"].root / record.source).exists()
    await ingestion.process_pending_once()
    assert (await ingestion.get(record.document_id)).status == "READY"
    assert parser.calls == 1 and registry["adaptive"].status()["snapshot_version"] == version


def test_exception_after_manifest_commit_does_not_rollback_markdown(tmp_path, monkeypatch):
    """模拟提交函数在原子替换后抛异常，manifest 已可见时保留新版本与正文。"""
    service = make_service(tmp_path)
    publish = service.store.registry.publish
    def commit_then_raise(*args, **kwargs):
        """提交真实 JSON 后模拟额外故障。"""
        publish(*args, **kwargs)
        raise OSError("after commit")
    monkeypatch.setattr(service.store.registry, "publish", commit_then_raise)
    result = service.publish_markdown("a.md", "zero")
    assert result["ready"] and (service.root / "a.md").exists()
    assert len(service.store.client.list_collections()) == 1


def test_read_only_migration_preserves_history_ids_sources_and_is_idempotent(tmp_path):
    """迁移保持旧库字节、版本号和引用身份；再次运行不重复建 collection。"""
    source_service = make_service(tmp_path / "source")
    source_service.publish_markdown("a.md", "zero")
    old = source_service._search("denominator", None, 1)[0]
    chunk = next(source_service.store.documents(source_service.store.metadata()))
    changed = KnowledgeChunk("changed-id", "New", "a.md", "general", "general", "", "null", ())
    path = tmp_path / "legacy.sqlite3"
    legacy_database(path, [("old-version", [(chunk, [1, 0, 0])]), ("current-version", [(changed, [0, 1, 0])])], "current-version")
    digest = sha256(path.read_bytes()).hexdigest()
    target = make_service(tmp_path / "target")
    report = migrate_database(target, path)
    assert report["imported_versions"] == 2 and target.status()["snapshot_version"] == "current-version"
    pinned = target._search("denominator", None, 1, "old-version")[0]
    assert pinned.chunk_id == old.chunk_id and pinned.document_id == old.document_id and pinned.excerpt == old.excerpt
    assert target.validate_source(pinned)
    assert sha256(path.read_bytes()).hexdigest() == digest
    assert migrate_database(target, path)["imported_versions"] == 0
    assert len(target.store.client.list_collections()) == 2


def test_migration_rejects_incompatible_model_without_publishing(tmp_path):
    """不会给旧模型向量贴上新模型 signature，也不会静默回退旧库。"""
    path = tmp_path / "legacy.sqlite3"
    chunk = KnowledgeChunk("id", "Title", "a.md", "java", "general", "", "zero", ())
    legacy_database(path, [("old", [(chunk, [1, 0, 0])])], "old")
    service = make_service(tmp_path / "new", model_id="different")
    with pytest.raises(ValueError, match="signature"):
        migrate_database(service, path)
    assert not service.status()["ready"]


def test_optional_reranker_retains_scores_and_original_excerpt(tmp_path):
    """重排只改变融合候选次序，来源及原始正文仍指向同一快照。"""
    for name in ("a", "b"):
        write_document(tmp_path / "docs", name + ".md", "zero " + name)
    service = make_service(tmp_path)
    class Reranker:
        """可控重排模型替身，组件边界不依赖下载。"""
        model_name = "test-reranker"
        def rerank(self, query, texts):
            """按 b 的正文给出更高分。"""
            return [10.0 if "zero b" in text else 1.0 for text in texts]
    service.reranker = Reranker()
    service.reload()
    items = service._search("denominator", "java", 2)
    assert items[0].source == "b.md" and items[0].rerank_score == 10.0
    assert all(service.validate_source(item) for item in items)


@pytest.mark.asyncio
async def test_missing_chroma_collection_is_unavailable_without_legacy_fallback(tmp_path):
    """manifest 对应 collection 丢失时明确不可用，不能偷偷查询旧 SQLite。"""
    service = make_service(tmp_path)
    service.publish_markdown("a.md", "zero")
    version = service.status()["snapshot_version"]
    service.bm25 = BM25Cache()
    service.store.client.delete_collection(service.store.metadata()["collection"])
    assert not service.status()["ready"]
    with pytest.raises(KnowledgeNotReady):
        await service.search("denominator", snapshot_version=version)


def test_concurrent_reload_and_pinned_search_stay_on_one_snapshot(tmp_path):
    """更新时读者仍固定旧 collection，向量/BM25/引用始终来自同一版本。"""
    service = make_service(tmp_path)
    service.publish_markdown("a.md", "zero")
    old = service._search("denominator", None, 1)[0]
    with ThreadPoolExecutor(max_workers=4) as pool:
        pending = pool.submit(service.publish_markdown, "a.md", "null")
        reads = list(pool.map(lambda _: service._search("denominator", None, 1, old.snapshot_version), range(12)))
        pending.result()
    assert all(items[0].snapshot_version == old.snapshot_version and items[0].excerpt == old.excerpt for items in reads)
    assert service.validate_source(old)


def test_explicit_rollback_activates_immutable_history(tmp_path):
    """历史回退先验证，再切换指针；不覆盖新 Markdown 或删除新历史 collection。"""
    service = make_service(tmp_path)
    first = service.publish_markdown("a.md", "zero")
    second = service.publish_markdown("a.md", "null")
    assert first["snapshot_version"] != second["snapshot_version"]
    activate_previous_snapshot(service, first["snapshot_version"])
    assert service.status()["snapshot_version"] == first["snapshot_version"]
    assert "zero" in service._search("denominator", None, 1)[0].excerpt
    assert (service.root / "a.md").read_text() == "null"
    assert len(service.store.registry.read(service.knowledge_base)["versions"]) == 2
