"""文件类型与名称处理：入口和策略工厂共用，不依赖具体解析器。"""
from pathlib import Path

SUPPORTED_EXTENSIONS = {
    ".pdf", ".ofd", ".epub", ".html", ".htm", ".mhtml", ".mht",
    ".png", ".jpg", ".jpeg", ".jp2", ".webp", ".gif", ".bmp", ".tif", ".tiff",
    ".csv", ".tsv", ".rtf", ".doc", ".docx", ".ppt", ".pptx",
    ".xls", ".xlsx", ".odt", ".ods", ".odp", ".txt", ".md",
}

LAYOUT_HEAVY_EXTENSIONS = {
    ".pdf", ".ofd", ".png", ".jpg", ".jpeg", ".jp2", ".webp", ".gif", ".bmp", ".tif", ".tiff",
}

# 去除上传文件名中的路径成分，限制长度；此名称仅作为解析元数据。
def _safe_filename(filename: str) -> str:
    name = filename.replace("\\", "/").split("/")[-1].strip()
    return name[:255] or "upload.bin"

# 使用扩展名补齐上传方未提供的 MIME，未知类型保持二进制默认值。
def _media_type_for(suffix: str) -> str:
    return {
        ".png": "image/png", ".jpg": "image/jpeg", ".jpeg": "image/jpeg",
        ".jp2": "image/jp2", ".webp": "image/webp", ".gif": "image/gif",
        ".bmp": "image/bmp", ".tif": "image/tiff", ".tiff": "image/tiff",
        ".pdf": "application/pdf",
        ".doc": "application/msword",
        ".docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        ".ppt": "application/vnd.ms-powerpoint",
        ".pptx": "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        ".xls": "application/vnd.ms-excel",
        ".xlsx": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ".html": "text/html", ".htm": "text/html", ".md": "text/markdown",
        ".txt": "text/plain", ".csv": "text/csv", ".tsv": "text/tab-separated-values",
        ".rtf": "application/rtf", ".epub": "application/epub+zip", ".ofd": "application/ofd",
        ".odt": "application/vnd.oasis.opendocument.text",
        ".ods": "application/vnd.oasis.opendocument.spreadsheet",
        ".odp": "application/vnd.oasis.opendocument.presentation",
        ".mhtml": "multipart/related", ".mht": "multipart/related",
    }.get(suffix, "application/octet-stream")

def normalize_media_type(media_type: str | None) -> str:
    """去除 MIME 参数并归一化大小写，便于工厂可靠比较。"""
    return (media_type or "application/octet-stream").split(";", 1)[0].strip().lower()
