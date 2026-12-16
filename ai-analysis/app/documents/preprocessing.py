"""统一文档入口：校验 → 计算身份 → 工厂路由 → 策略解析 → 标准响应。"""

from hashlib import sha256
from pathlib import Path

from app.documents.common import SUPPORTED_EXTENSIONS, _media_type_for, _safe_filename, normalize_media_type
from app.documents.contracts import (
    DocumentElement, DocumentParseFailed, DocumentParserUnavailable,
    DocumentPreprocessError, DocumentPreprocessResponse, DocumentTooLarge,
    ParsedResult, ParserChoice, ParserName, UnsupportedDocumentType,
)
from app.documents.detection import detect_document_type
from app.documents.factory import DocumentParserFactory
from app.settings import Settings


# 保留原模块的公共导入位置，routes.py 与 main.py 无需修改。
__all__ = [
    "DocumentPreprocessor", "DocumentElement", "DocumentPreprocessResponse",
    "ParsedResult", "ParserChoice", "ParserName", "DocumentPreprocessError",
    "DocumentParseFailed", "DocumentParserUnavailable", "DocumentTooLarge",
    "UnsupportedDocumentType",
]


class DocumentPreprocessor:
    """外部适配器：负责通用边界，不包含具体格式的解析代码。"""

    def __init__(self, settings: Settings, factory: DocumentParserFactory | None = None) -> None:
        self.settings = settings
        # 可注入工厂，替换策略或测试时不必修改 HTTP 路由。
        self.factory = factory or DocumentParserFactory(settings)

    async def preprocess(
        self, filename: str, content: bytes, media_type: str | None = None,
        parser: ParserChoice = "auto", language: str = "auto",
        complex_layout: bool = False,
    ) -> DocumentPreprocessResponse:
        """入参顺序、名称与默认值保持兼容，返回统一响应模型。"""
        safe_name = _safe_filename(filename)
        if not content:
            raise DocumentParseFailed("uploaded document is empty")
        if len(content) > self.settings.document_max_bytes:
            raise DocumentTooLarge("document exceeds the configured upload limit")

        # 先查看文件头和容器结构，再按识别到的类型校验白名单；客户端 MIME 不能放行未知格式。
        original_suffix = Path(safe_name).suffix.lower()
        detected = detect_document_type(content)
        detection_warnings: list[str] = []
        if detected is not None:
            # 同一格式的常见别名不需要改名，例如 .jpeg/.jpg、.htm/.html。
            equivalent_extensions = {
                ".jpg": {".jpg", ".jpeg"},
                ".tif": {".tif", ".tiff"},
                ".html": {".html", ".htm"},
            }
            if original_suffix not in equivalent_extensions.get(detected.extension, {detected.extension}):
                stem = Path(safe_name).stem if original_suffix else safe_name
                safe_name = stem[:255 - len(detected.extension)] + detected.extension
                detection_warnings.append(
                    f"文件名后缀 {original_suffix or '(无)'} 与内容不一致；"
                    f"已识别为 {detected.extension} 并按 {safe_name} 解析。"
                )
        suffix = Path(safe_name).suffix.lower()
        if suffix not in SUPPORTED_EXTENSIONS:
            raise UnsupportedDocumentType(f"unsupported document extension: {suffix or '(none)'}")

        # 一次计算原文件哈希；主策略和降级策略沿用同一文件身份。
        content_hash = sha256(content).hexdigest()
        # 已识别内容和已知后缀优先于用户可随意填写的 MIME。
        detected_media_type = detected.media_type if detected else _media_type_for(suffix)
        if detected_media_type == "application/octet-stream":
            detected_media_type = normalize_media_type(media_type)
        handler = self.factory.get_parser(safe_name, detected_media_type, parser, complex_layout)
        result = await handler.parse(
            safe_name, content, detected_media_type, language=language,
            complex_layout=complex_layout, sha256=content_hash,
        )
        # 防止注入第三方策略后返回不合法契约或空白正文。
        result = ParsedResult.model_validate(result)
        if not result.markdown.strip():
            raise DocumentParseFailed("parser returned no text content")
        return result.model_copy(update={
            "filename": safe_name, "media_type": detected_media_type, "sha256": content_hash,
            "warnings": [*detection_warnings, *result.warnings],
        })
