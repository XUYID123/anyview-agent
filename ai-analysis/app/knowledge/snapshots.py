"""JSON 快照目录：原子替换 manifest 是唯一发布提交点。"""
import json
from pathlib import Path
from threading import RLock
from app.documents.storage import atomic_write


class SnapshotRegistry:
    """单 API 实例共享；保留已发布历史，不自动回收审核引用。"""

    def __init__(self, root: Path):
        """每库一个 JSON，锁保护同进程读改写。"""
        self.root = root.resolve()
        self.root.mkdir(parents=True, exist_ok=True)
        self.lock = RLock()

    def path(self, knowledge_base: str) -> Path:
        """限制库名，避免外部参数被用作路径。"""
        if knowledge_base not in {"adaptive", "corrective", "self", "resume"}:
            raise ValueError("unknown knowledge base")
        return self.root / f"{knowledge_base}.json"

    def read(self, knowledge_base: str) -> dict:
        """无 manifest 表示未建库；损坏直接报错，绝不静默回退。"""
        with self.lock:
            path = self.path(knowledge_base)
            if not path.exists():
                return {"format": 1, "knowledge_base": knowledge_base, "current": "", "versions": {}}
            data = json.loads(path.read_text(encoding="utf-8"))
            if data.get("format") != 1 or data.get("knowledge_base") != knowledge_base:
                raise ValueError("invalid snapshot manifest")
            return data

    def get(self, knowledge_base: str, version: str | None = None) -> dict:
        """先固定版本，再取得 collection 映射，检索全程使用该映射。"""
        data = self.read(knowledge_base)
        chosen = data["current"] if version is None else version
        if not chosen and version is None:
            return {}
        if chosen not in data["versions"]:
            raise KeyError(f"knowledge snapshot not found: {chosen}")
        return data["versions"][chosen]

    def publish(self, knowledge_base: str, metadata: dict, activate: bool = True) -> None:
        """调用方先验证 Chroma/BM25；返回后版本已提交，不再撤回正文。"""
        with self.lock:
            data = self.read(knowledge_base)
            version = metadata["snapshot_version"]
            existing = data["versions"].get(version)
            if existing and existing != metadata:
                raise ValueError("immutable snapshot already exists")
            data["versions"][version] = metadata
            if activate:
                data["current"] = version
            atomic_write(self.path(knowledge_base), json.dumps(data, ensure_ascii=False, sort_keys=True).encode("utf-8"))
