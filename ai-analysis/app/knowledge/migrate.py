"""显式、只读迁移旧 SQLite 快照；在线检索永远不调用此模块。"""
import argparse
from contextlib import closing
from datetime import datetime, timezone
import json
from pathlib import Path
import sqlite3
from app.knowledge.bm25 import LEXICAL_VERSION
from app.knowledge.common import normalize_vectors
from app.knowledge.factory import create_knowledge_registry
from app.knowledge.splitter import KnowledgeChunk
from app.settings import get_settings


def read_legacy(path: Path) -> tuple[str, list[tuple[dict, list]]]:
    """mode=ro 加读事务：不建表、不修改旧文件，保留旧版本号和切块 ID。"""
    if not path.is_file():
        raise FileNotFoundError(path)
    with closing(sqlite3.connect(path.resolve().as_uri() + "?mode=ro", uri=True)) as db:
        db.execute("PRAGMA query_only=ON")
        db.execute("BEGIN")
        current_meta = {key: json.loads(value) for key, value in db.execute("SELECT key,value FROM rag_meta")}
        current = current_meta.get("snapshot_version", "")
        snapshots = []
        for version, encoded in db.execute("SELECT version,metadata FROM rag_versions ORDER BY version"):
            metadata = json.loads(encoded)
            metadata["snapshot_version"] = version
            records = []
            for payload, vector in db.execute("SELECT payload,vector FROM rag_version_chunks WHERE version=? ORDER BY id", (version,)):
                data = json.loads(payload)
                data["tags"] = tuple(data["tags"])
                records.append((KnowledgeChunk(**data), json.loads(vector)))
            snapshots.append((metadata, records))
        if current and current not in {meta["snapshot_version"] for meta, _ in snapshots}:
            raise ValueError("legacy current version missing from history")
        return current, snapshots


def migrate_database(service, path: Path, include_history: bool = True) -> dict:
    """先验证全部所选旧版本的模型/维度；保留全部历史是默认策略，确保旧审核引用有效。"""
    current, snapshots = read_legacy(path)
    if not current:
        return {"status": "empty", "imported_versions": 0}
    selected = snapshots if include_history else [(meta, records) for meta, records in snapshots if meta["snapshot_version"] == current]
    prepared = []
    for old, records in selected:
        expected = f"rag-v1:{service.model_id}:{service.chunk_size}:{service.overlap}"
        if old.get("signature") != expected:
            raise ValueError("legacy model/chunk signature mismatch; use matching configuration or explicitly rebuild")
        matrix = normalize_vectors([vector for _, vector in records]) if records else None
        meta = {**old, "legacy_signature": old["signature"], "signature": service.signature,
                "embedding_signature": service.embedding_signature, "lexical_version": LEXICAL_VERSION,
                "embedding_model": service.model_id, "dimension": matrix.shape[1] if matrix is not None else 0,
                "chunk_size": service.chunk_size, "chunk_overlap": service.overlap,
                "chunk_count": len(records), "source_hashes": {},
                "migrated_at": datetime.now(timezone.utc).isoformat()}
        prepared.append((meta, [(chunk, vector.tolist()) for (chunk, _), vector in zip(records, matrix)] if records else []))
    imported = 0
    # 历史映射可以先注册，但直到当前版本也验证成功才切换 current 指针。
    for metadata, records in prepared:
        version = metadata["snapshot_version"]
        existing = service.store.registry.read(service.knowledge_base)["versions"].get(version)
        if existing:
            if existing.get("signature") != service.signature or existing.get("chunk_count") != len(records):
                raise ValueError("existing migrated version is incompatible")
            service.validate_snapshot(existing, {chunk.chunk_id for chunk, _ in records})
        else:
            service.publish_records(metadata, records, activate=False)
            imported += 1
    active = service.store.metadata(current)
    service.store.registry.publish(service.knowledge_base, active)
    return {"status": "imported", "snapshot_version": current, "imported_versions": imported,
            "available_versions": len(prepared), "chunk_count": active["chunk_count"]}


def main() -> None:
    """需要操作员显式执行；默认四库与全部历史，旧数据库保留作备份。"""
    parser = argparse.ArgumentParser(description="只读迁移旧 SQLite 知识索引到本地 Chroma")
    parser.add_argument("--knowledge-base", choices=["all", "adaptive", "corrective", "self", "resume"], default="all")
    parser.add_argument("--current-only", action="store_true", help="不导入历史，将导致旧审核引用不可查询")
    args = parser.parse_args()
    settings = get_settings()
    registry = create_knowledge_registry(settings)
    paths = {"adaptive": settings.knowledge_index_path, "corrective": settings.corrective_knowledge_index_path,
             "self": settings.self_knowledge_index_path, "resume": settings.resume_knowledge_index_path}
    report = {}
    for mode in registry.modes:
        if args.knowledge_base not in {"all", mode}:
            continue
        path = Path(paths[mode])
        if not path.exists():
            report[mode] = {"status": "missing", "legacy_path": str(path)}
            continue
        try:
            # 上次迁移可能在暂存 collection 创建后退出，先清理未注册构建。
            registry[mode].recover()
            report[mode] = migrate_database(registry[mode], path, not args.current_only)
        except Exception as exc:
            report[mode] = {"status": "failed", "error": str(exc)}
    print(json.dumps(report, ensure_ascii=False, indent=2))
    if any(item["status"] == "failed" for item in report.values()):
        raise SystemExit(1)


if __name__ == "__main__":
    main()
