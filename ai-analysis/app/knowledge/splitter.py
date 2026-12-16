"""先按 Markdown 标题分段，再以重叠窗口切分，保留引用所需的元数据。"""
# 知识切块：保留标题与章节，用带重叠的字符窗口生成可引用片段和稳定内容标识。

from dataclasses import asdict, dataclass
from hashlib import sha256
import json

from langchain_text_splitters import MarkdownHeaderTextSplitter, RecursiveCharacterTextSplitter

from app.knowledge.loader import KnowledgeDocument
from app.knowledge.assets import text_without_asset_links


# 不可变片段对象：保留文档身份和章节，用 chunk_id 支持向量复用及来源核对。
@dataclass(frozen=True)
class KnowledgeChunk:
    chunk_id: str
    title: str
    source: str
    language: str
    category: str
    section: str
    content: str
    tags: tuple[str, ...]

    # 把标题、章节、标签与正文组合为向量化文本，并去掉图片资产链接编号。
    def embedding_text(self) -> str:
        return f"{self.title}\n{self.section}\n{' '.join(self.tags)}\n{text_without_asset_links(self.content)}"


# 按 Markdown 标题分段后做字符窗口切块，哈希文档元数据与片段正文，最后按 chunk_id 去重。
def split_documents(
    documents: list[KnowledgeDocument], chunk_size: int, overlap: int,
) -> list[KnowledgeChunk]:
    # 先识别一级到三级 Markdown 标题并保留标题文字，以便来源章节与正文共同进入模型。
    headers = MarkdownHeaderTextSplitter(
        headers_to_split_on=[("#", "title"), ("##", "section"), ("###", "subsection")],
        strip_headers=False,
    )
    # 再按段落、换行、中文标点、空格等逐步切分；窗口重叠减少边界处知识断裂。
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=chunk_size, chunk_overlap=overlap,
        separators=["\n\n", "\n", "。", "；", " ", ""],
    )
    chunks = []
    for document in documents:
        for part in splitter.split_documents(headers.split_text(document.content)):
            section = " / ".join(part.metadata.values())
            # 内容和元数据共同确定 ID，修改语言、标题或正文都会重新向量化。
            # 使用元数据和片段内容生成哈希；同一文档其他正文变化也可能改变片段 ID。
            payload = {**asdict(document), "content": part.page_content, "section": section}
            chunk_id = sha256(json.dumps(payload, ensure_ascii=False, sort_keys=True).encode()).hexdigest()
            chunks.append(KnowledgeChunk(
                chunk_id=chunk_id, title=document.title, source=document.source,
                language=document.language, category=document.category, section=section,
                content=part.page_content, tags=document.tags,
            ))
    return list({chunk.chunk_id: chunk for chunk in chunks}.values())
