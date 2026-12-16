"""降级装饰策略：把可用性降级与文件格式解析职责分开。"""

from typing import Any

from app.documents.base import BaseDocumentParser
from app.documents.contracts import DocumentParserUnavailable, ParsedResult


class FallbackDocumentParser(BaseDocumentParser):
    """只对服务不可用/超时降级一次，格式错误不会触发第二种解析器。"""

    def __init__(self, primary: BaseDocumentParser, fallback: BaseDocumentParser):
        self.primary = primary
        self.fallback = fallback
        self.name = primary.name

    async def parse(
        self, filename: str, content: bytes, media_type: str, **kwargs: Any,
    ) -> ParsedResult:
        try:
            return await self.primary.parse(filename, content, media_type, **kwargs)
        except (DocumentParserUnavailable, TimeoutError) as primary_error:
            try:
                result = await self.fallback.parse(filename, content, media_type, **kwargs)
            except Exception as fallback_error:
                # 保留备用解析器原有异常类型和主策略原因，HTTP 层仍能映射正确状态码。
                fallback_error.add_note(f"Primary parser {self.primary.name} failed: {type(primary_error).__name__}")
                raise fallback_error from primary_error
            # 返回实际成功解析器的名称，日志不包含远端密钥、URL 或上传正文。
            warning = f"{self.primary.name} 不可用（{type(primary_error).__name__}），已降级使用 {self.fallback.name}；版式或 OCR 效果可能不同。"
            return result.model_copy(update={"warnings": [warning, *result.warnings]})
