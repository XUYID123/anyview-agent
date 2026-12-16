"""本地文档产物存储：固定 ID 路径和同目录原子写入。"""

import os
from pathlib import Path
import re
from tempfile import NamedTemporaryFile


def atomic_write(path: Path, content: bytes) -> None:
    """先完整写入临时文件并刷盘，再替换目标，避免读到半份文档。"""
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary: Path | None = None
    try:
        with NamedTemporaryFile(dir=path.parent, prefix=".document-", suffix=".tmp", delete=False) as handle:
            temporary = Path(handle.name)
            handle.write(content)
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(temporary, path)
    finally:
        if temporary is not None:
            temporary.unlink(missing_ok=True)


class DocumentFileStore:
    """原文件和解析产物独立于知识目录，失败任务不会被目录扫描误收录。"""

    def __init__(self, root: Path):
        self.root = root.resolve()
        self.root.mkdir(parents=True, exist_ok=True)

    def path(self, document_id: str, artifact: str) -> Path:
        """HTTP 参数只能选服务生成的 ID；文件名使用固定允许值。"""
        if not re.fullmatch(r"[0-9a-f]{32}", document_id):
            raise KeyError(document_id)
        if artifact not in {"original.bin", "document.md", "parsed.json"}:
            raise ValueError("unknown document artifact")
        path = self.root / document_id / artifact
        if not path.resolve().is_relative_to(self.root):
            raise ValueError("document artifact escaped storage root")
        return path

    def write(self, document_id: str, artifact: str, content: bytes) -> Path:
        """所有正文按不可预测文档 ID 保存，不使用用户提供的路径。"""
        path = self.path(document_id, artifact)
        atomic_write(path, content)
        return path
