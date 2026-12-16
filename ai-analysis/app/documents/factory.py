"""策略工厂：集中路由和可替换实例，入口不依赖具体解析实现。"""

from pathlib import Path

from app.documents.base import BaseDocumentParser
from app.documents.common import LAYOUT_HEAVY_EXTENSIONS, SUPPORTED_EXTENSIONS, normalize_media_type
from app.documents.contracts import ParserChoice, UnsupportedDocumentType
from app.documents.fallback import FallbackDocumentParser
from app.documents.mineru import PDFAndImageParser
from app.documents.plain_text import PlainTextParser
from app.documents.spreadsheet import SpreadsheetParser
from app.documents.unstructured import UnstructuredParser
from app.settings import Settings


class DocumentParserFactory:
    """复用无请求状态的策略；支持注入替代策略，便于测试或添加新后端。"""

    def __init__(self, settings: Settings, parsers: dict[str, BaseDocumentParser] | None = None):
        self.parsers = dict(parsers) if parsers is not None else {
            "mineru": PDFAndImageParser(settings),
            "unstructured": UnstructuredParser(),
            "spreadsheet": SpreadsheetParser(),
            "plain_text": PlainTextParser(),
        }

    def get_parser(
        self, filename: str, media_type: str = "application/octet-stream",
        parser: ParserChoice = "auto", complex_layout: bool = False,
    ) -> BaseDocumentParser:
        """显式策略 > complex_layout > 文件扩展名 > MIME > 通用文档策略。"""
        suffix = Path(filename).suffix.lower()
        mime = normalize_media_type(media_type)
        if parser != "auto":
            selected = parser
        elif complex_layout or suffix in LAYOUT_HEAVY_EXTENSIONS:
            selected = "mineru"
        elif suffix in {".csv", ".tsv", ".xlsx"}:
            selected = "spreadsheet"
        elif suffix in {".txt", ".md"}:
            selected = "plain_text"
        elif suffix in SUPPORTED_EXTENSIONS:
            # 已知扩展名优先于可能错误的客户端 MIME；旧 .xls/.ods 保持通用解析路径。
            selected = "unstructured"
        elif mime in {"application/pdf", "application/ofd"} or mime.startswith("image/"):
            selected = "mineru"
        elif mime in {"text/csv", "text/tab-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"}:
            selected = "spreadsheet"
        elif mime in {"text/plain", "text/markdown"}:
            selected = "plain_text"
        else:
            selected = "unstructured"
        if selected == "spreadsheet" and suffix not in {".csv", ".tsv", ".xlsx"}:
            raise UnsupportedDocumentType("spreadsheet strategy requires .csv, .tsv or .xlsx")
        if selected == "plain_text" and suffix not in {".txt", ".md"}:
            raise UnsupportedDocumentType("plain_text strategy requires .txt or .md")
        try:
            handler = self.parsers[selected]
            if selected == "mineru":
                return FallbackDocumentParser(handler, self.parsers["unstructured"])
            return handler
        except KeyError as exc:
            raise UnsupportedDocumentType(f"unknown parser: {selected}") from exc
