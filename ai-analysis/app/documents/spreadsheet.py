"""表格策略：CSV/TSV 使用标准库，XLSX 使用只读工作簿，输出 Markdown 表格。"""

import asyncio
import csv
from html import escape
from io import BytesIO, StringIO
from pathlib import Path
from typing import Any, Iterable
from zipfile import ZipFile

from app.documents.base import BaseDocumentParser
from app.documents.contracts import (
    DocumentElement, DocumentParseFailed, DocumentParserUnavailable,
    DocumentTooLarge, ParsedResult, UnsupportedDocumentType,
)
from app.documents.plain_text import decode_text


def _cell_text(value: Any) -> str:
    """转义表格分隔符、反斜杠及 HTML，单元格换行以 <br> 保留。"""
    text = "" if value is None else str(value)
    return escape(text).replace("\\", "\\\\").replace("|", "\\|").replace("\r\n", "\n").replace("\r", "\n").replace("\n", "<br>")


class SpreadsheetParser(BaseDocumentParser):
    """第一条非空行作为表头；保留多工作表、空单元格和公式原文。"""

    name = "spreadsheet"

    def __init__(self, max_cells: int = 200_000, max_expanded_bytes: int = 100_000_000):
        # 上传文件大小不能约束 XLSX 解压大小，因此分别限制展开体积和处理单元格数。
        self.max_cells = max_cells
        self.max_expanded_bytes = max_expanded_bytes

    async def parse(
        self, filename: str, content: bytes, media_type: str, **kwargs: Any,
    ) -> ParsedResult:
        markdown, elements, warnings = await asyncio.to_thread(self._parse, filename, content)
        return self.build_result(filename, content, media_type, markdown, elements, warnings, **kwargs)

    def _table(self, rows: Iterable[Iterable[Any]], budget: list[int]) -> tuple[str, bool]:
        """逐行读取并限制全工作簿预算；最后补齐不规则行，避免列对齐错误。"""
        data: list[list[str]] = []
        has_formula = False
        for row in rows:
            values = list(row)
            budget[0] += len(values)
            if budget[0] > self.max_cells:
                raise DocumentTooLarge("spreadsheet exceeds the cell processing limit")
            if not any(value is not None and str(value).strip() for value in values):
                continue
            has_formula |= any(isinstance(value, str) and value.startswith("=") for value in values)
            data.append([_cell_text(value) for value in values])
        if not data:
            return "", has_formula
        width = max(map(len, data))
        padded = [row + [""] * (width - len(row)) for row in data]
        line = lambda row: "| " + " | ".join(row) + " |"
        markdown = "\n".join([line(padded[0]), line(["---"] * width), *(line(row) for row in padded[1:])])
        return markdown, has_formula

    def _parse(self, filename: str, content: bytes):
        """同步格式解析在工作线程运行；异常保留为统一业务类型。"""
        suffix = Path(filename).suffix.lower()
        budget = [0]
        if suffix in {".csv", ".tsv"}:
            text, warnings = decode_text(content)
            try:
                table, _ = self._table(csv.reader(StringIO(text, newline=""), delimiter="\t" if suffix == ".tsv" else ",", strict=True), budget)
            except csv.Error as exc:
                raise DocumentParseFailed("invalid delimited table") from exc
            return table, [DocumentElement(type="Table", text=table)] if table else [], warnings
        if suffix != ".xlsx":
            raise UnsupportedDocumentType("spreadsheet strategy supports CSV, TSV and XLSX")
        try:
            from openpyxl import load_workbook
        except ImportError as exc:
            raise DocumentParserUnavailable("openpyxl is required for XLSX parsing") from exc
        workbook = None
        try:
            # 在 openpyxl 展开文件前检查 ZIP 声明体积，防止小上传造成过大的内存开销。
            with ZipFile(BytesIO(content)) as archive:
                if sum(item.file_size for item in archive.infolist()) > self.max_expanded_bytes:
                    raise DocumentTooLarge("XLSX exceeds the expanded size limit")
            workbook = load_workbook(BytesIO(content), read_only=True, data_only=False, keep_links=False)
            sections, elements, warnings = [], [], []
            for sheet in workbook.worksheets:
                # 部分生成器写错工作表 dimensions；让只读迭代从实际 XML 推导范围。
                sheet.reset_dimensions()
                table, formulas = self._table(sheet.iter_rows(values_only=True), budget)
                if not table:
                    warnings.append(f"工作表 {sheet.title} 为空，已跳过。")
                    continue
                sections.append(f"## {_cell_text(sheet.title)}\n\n{table}")
                elements.extend([DocumentElement(type="Title", text=sheet.title), DocumentElement(type="Table", text=table)])
                if formulas:
                    warnings.append(f"工作表 {sheet.title} 的公式以原文保留，未执行或计算公式。")
            return "\n\n".join(sections), elements, warnings
        except (DocumentTooLarge, DocumentParseFailed):
            raise
        except Exception as exc:
            raise DocumentParseFailed("could not parse XLSX workbook") from exc
        finally:
            if workbook is not None:
                workbook.close()
