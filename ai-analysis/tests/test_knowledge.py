"""验证持久化、真正的语义召回、增量更新与索引失败时的原子性。"""
# 知识层测试：使用可控假向量验证召回、持久化、增量更新、过滤与切块，不下载模型。

from pathlib import Path

from langchain_core.embeddings import Embeddings
import pytest

from app.knowledge.service import KnowledgeNotReady, KnowledgeService
from app.knowledge.loader import load_markdown_documents
from app.knowledge.splitter import split_documents


# 用固定三维向量模拟语义关系，并通过开关模拟编码失败。
class FakeEmbeddings(Embeddings):
    """使用可控语义向量，测试不下载模型也不访问外部 API。"""
    # 初始化假向量调用计数和故障开关，以便测试向量复用与失败发布。
    def __init__(self):
        self.count = 0
        self.fail = False

    # 按输入数量累计编码次数；开启故障时抛异常，正常时逐条返回可控向量。
    def embed_documents(self, texts):
        if self.fail:
            raise RuntimeError("embedding unavailable")
        self.count += len(texts)
        return [self.embed_query(text) for text in texts]

    # 根据 zero/denominator/null 返回三个固定方向，模拟语义相近但关键词不同的文本。
    def embed_query(self, text):
        if any(term in text.lower() for term in ("zero", "denominator")):
            return [1.0, 0.0, 0.0]
        if "null" in text.lower():
            return [0.0, 1.0, 0.0]
        return [0.0, 0.0, 1.0]


# 在临时目录写带元数据的知识文档，返回路径供后续修改或删除。
def write_document(root, name, content, language="java"):
    root.mkdir(exist_ok=True)
    path = root / name
    path.write_text(f"---\ntitle: {name}\nlanguage: {language}\n---\n\n# Guidance\n{content}", encoding="utf-8")
    return path


# 使用假向量和临时 Chroma 创建知识服务；旧参数只定位父目录，不创建 SQLite 知识库。
def make_service(tmp_path, embeddings=None, model_id="test-model"):
    return KnowledgeService(tmp_path / "docs", embeddings or FakeEmbeddings(), tmp_path / "index.sqlite3", model_id)


# 验证索引未就绪错误、BM25 持久化及重启后的语义召回，核对关键词零分仍能被向量召回。
@pytest.mark.asyncio
async def test_vector_recall_without_keyword_overlap_and_persistence(tmp_path):
    write_document(tmp_path / "docs", "division.md", "zero")
    write_document(tmp_path / "docs", "null.md", "null")
    service = make_service(tmp_path)
    with pytest.raises(KnowledgeNotReady):
        await service.search("denominator", "java")
    assert service.reload()["embedded_chunks"] == 2
    version = service.status()["snapshot_version"]
    # 索引落入真实 Chroma，BM25 只驻内存；重启通过正文重建。
    assert service.store.collection(service.store.metadata(version)).count() == 2
    assert not (tmp_path / "index.sqlite3").exists()
    restarted = make_service(tmp_path)
    result = await restarted.search("denominator", "java", 1)
    assert result[0].source == "division.md"
    assert result[0].keyword_score == 0
    assert result[0].vector_score == 1
    assert "zero" in restarted.format_context(result)
    assert result[0].citation_id == "K1"


# 验证不变片段复用、变化片段重编码、编码失败保持旧快照，以及删除资料后移除片段。
def test_incremental_update_removal_and_failed_publish(tmp_path):
    path = write_document(tmp_path / "docs", "division.md", "zero")
    embeddings = FakeEmbeddings()
    service = make_service(tmp_path, embeddings)
    service.reload()
    assert service.reload()["embedded_chunks"] == 0
    assert embeddings.count == 1
    write_document(tmp_path / "docs", "division.md", "zero changed")
    embeddings.fail = True
    with pytest.raises(RuntimeError):
        service.reload()
    assert "changed" not in next(service.store.documents(service.store.metadata())).content
    embeddings.fail = False
    assert service.reload()["embedded_chunks"] == 1
    path.unlink()
    assert service.reload()["chunk_count"] == 0


