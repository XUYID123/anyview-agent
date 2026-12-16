"""根据文件内容识别可信格式；不依赖上传方提供的文件名或 MIME。"""

from dataclasses import dataclass
from io import BytesIO
from zipfile import BadZipFile, ZipFile

from app.documents.common import _media_type_for


@dataclass(frozen=True)
class DetectedDocumentType:
    """识别结果只包含供入口规范化文件名和 MIME 所需的信息。"""

    extension: str
    media_type: str


def _detected(extension: str) -> DetectedDocumentType:
    """统一从扩展名映射标准 MIME，避免同一种格式出现多套标签。"""
    return DetectedDocumentType(extension, _media_type_for(extension))


def _detect_zip(content: bytes) -> DetectedDocumentType | None:
    """只读取 ZIP 目录和很短的 mimetype 条目，不解压整个上传文件。"""
    try:
        with ZipFile(BytesIO(content)) as archive:
            # 限制条目数，防止恶意 ZIP 让预识别阶段消耗过多时间或内存。
            if len(archive.infolist()) > 10_000:
                return None
            names = set(archive.namelist())
            if "OFD.xml" in names:
                return _detected(".ofd")
            if "mimetype" in names:
                info = archive.getinfo("mimetype")
                if info.file_size <= 128:
                    mime = archive.read(info).decode("ascii", errors="ignore").strip()
                    mime_extensions = {
                        "application/epub+zip": ".epub",
                        "application/vnd.oasis.opendocument.text": ".odt",
                        "application/vnd.oasis.opendocument.spreadsheet": ".ods",
                        "application/vnd.oasis.opendocument.presentation": ".odp",
                    }
                    if mime in mime_extensions:
                        return _detected(mime_extensions[mime])
            # OOXML 格式必须同时包含内容类型声明和对应的主文档。
            if "[Content_Types].xml" in names:
                for root, main, extension in (
                    ("word/", "word/document.xml", ".docx"),
                    ("ppt/", "ppt/presentation.xml", ".pptx"),
                    ("xl/", "xl/workbook.xml", ".xlsx"),
                ):
                    if main in names and any(name.startswith(root) for name in names):
                        return _detected(extension)
    except (BadZipFile, KeyError, OSError, RuntimeError, ValueError):
        # 不是有效 ZIP 时交由原有后缀校验或具体解析器处理。
        return None
    return None


def detect_document_type(content: bytes) -> DetectedDocumentType | None:
    """识别具有可靠文件头的格式；不猜测相似的 TXT/MD/CSV/TSV。"""
    if content.startswith(b"%PDF-"):
        return _detected(".pdf")
    if content.startswith(b"\x89PNG\r\n\x1a\n"):
        return _detected(".png")
    if content.startswith(b"\xff\xd8\xff"):
        return _detected(".jpg")
    if content.startswith((b"GIF87a", b"GIF89a")):
        return _detected(".gif")
    if content.startswith(b"RIFF") and content[8:12] == b"WEBP":
        return _detected(".webp")
    if content.startswith(b"BM"):
        return _detected(".bmp")
    if content.startswith((b"II*\x00", b"MM\x00*")):
        return _detected(".tif")
    if content.startswith(b"\x00\x00\x00\x0cjP  \r\n\x87\n"):
        return _detected(".jp2")
    if content.startswith(b"PK\x03\x04"):
        return _detect_zip(content)
    if content.lstrip(b"\xef\xbb\xbf \t\r\n").lower().startswith(b"{\\rtf"):
        return _detected(".rtf")
    prefix = content[:4096].lstrip(b"\xef\xbb\xbf \t\r\n").lower()
    if prefix.startswith((b"<!doctype html", b"<html", b"<head", b"<body")):
        return _detected(".html")
    return None
