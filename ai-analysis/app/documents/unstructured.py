"""本地通用文档策略：重用原 Unstructured 元素归一化逻辑。"""
import asyncio
from io import BytesIO
from typing import Any

from app.documents.base import BaseDocumentParser
from app.documents.contracts import DocumentElement, DocumentParseFailed, DocumentParserUnavailable, ParsedResult


class UnstructuredParser(BaseDocumentParser):
    """格式相关的可选依赖只在解析时加载，接口启动不触发模型或 OCR 加载。"""

    name = "unstructured"

    async def parse(self, filename: str, content: bytes, media_type: str, **kwargs: Any) -> ParsedResult:
        # partition 属于同步 CPU/IO 工作；在线程中执行，避免阻塞 FastAPI 事件循环。
        elements, warnings = await asyncio.to_thread(
            _parse_with_unstructured, filename, content, media_type, kwargs.get("language", "auto"),
        )
        return self.build_result(filename, content, media_type, _elements_to_markdown(elements), elements, warnings, **kwargs)


# 调用本地解析库并保留页码、元素类型与表格 HTML；异常映射沿用旧体系。
def _parse_with_unstructured(
    filename: str, content: bytes, media_type: str, language: str,
) -> tuple[list[DocumentElement], list[str]]:
    try:
        from unstructured.partition.auto import partition
    except ImportError as exc:
        raise DocumentParserUnavailable(
            "Unstructured is not installed; install requirements.txt with document extras"
        ) from exc

    # 将接口语言代码转换为解析器/OCR 使用的语言标识，auto 则交给解析器自动判断。
    language_aliases = {"zh": "chi_sim", "zh-cn": "chi_sim", "en": "eng", "en-us": "eng"}
    normalized_language = language.strip().lower()
    kwargs: dict[str, Any] = {}
    if normalized_language != "auto":
        kwargs["languages"] = [language_aliases.get(normalized_language, normalized_language)]
    try:
        parsed = partition(
            file=BytesIO(content),
            metadata_filename=filename,
            content_type=media_type,
            **kwargs,
        )
    except ImportError as exc:
        raise DocumentParserUnavailable(
            "A format-specific Unstructured dependency is missing; install the matching document extra"
        ) from exc
    except Exception as exc:
        raise DocumentParseFailed("Unstructured could not parse the uploaded document") from exc

    elements: list[DocumentElement] = []
    # 从不同元素统一提取可选元数据；页码和表格字段类型不符合时置空。
    for item in parsed:
        metadata = getattr(item, "metadata", None)
        page_number = getattr(metadata, "page_number", None) if metadata else None
        table_html = getattr(metadata, "text_as_html", None) if metadata else None
        elements.append(DocumentElement(
            type=str(getattr(item, "category", type(item).__name__)),
            text=str(getattr(item, "text", "") or ""),
            page_number=page_number if isinstance(page_number, int) else None,
            text_as_html=table_html if isinstance(table_html, str) else None,
        ))
    warnings = [] if elements else ["Unstructured returned no document elements."]
    return elements, warnings

# 按类型生成标题、列表、表格和正文，保留原有文档结构。
def _elements_to_markdown(elements: list[DocumentElement]) -> str:
    sections: list[str] = []
    for element in elements:
        text = element.text.strip()
        kind = element.type.lower().replace("_", "")
        # 保留标题、列表和表格结构，忽略纯分页符；正文元素以空行分隔。
        if kind in {"pagebreak", "pagebreakelement"}:
            continue
        if kind == "title":
            sections.append(f"# {text}" if text else "")
        elif kind in {"header", "sectionheader"}:
            sections.append(f"## {text}" if text else "")
        elif kind == "listitem":
            sections.append(f"- {text}" if text else "")
        elif kind == "table":
            sections.append(element.text_as_html or text)
        elif text:
            sections.append(text)
    return "\n\n".join(part for part in sections if part).strip()