# 验证语言别名/语言过滤、无相关结果和模型 signature 不匹配时的不可用行为。
@pytest.mark.asyncio
async def test_language_alias_no_match_and_model_version(tmp_path):
    write_document(tmp_path / "docs", "pointer.md", "null", "cpp")
    service = make_service(tmp_path)
    service.reload()
    assert (await service.search("null", "c++"))[0].language == "cpp"
    assert await service.search("null", "java") == []
    assert await service.search("unrelated", "cpp") == []
    other = make_service(tmp_path, model_id="different-model")
    with pytest.raises(KnowledgeNotReady):
        await other.search("null")


# 验证长文被拆成多个片段，且片段长度、章节与来源字段正确。
def test_splitter_preserves_headings_and_bounds(tmp_path):
    write_document(tmp_path, "long.md", "## Details\n" + "需要检查循环变量和终止条件。" * 80)
    chunks = split_documents(load_markdown_documents(tmp_path), 100, 20)
    assert len(chunks) > 2
    assert all(len(c.content) <= 100 for c in chunks)
    assert all("Details" in c.section for c in chunks)
    assert all(c.source == "long.md" for c in chunks)


class FakeReranker:
    """记录重排调用次数，验证按需触发逻辑。"""
    model_name = "fake-reranker"

    def __init__(self):
        self.calls = 0

    def rerank(self, query, texts):
        self.calls += 1
        return [float(len(texts) - i) for i in range(len(texts))]


@pytest.mark.asyncio
async def test_source_diversification_and_backfill(tmp_path):
    """开启 max_chunks_per_source=1 时优先保证不同来源，不足 top_k 时回填。"""
    write_document(tmp_path / "docs", "a.md", "## S1\nzero alpha\n\n## S2\nzero beta", "java")
    write_document(tmp_path / "docs", "b.md", "## S1\nzero gamma", "java")
    service = KnowledgeService(
        tmp_path / "docs", FakeEmbeddings(), tmp_path / "index.sqlite3", "test-model",
        chunk_size=120, overlap=0, max_chunks_per_source=1,
    )
    service.reload()
    results = await service.search("zero", "java", top_k=2)
    assert len(results) == 2
    assert {item.source for item in results} == {"a.md", "b.md"}
    # 来源数少于 top_k 时允许从同文档剩余切片回填到 top_k。
    backfilled = await service.search("zero", "java", top_k=3)
    assert len(backfilled) == 3


@pytest.mark.asyncio
async def test_conditional_rerank_auto_mode(tmp_path):
    """auto 模式下双路 Top-1 一致且 RRF 优势明显时跳过重排，否则按需触发。"""
    write_document(tmp_path / "docs", "exact.md", "null target_keyword", "java")
    write_document(tmp_path / "docs", "other.md", "zero", "java")
    write_document(tmp_path / "docs", "third.md", "zero extra", "java")
    reranker = FakeReranker()
    service = KnowledgeService(
        tmp_path / "docs", FakeEmbeddings(), tmp_path / "index.sqlite3", "test-model",
        reranker=reranker, rerank_mode="auto", rerank_min_margin=0.001,
    )
    service.reload()
    # 双路均指向 exact.md 且分差大于阈值，应跳过重排。
    await service.search("null target_keyword", "java", top_k=2)
    assert reranker.calls == 0
    # 多候选且向量/关键词存在分歧时，应按需触发重排。
    await service.search("zero target_keyword", "java", top_k=2)
    assert reranker.calls == 1
    # 显式传 rerank=False 时应直接跳过重排（供首次快速初检使用）。
    await service.search("zero target_keyword", "java", top_k=2, rerank=False)
    assert reranker.calls == 1
