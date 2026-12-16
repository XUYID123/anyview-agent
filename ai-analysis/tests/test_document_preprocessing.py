"""解析策略重构回归：本地真实文本/表格，远端协议使用假 HTTP，不调用生产服务。"""

import asyncio
from hashlib import sha256
from io import BytesIO
from types import SimpleNamespace
from zipfile import ZipFile

from fastapi import FastAPI
from fastapi.testclient import TestClient
import httpx
from openpyxl import Workbook
import pytest

from app.documents.base import BaseDocumentParser
from app.documents.contracts import DocumentElement, ParsedResult
from app.documents.detection import detect_document_type
from app.documents.factory import DocumentParserFactory
from app.documents.fallback import FallbackDocumentParser
import app.documents.mineru as mineru_module
from app.documents.mineru import PDFAndImageParser, _request_with_retry
from app.documents.preprocessing import (
    DocumentPreprocessor, DocumentParseFailed, DocumentParserUnavailable,
    DocumentTooLarge, UnsupportedDocumentType,
)
from app.documents.spreadsheet import SpreadsheetParser
from app.documents.unstructured import UnstructuredParser
from app.interfaces.routes import router
from app.settings import Settings


def settings(**kwargs):
    """屏蔽外部 .env，确保测试不会携带真实密钥或远端地址。"""
    return Settings(_env_file=None, **kwargs)


def run(coroutine):
    """同步测试驱动异步入口；退出时等待工作线程结束。"""
    return asyncio.run(coroutine)


@pytest.mark.parametrize("filename, expected", [
    ("a.pdf", "mineru"), ("a.OFD", "mineru"), ("a.png", "mineru"),
    ("a.docx", "unstructured"), ("a.pptx", "unstructured"), ("a.html", "unstructured"),
    ("a.rtf", "unstructured"), ("a.xls", "unstructured"), ("a.ods", "unstructured"),
    ("a.csv", "spreadsheet"), ("a.tsv", "spreadsheet"), ("a.xlsx", "spreadsheet"),
    ("a.txt", "plain_text"), ("a.md", "plain_text"),
])
def test_factory_routes_formats(filename, expected):
    assert DocumentParserFactory(settings()).get_parser(filename).name == expected


def test_factory_priorities_and_mime():
    factory = DocumentParserFactory(settings())
    assert factory.get_parser("a.pdf", parser="unstructured", complex_layout=True).name == "unstructured"
    assert factory.get_parser("a.txt", complex_layout=True).name == "mineru"
    assert factory.get_parser("a.bin", "APPLICATION/PDF; charset=utf-8").name == "mineru"
    assert factory.get_parser("a.bin", "image/jpeg").name == "mineru"
    assert factory.get_parser("a.docx", "text/plain").name == "unstructured"
    with pytest.raises(UnsupportedDocumentType):
        factory.get_parser("a.pdf", parser="spreadsheet")
    with pytest.raises(UnsupportedDocumentType):
        factory.get_parser("a.docx", parser="plain_text")
    with pytest.raises(UnsupportedDocumentType):
        factory.get_parser("a.md", parser="unknown")


@pytest.mark.parametrize("encoding", ["utf-8-sig", "utf-16", "utf-32", "gb18030"])
def test_plain_text_encoding_and_contract(encoding):
    text = "# 标题\n\n```python\nprint('你好')\n```\n"
    content = text.encode(encoding)
    result = run(DocumentPreprocessor(settings()).preprocess("../../笔记.md", content))
    assert result.filename == "笔记.md"
    assert result.markdown == text
    assert result.parser == result.parser_name == "plain_text"
    assert result.sha256 == sha256(content).hexdigest()
    assert result.elements[0].text == text
    assert set(result.model_dump()) == {"filename", "media_type", "parser", "parser_name", "sha256", "markdown", "elements", "warnings"}


def test_preprocessor_validation():
    preprocessor = DocumentPreprocessor(settings(document_max_bytes=1000))
    for filename, content, error in [
        ("a.exe", b"x", UnsupportedDocumentType), ("a.txt", b"", DocumentParseFailed),
        ("a.txt", b"x" * 1001, DocumentTooLarge), ("a.txt", b"  \n", DocumentParseFailed),
        ("a.txt", b"a\x00b", DocumentParseFailed),
    ]:
        with pytest.raises(error):
            run(preprocessor.preprocess(filename, content))


