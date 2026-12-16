"""纯文本策略：严格解码，不调用远端服务或通用版式解析器。"""

import asyncio
from typing import Any

from app.documents.base import BaseDocumentParser
from app.documents.contracts import DocumentElement, DocumentParseFailed, ParsedResult


def decode_text(content: bytes) -> tuple[str, list[str]]:
    """识别 BOM；无 BOM 优先 UTF-8，再尝试中文 GB18030，拒绝静默丢弃字节。"""
    if content.startswith((b"\xff\xfe\x00\x00", b"\x00\x00\xfe\xff")):
        encodings = ["utf-32"]
    elif content.startswith((b"\xff\xfe", b"\xfe\xff")):
        encodings = ["utf-16"]
    else:
        encodings = ["utf-8-sig", "gb18030"]
    for encoding in encodings:
        try:
            text = content.decode(encoding)
        except UnicodeDecodeError:
            continue
        # 无 BOM 的二进制内容可能误解码；至少拒绝明显的 NUL 字节文本。
        if "\x00" in text:
            raise DocumentParseFailed("text contains NUL characters")
        warnings = [] if encoding == "utf-8-sig" else [f"文本使用 {encoding} 编码解码。"]
        return text, warnings
    raise DocumentParseFailed("text is not valid UTF-8, BOM Unicode, or GB18030")


class PlainTextParser(BaseDocumentParser):
    """TXT/Markdown 保留原始正文和换行，避免破坏代码块及标题。"""

    name = "plain_text"

    async def parse(
        self, filename: str, content: bytes, media_type: str, **kwargs: Any,
    ) -> ParsedResult:
        # 大文本解码也放到线程中，保持统一入口的事件循环可响应。
        markdown, warnings = await asyncio.to_thread(decode_text, content)
        return self.build_result(
            filename, content, media_type, markdown,
            elements=[DocumentElement(type="Text", text=markdown)],
            warnings=warnings, **kwargs,
        )
