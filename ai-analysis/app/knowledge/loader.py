"""从 Markdown 文件加载编程知识。"""
# 资料加载：读取知识目录中的 Markdown 和简易元数据头，得到标准文档对象。

from dataclasses import dataclass
from pathlib import Path


# 不可变原始资料对象：文档级标题、相对来源、语言、类别、标签和正文。
@dataclass(frozen=True)
class KnowledgeDocument:
    title: str
    source: str
    language: str
    category: str
    tags: tuple[str, ...]
    content: str


# 按路径排序递归读取 Markdown，排除说明文件和符号链接；目录不存在返回空列表。
def load_markdown_documents(root: Path) -> list[KnowledgeDocument]:
    """读取知识目录下的 Markdown 文件，使用简单元数据头描述文档。"""
    if not root.exists():
        return []

    documents: list[KnowledgeDocument] = []
    for path in sorted(root.rglob("*.md")):
        if path.name.lower() == "readme.md":
            continue
        if path.is_symlink():
            continue
        documents.append(_parse_document(path, root))
    return documents


# 从元数据或第一标题推导文档标题，归一化标签/语言/类别，保留相对来源路径和正文。
def _parse_document(path: Path, root: Path) -> KnowledgeDocument:
    text = path.read_text(encoding="utf-8")
    metadata, content = _split_metadata(text)
    title = metadata.get("title") or _first_heading(content) or path.stem
    tags = tuple(
        tag.strip().lower()
        for tag in metadata.get("tags", "").split(",")
        if tag.strip()
    )
    return KnowledgeDocument(
        title=title,
        source=path.relative_to(root).as_posix(),
        language=metadata.get("language", "general").lower(),
        category=metadata.get("category", "general").lower(),
        tags=tags,
        content=content.strip(),
    )


# 解析首尾 --- 之间的简单 key:value 头；无合法头时将全文视为正文。
def _split_metadata(text: str) -> tuple[dict[str, str], str]:
    lines = text.splitlines()
    if not lines or lines[0].strip() != "---":
        return {}, text

    end = next(
        (index for index, line in enumerate(lines[1:], start=1) if line.strip() == "---"),
        None,
    )
    if end is None:
        return {}, text

    metadata: dict[str, str] = {}
    for line in lines[1:end]:
        key, separator, value = line.partition(":")
        if separator:
            metadata[key.strip().lower()] = value.strip()
    return metadata, "\n".join(lines[end + 1 :])


# 找第一个一级 Markdown 标题作为备用标题，未找到则返回空字符串。
def _first_heading(text: str) -> str:
    for line in text.splitlines():
        if line.startswith("# "):
            return line[2:].strip()
    return ""