def test_csv_tsv_quoting_ragged_rows_and_escaping():
    csv_content = 'name,value\n"a|b","<tag>\nline"\nonly\n'.encode()
    result = run(DocumentPreprocessor(settings()).preprocess("a.csv", csv_content))
    assert result.parser == "spreadsheet"
    assert "| name | value |" in result.markdown
    assert "a\\|b" in result.markdown
    assert "&lt;tag&gt;<br>line" in result.markdown
    assert "| only |  |" in result.markdown
    tsv = run(DocumentPreprocessor(settings()).preprocess("a.tsv", b"a\tb\n1\t2\n"))
    assert "| 1 | 2 |" in tsv.markdown
    with pytest.raises(DocumentParseFailed):
        run(DocumentPreprocessor(settings()).preprocess("a.csv", b'a,b\n"unterminated'))


def workbook_bytes():
    workbook = Workbook()
    workbook.active.title = "第一页"
    workbook.active.append(["姓名", "结果"])
    workbook.active.append(["张三", "=1+1"])
    second = workbook.create_sheet("第二页")
    second.append(["值"])
    second.append([42])
    workbook.create_sheet("空表")
    output = BytesIO()
    workbook.save(output)
    workbook.close()
    return output.getvalue()


def test_xlsx_multiple_sheets_formulas_and_limits():
    content = workbook_bytes()
    result = run(DocumentPreprocessor(settings()).preprocess("a.xlsx", content))
    assert "## 第一页" in result.markdown and "## 第二页" in result.markdown
    assert "=1+1" in result.markdown and "42" in result.markdown
    assert any("未执行" in warning for warning in result.warnings)
    assert any("空表" in warning for warning in result.warnings)
    assert len([element for element in result.elements if element.type == "Table"]) == 2
    for parser in [SpreadsheetParser(max_cells=1), SpreadsheetParser(max_expanded_bytes=1)]:
        with pytest.raises(DocumentTooLarge):
            run(parser.parse("a.xlsx", content, "application/octet-stream"))
    with pytest.raises(DocumentParseFailed):
        run(SpreadsheetParser().parse("a.xlsx", b"not-a-workbook", "application/octet-stream"))


def test_content_detection_routes_unknown_and_mismatched_filenames():
    """可靠文件头覆盖错误后缀和客户端 MIME，同时保留原始文件哈希。"""
    pdf = b"%PDF-1.7\nexample"
    mineru, backup = StubParser("mineru"), StubParser("unstructured")
    factory = DocumentParserFactory(settings(), {"mineru": mineru, "unstructured": backup})
    preprocessor = DocumentPreprocessor(settings(), factory)
    for filename in ("资料.xyz", "资料.docx", "无后缀"):
        result = run(preprocessor.preprocess(filename, pdf, media_type="text/plain"))
        assert result.filename.endswith(".pdf")
        assert result.media_type == "application/pdf"
        assert result.parser == "mineru"
        assert result.sha256 == sha256(pdf).hexdigest()
        assert "已识别为 .pdf" in result.warnings[0]
    assert mineru.calls == 3 and backup.calls == 0


def test_content_detection_preserves_explicit_parser_priority():
    """内容负责确认格式；用户显式选择的解析器仍优先。"""
    pdf = b"%PDF-1.7\nexample"
    mineru, unstructured = StubParser("mineru"), StubParser("unstructured")
    factory = DocumentParserFactory(settings(), {"mineru": mineru, "unstructured": unstructured})
    result = run(DocumentPreprocessor(settings(), factory).preprocess("a.xyz", pdf, parser="unstructured"))
    assert result.parser == "unstructured" and unstructured.calls == 1 and mineru.calls == 0
    with pytest.raises(UnsupportedDocumentType):
        run(DocumentPreprocessor(settings(), factory).preprocess("a.xyz", pdf, parser="spreadsheet"))


def test_content_detection_xlsx_and_unknown_text_policy():
    """OOXML 可以靠容器结构识别；普通文本不能仅凭猜测放行未知后缀。"""
    content = workbook_bytes()
    result = run(DocumentPreprocessor(settings()).preprocess("成绩.xyz", content, "text/plain"))
    assert result.filename == "成绩.xlsx"
    assert result.media_type == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    assert result.parser == "spreadsheet"
    with pytest.raises(UnsupportedDocumentType):
        run(DocumentPreprocessor(settings()).preprocess("笔记.xyz", b"hello", "text/plain"))


