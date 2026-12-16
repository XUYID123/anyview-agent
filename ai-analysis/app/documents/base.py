"""解析策略抽象接口及结果归一化方法。"""

from abc import ABC, abstractmethod
from hashlib import sha256
from typing import Any

from app.documents.contracts import (
    DocumentElement, DocumentParseFailed, ParsedResult, ParserName,
)


class BaseDocumentParser(ABC):
    """工厂返回的统一 Handler；每个策略只负责其格式的解析。"""

    name: ParserName

    @abstractmethod
    async def parse(
        self, filename: str, content: bytes, media_type: str, **kwargs: Any,
    ) -> ParsedResult:
        """异步解析；kwargs 承载 language、预计算 sha256 等通用控制信息。"""
        raise NotImplementedError

    def build_result(
        self, filename: str, content: bytes, media_type: str, markdown: str,
        elements: list[DocumentElement] | None = None,
        warnings: list[str] | None = None, **kwargs: Any,
    ) -> ParsedResult:
        """所有策略通过此方法返回同一契约；直接调用策略时也能计算哈希。"""
        if not markdown.strip():
            raise DocumentParseFailed("parser returned no text content")
        return ParsedResult(
            filename=filename, media_type=media_type, parser=self.name,
            sha256=kwargs.get("sha256") or sha256(content).hexdigest(),
            markdown=markdown, elements=elements or [], warnings=warnings or [],
        )
