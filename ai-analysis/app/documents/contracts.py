"""文档解析的公共契约；具体策略与 HTTP 入口均只依赖这些类型。"""

from typing import Literal

from pydantic import BaseModel, Field, computed_field


# 原有名称继续有效，新增策略名称也可以由 HTTP 表单显式指定。
ParserName = Literal["unstructured", "mineru", "spreadsheet", "plain_text"]
ParserChoice = Literal["auto", "unstructured", "mineru", "spreadsheet", "plain_text"]


class DocumentPreprocessError(RuntimeError):
    """所有文档预处理业务异常的公共基类。"""


class DocumentParserUnavailable(DocumentPreprocessError):
    """缺少可选依赖、远端服务未配置或暂时不可用。"""


class DocumentParseFailed(DocumentPreprocessError):
    """输入内容、解析结果或远端协议无效。"""


class UnsupportedDocumentType(DocumentPreprocessError):
    """文件类型不受支持，或显式策略无法处理该类型。"""


class DocumentTooLarge(DocumentPreprocessError):
    """原文件或展开后的表格超出处理预算。"""


class DocumentElement(BaseModel):
    """跨解析器的统一元素；图片/PDF 策略也返回相同字段结构。"""

    type: str
    text: str = ""
    page_number: int | None = None
    text_as_html: str | None = None


class DocumentPreprocessResponse(BaseModel):
    """标准结果：保留旧 parser 字段，parser_name 始终由它计算，避免两者不一致。"""

    filename: str
    media_type: str
    parser: ParserName
    sha256: str
    markdown: str
    elements: list[DocumentElement] = Field(default_factory=list)
    warnings: list[str] = Field(default_factory=list)

    @computed_field
    @property
    def parser_name(self) -> ParserName:
        """向新调用方暴露策略名称；旧调用方仍可使用 parser。"""
        return self.parser


# 统一策略接口使用此名称，HTTP 层继续使用原名称，两者实际为同一模型。
ParsedResult = DocumentPreprocessResponse
