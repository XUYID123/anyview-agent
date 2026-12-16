"""核验本次官方阅读包的入库产物、Chroma 正文与真实 HTTP 检索结果。

这是可重复执行的入库验收工具；不会修改知识库，不执行资料中的示例代码。
从磁盘分页读取正文与元数据，不读取全库 embeddings，也不调用生成模型。
"""
from datetime import datetime, timezone
from hashlib import sha256
import json
from pathlib import Path
import sys

import httpx

# 配置与资料包都锚定服务目录，启动位置变化不影响核验目标。
SERVICE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SERVICE_ROOT))
from app.settings import get_settings
from app.documents.storage import atomic_write
from app.knowledge.chroma_store import ChromaStore
from app.knowledge.snapshots import SnapshotRegistry

PACK_ROOT = SERVICE_ROOT / "data/source_imports/code-review-2026-10-10"


def load(path: Path):
    """读取已保存的计划或回执；文件缺失时明确失败，不臆造验收结果。"""
    return json.loads(path.read_text(encoding="utf-8"))


def digest(content: bytes) -> str:
    """统一使用 SHA-256 核对原件、正式 Markdown 和引用正文。"""
    return sha256(content).hexdigest()


def main() -> None:
    """先核验每份文件，再验证代表性问题和导入前固定快照。"""
    settings = get_settings()
    manifest = load(PACK_ROOT / "manifest.json")
    queries = load(SERVICE_ROOT / "evals/review_knowledge_queries.json")
    roots = {"adaptive": Path(settings.knowledge_base_path),
             "corrective": Path(settings.corrective_knowledge_base_path),
             "self": Path(settings.self_knowledge_base_path),
             "resume": Path(settings.resume_knowledge_base_path)}
    registry = SnapshotRegistry(Path(settings.knowledge_snapshot_path))
    stores = {kb: ChromaStore(Path(settings.chroma_persist_path), registry, kb) for kb in roots}
    report = {"checked_at": datetime.now(timezone.utc).isoformat(),
              "documents": [], "queries": [], "history": [], "failures": []}
    # 独立读取磁盘已发布快照；这也验证了导入进程之外能恢复 Chroma 正文。
    records = {kb: {chunk.chunk_id: chunk for chunk in store.documents(store.metadata())}
               for kb, store in stores.items() if kb != "resume"}
    headers = {"X-Internal-Token": settings.internal_token} if settings.internal_token else {}
    with httpx.Client(base_url="http://127.0.0.1:8000", headers=headers, timeout=120) as client:
        for key, item in manifest["documents"].items():
            # READY 必须由当前任务接口确认，不能只相信导入脚本旧回执。
            response = client.get(f"/api/v1/documents/{item['document_id']}")
            response.raise_for_status()
            task = response.json()
            kb = item["knowledge_base"]
            assert task["status"] == "READY", key
            original = Path(settings.document_storage_path) / item["document_id"] / "original.bin"
            parsed_path = original.parent / "parsed.json"
            markdown_path = original.parent / "document.md"
            published = roots[kb] / item["source"]
            parsed = load(parsed_path)
            assert digest(original.read_bytes()) == item["sha256"] == parsed["sha256"], key
            assert parsed["parser"] == "plain_text" and parsed["markdown"].strip(), key
            assert markdown_path.read_bytes() == published.read_bytes(), key
            assert stores[kb].metadata()["source_hashes"][item["source"]] == digest(published.read_bytes()), key
            chunks = [c for c in records[kb].values() if c.source == item["source"]]
            assert chunks and all(c.title == item["title"] and c.language == item["language"]
                                  and c.category == item["category"] for c in chunks), key
            assert all(set(c.tags) == set(t.strip().lower() for t in item["tags"].split(",")) for c in chunks), key
            report["documents"].append({"id": key, "status": task["status"], "source": item["source"],
                                         "chunks": len(chunks), "sha256": item["sha256"], "passed": True})

        for case in queries:
            request = {key: value for key, value in case.items() if key != "expected"}
            # 显式固定当前版本，避免验证期间把不同时刻的发布状态混在一起。
            request["snapshot_version"] = manifest["after"][case["knowledge_base"]]["snapshot_version"]
            response = client.post("/api/v1/knowledge/search", json=request)
            response.raise_for_status()
            hits = response.json()["items"]
            expected_source = manifest["documents"][case["expected"]]["source"]
            rank = next((i for i, hit in enumerate(hits, 1) if hit["source"] == expected_source), None)
            assert len({hit["chunk_id"] for hit in hits}) == len(hits)
            for hit in hits:
                chunk = records[case["knowledge_base"]][hit["chunk_id"]]
                assert hit["knowledge_base"] == case["knowledge_base"]
                assert hit["snapshot_version"] == request["snapshot_version"]
                assert hit["language"] in {"general", case["language"]}
                assert hit["document_id"] == digest(hit["source"].encode("utf-8"))
                assert hit["content_hash"] == digest(hit["excerpt"].encode("utf-8"))
                assert hit["excerpt"] == chunk.content
            record = {**case, "expected_rank": rank, "passed": rank is not None, "items": hits}
            report["queries"].append(record)
            if rank is None:
                report["failures"].append({"query": case["query"], "expected": case["expected"]})
            print(f"Query {len(report['queries'])}/{len(queries)} expected_rank={rank}", flush=True)

        for kb, query, language in [("adaptive", "Java 整数除零 ArithmeticException", "java"),
                                    ("corrective", "Python 列表 IndexError 越界修复", "python"),
                                    ("self", "审核结论需要证据，不能声称未执行的测试通过", "general")]:
            # 导入前的版本仍可检索，且不会包含本次新上传的来源。
            old_version = manifest["before"][kb]["snapshot_version"]
            response = client.post("/api/v1/knowledge/search", json={"query": query, "language": language,
                "knowledge_base": kb, "snapshot_version": old_version, "top_k": 3})
            response.raise_for_status()
            hits = response.json()["items"]
            old_chunks = {c.chunk_id: c for c in stores[kb].documents(stores[kb].metadata(old_version))}
            new_sources = {d["source"] for d in manifest["documents"].values()}
            assert hits and all(h["snapshot_version"] == old_version and h["source"] not in new_sources
                                and old_chunks[h["chunk_id"]].content == h["excerpt"] for h in hits), kb
            report["history"].append({"knowledge_base": kb, "version": old_version, "passed": True,
                                       "sources": [h["source"] for h in hits]})
        response = client.get("/api/v1/knowledge/status/all")
        response.raise_for_status()
        report["status"] = response.json()
        assert report["status"]["resume"] == manifest["before"]["resume"]
        assert report["status"] == manifest["after"]
        report["resume_unchanged"] = True
        report["total_new_chunks"] = sum(d["chunks"] for d in report["documents"])
        report["top5_hits"] = sum(q["passed"] for q in report["queries"])
        report["top3_hits"] = sum(q["expected_rank"] is not None and q["expected_rank"] <= 3 for q in report["queries"])
        report["top1_hits"] = sum(q["expected_rank"] == 1 for q in report["queries"])
        atomic_write(PACK_ROOT / "verification.json", json.dumps(report, ensure_ascii=False, indent=2).encode("utf-8"))
        print(json.dumps({k: report[k] for k in ["total_new_chunks", "top1_hits", "top3_hits", "top5_hits", "resume_unchanged", "failures"]}, ensure_ascii=False), flush=True)


if __name__ == "__main__":
    main()