def test_content_detection_uses_structure_in_zip_and_rejects_generic_zip():
    """只接受有格式标识的容器，不把任意 ZIP 猜成办公文档。"""
    output = BytesIO()
    with ZipFile(output, "w") as archive:
        archive.writestr("[Content_Types].xml", "<Types/>")
        archive.writestr("word/document.xml", "<document/>")
    assert detect_document_type(output.getvalue()).extension == ".docx"
    output = BytesIO()
    with ZipFile(output, "w") as archive:
        archive.writestr("other.txt", "hello")
    assert detect_document_type(output.getvalue()) is None


class StubParser(BaseDocumentParser):
    """仅控制服务成功/失败，不涉及实际 OCR 或网络。"""

    def __init__(self, name, error=None):
        self.name, self.error, self.calls = name, error, 0

    async def parse(self, filename, content, media_type, **kwargs):
        self.calls += 1
        if self.error:
            raise self.error
        return self.build_result(filename, content, media_type, "备用正文", warnings=["原有警告"], **kwargs)


@pytest.mark.parametrize("error", [DocumentParserUnavailable("offline"), TimeoutError("timeout")])
def test_fallback_records_actual_parser_and_warning(error):
    primary, backup = StubParser("mineru", error), StubParser("unstructured")
    factory = DocumentParserFactory(settings(), {"mineru": primary, "unstructured": backup})
    result = run(DocumentPreprocessor(settings(), factory).preprocess("a.pdf", b"pdf", parser="mineru"))
    assert primary.calls == backup.calls == 1
    assert result.parser == result.parser_name == "unstructured"
    assert "已降级" in result.warnings[0] and result.warnings[1] == "原有警告"
    assert result.sha256 == sha256(b"pdf").hexdigest()


def test_fallback_does_not_mask_document_failure():
    primary = StubParser("mineru", DocumentParseFailed("bad file"))
    backup = StubParser("unstructured")
    with pytest.raises(DocumentParseFailed):
        run(FallbackDocumentParser(primary, backup).parse("a.pdf", b"x", "application/pdf"))
    assert backup.calls == 0
    primary.error = DocumentParserUnavailable("offline")
    backup.error = DocumentParserUnavailable("missing dependency")
    with pytest.raises(DocumentParserUnavailable) as caught:
        run(FallbackDocumentParser(primary, backup).parse("a.pdf", b"x", "application/pdf"))
    assert caught.value.__cause__ is primary.error


def test_unstructured_elements_are_normalized(monkeypatch):
    import unstructured.partition.auto as local_module
    elements = [SimpleNamespace(category=kind, text=text, metadata=SimpleNamespace(page_number=2, text_as_html=None))
                for kind, text in [("Title", "标题"), ("ListItem", "条目"), ("NarrativeText", "正文")]]
    monkeypatch.setattr(local_module, "partition", lambda **kwargs: elements)
    result = run(UnstructuredParser().parse("a.docx", b"doc", "application/msword", language="zh"))
    assert result.markdown == "# 标题\n\n- 条目\n\n正文"
    assert result.elements[0].page_number == 2


def test_mineru_upload_poll_retry_and_download(monkeypatch):
    calls, get_attempts = [], [0]
    original_client = httpx.AsyncClient
    def respond(request):
        calls.append((request.method, request.url.path))
        path = request.url.path
        if path == "/v1/uploads":
            return httpx.Response(200, json={"status": "pending", "id": "upload", "upload_url": "/upload"})
        if path == "/upload":
            return httpx.Response(200)
        if path.endswith("/complete"):
            return httpx.Response(200, json={"status": "completed", "file": {"id": "source"}})
        if request.method == "POST":
            return httpx.Response(200, json={"job_id": "job", "status": "running"})
        if path.endswith("/jobs/job"):
            get_attempts[0] += 1
            if get_attempts[0] == 1:
                return httpx.Response(503)
            return httpx.Response(200, json={"status": "partial", "files": [{"status": "completed", "output_files": {"markdown": {"file_id": "output"}}}]})
        return httpx.Response(200, text="# 解析正文")
    monkeypatch.setattr(mineru_module.httpx, "AsyncClient", lambda **kwargs: original_client(transport=httpx.MockTransport(respond), **kwargs))
    parser = PDFAndImageParser(settings(mineru_api_url="http://mineru.test", mineru_poll_interval_seconds=0))
    result = run(parser.parse("a.pdf", b"pdf", "application/pdf"))
    assert result.parser == "mineru" and result.markdown == "# 解析正文"
    assert result.warnings and get_attempts[0] == 2
    assert calls.count(("POST", "/v1/parse/jobs")) == 1
    assert ("PUT", "/upload") in calls


def test_mineru_post_not_retried_and_redirect_auth(monkeypatch):
    async def check():
        requests = []
        def respond(request):
            requests.append(request)
            if request.method == "POST":
                return httpx.Response(503)
            if request.url.host == "mineru.test":
                return httpx.Response(302, headers={"location": "https://assets.test/result"})
            return httpx.Response(200, content=b"body")
        async with httpx.AsyncClient(transport=httpx.MockTransport(respond), follow_redirects=False) as client:
            with pytest.raises(httpx.HTTPStatusError):
                await _request_with_retry(client, "POST", "https://mineru.test/job", {})
            assert len(requests) == 1
            body = await mineru_module._download_mineru_file(client, "https://mineru.test", "output", {"Authorization": "Bearer test"})
            assert body == b"body"
            assert "authorization" in requests[1].headers
            assert "authorization" not in requests[2].headers
    run(check())


@pytest.mark.parametrize("status", [400, 422])
def test_mineru_input_rejection_does_not_fallback(monkeypatch, status):
    """远端拒绝文档内容时保留解析失败，不把它误认为服务中断。"""
    original_client = httpx.AsyncClient
    transport = httpx.MockTransport(lambda request: httpx.Response(status))
    monkeypatch.setattr(mineru_module.httpx, "AsyncClient", lambda **kwargs: original_client(transport=transport, **kwargs))
    backup = StubParser("unstructured")
    primary = PDFAndImageParser(settings(mineru_api_url="https://mineru.test"))
    with pytest.raises(DocumentParseFailed):
        run(FallbackDocumentParser(primary, backup).parse("a.pdf", b"pdf", "application/pdf"))
    assert backup.calls == 0


def test_http_route_compatibility_and_status_codes():
    # 只挂载路由，避免加载真实知识库和 Checkpointer；验证 multipart 和旧 parser 字段。
    app = FastAPI()
    app.include_router(router)
    app.state.settings = settings(internal_token="test-token", document_max_bytes=1000)
    app.state.document_preprocessor = DocumentPreprocessor(app.state.settings)
    with TestClient(app) as client:
        headers = {"X-Internal-Token": "test-token"}
        response = client.post("/api/v1/documents/preprocess", headers=headers, files={"file": ("a.txt", b"hello", "text/plain")})
        assert response.status_code == 200
        assert response.json()["parser"] == response.json()["parser_name"] == "plain_text"
        assert client.post("/api/v1/documents/preprocess", files={"file": ("a.txt", b"x")}).status_code == 401
        for filename, content, status in [("a.exe", b"x", 415), ("a.txt", b"x" * 1001, 413), ("a.txt", b"", 422)]:
            assert client.post("/api/v1/documents/preprocess", headers=headers, files={"file": (filename, content)}).status_code == status


def test_http_route_recognizes_pdf_content_before_extension_check(tmp_path):
    """HTTP 入口与直接调用保持一致，错误 MIME 和未知后缀不阻止真实 PDF。"""
    app = FastAPI()
    app.include_router(router)
    app.state.settings = settings(internal_token="test-token")
    mineru, backup = StubParser("mineru"), StubParser("unstructured")
    factory = DocumentParserFactory(app.state.settings, {"mineru": mineru, "unstructured": backup})
    app.state.document_preprocessor = DocumentPreprocessor(app.state.settings, factory)
    # 简历路由所需的存储与索引替身，用来验证识别后可以完成整条 HTTP 流程。
    app.state.image_assets = SimpleNamespace(extract_and_store=lambda markdown, digest: (markdown, []))
    app.state.knowledge_registry = {"resume": SimpleNamespace(root=tmp_path, publish_markdown=lambda source, text: {"count": 1})}
    app.state.resume_upload_lock = asyncio.Lock()
    with TestClient(app) as client:
        response = client.post(
            "/api/v1/documents/preprocess", headers={"X-Internal-Token": "test-token"},
            files={"file": ("资料.xyz", b"%PDF-1.7\nexample", "text/plain")},
        )
        assert response.status_code == 200
        assert response.json()["filename"] == "资料.pdf"
        assert response.json()["parser"] == "mineru"
        resume = client.post(
            "/api/v1/knowledge/resume/upload", headers={"X-Internal-Token": "test-token"},
            files={"file": ("简历.xyz", b"%PDF-1.7\nexample", "application/octet-stream")},
        )
        assert resume.status_code == 200
        assert resume.json()["filename"] == "简历.pdf"
        rejected = client.post(
            "/api/v1/knowledge/resume/upload", headers={"X-Internal-Token": "test-token"},
            files={"file": ("a.pdf", workbook_bytes(), "application/pdf")},
        )
        assert rejected.status_code == 415
