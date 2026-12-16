"""为既有批次准备失败 HTTP 样本重跑，并在续跑后合并完整失败历史。"""
import argparse
from collections import Counter
from datetime import datetime, timezone
import json
from pathlib import Path
import sys
from uuid import uuid4

# 该工具只整理记录，不调用模型，不修改审核逻辑或原批次的数据集。
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from app.documents.storage import atomic_write
from app.evaluation.report import write_report


def read_json(path):
    """统一以 UTF-8 读取已落盘的结构化记录。"""
    return json.loads(path.read_text(encoding="utf-8"))


def save_json(path, value):
    """使用原子替换，避免恢复工具中断时留下半个 JSON。"""
    atomic_write(path, json.dumps(value, ensure_ascii=False, indent=2).encode())


def report(root, manifest):
    """重新整理当前已完成记录；历史失败另存在 manifest 与不可变归档中。"""
    rows = [read_json(p) for p in (root / "records").glob("*.json")]
    return write_report(root, manifest, sorted(rows, key=lambda r: (r["case_id"], r["repeat"])))


def prepare(root):
    """只挑选 HTTP 未符合预期的审核记录，原件归档后允许现有续跑器重新执行。"""
    manifest = read_json(root / "manifest.json")
    # 上次若在提交归档索引后中断，只移除内容完全等同于已归档原件的槽位。
    # 新续跑结果有不同尝试编号，不能在恢复准备阶段误删。
    for previous in manifest.get("recovery_batches", []):
        for item in previous["records"]:
            path = root / "records" / item["record_name"]
            if not item.get("attached") and path.exists() and read_json(path) == read_json(root / item["record"]):
                path.unlink()
    recovery_id = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ") + "-" + uuid4().hex[:8]
    archive = root / "history" / "failed_http" / recovery_id
    selected = []
    for path in sorted((root / "records").glob("*.json")):
        row = read_json(path)
        # HTTP 成功而裁判失败的记录只需重新评分；不能无谓重跑整条审核图。
        if row["expected_http_status"] != 200 or row["http_status"] == 200:
            continue
        archived = archive / path.name
        save_json(archived, row)
        selected.append({"case_id": row["case_id"], "repeat": row["repeat"],
                         "record": str(archived.relative_to(root).as_posix()), "record_name": path.name,
                         "first_http_status": row["http_status"], "first_error_type": row.get("error_type"),
                         "attached": False})
    if not selected:
        report(root, manifest)
        return {"prepared": 0}
    batch = {"id": recovery_id, "prepared_at": datetime.now(timezone.utc).isoformat(), "records": selected}
    manifest.setdefault("recovery_batches", []).append(batch)
    # 先持久化归档索引，再移除重跑槽位；删除的仅是已完整归档的单个记录文件。
    save_json(root / "manifest.json", manifest)
    for item in selected:
        path = root / "records" / item["record_name"]
        assert read_json(root / item["record"]) == read_json(path)
        path.unlink()
    summary = report(root, manifest)
    return {"prepared": len(selected), "recovery_id": recovery_id, "remaining": summary["missing"],
            "next": "运行原有 evaluate.ps1 -Resume；结束后运行本工具 --phase finalize"}


def finalize(root):
    """将旧失败尝试并入新记录；审核最终答案与语义分数继续使用本次续跑结果。"""
    manifest = read_json(root / "manifest.json")
    attached, pending = 0, []
    for batch in manifest.get("recovery_batches", []):
        for item in batch["records"]:
            if item.get("attached"):
                continue
            path = root / "records" / item["record_name"]
            if not path.exists():
                pending.append(item["record_name"])
                continue
            old = read_json(root / item["record"])
            new = read_json(path)
            assert old["request"] == new["request"]
            recovery_key = f"{batch['id']}:{item['record_name']}"
            # 记录写入成功但 manifest 标记尚未提交时，重试 finalize 也不会重复拼接。
            keys = new.setdefault("recovery_keys", [])
            if recovery_key not in keys:
                new.setdefault("score_history", []).append({"kind": "previous_http_failure", "score": old["score"],
                                                           "archive": item["record"], "http_status": old["http_status"]})
                old_attempts = old["attempts"]
                for attempt in old_attempts:
                    attempt["recovery_round"] = batch["id"]
                for attempt in new["attempts"]:
                    attempt.setdefault("recovery_round", "current")
                new["attempts"] = old_attempts + new["attempts"]
                new["duration_ms"] += old["duration_ms"]
                new["api_duration_ms"] += old["api_duration_ms"]
                totals = new["trace_summary"]
                for name in ("tool_calls", "token_usage"):
                    values = Counter(totals.get(name, {}))
                    values.update(old["trace_summary"].get(name, {}))
                    totals[name] = dict(values)
                for name in ("model_attempts", "model_retries"):
                    totals[name] += old["trace_summary"].get(name, 0)
                totals["complete"] = totals["complete"] and old["trace_summary"]["complete"]
                keys.append(recovery_key)
                save_json(path, new)
            item["attached"] = True
            attached += 1
    save_json(root / "manifest.json", manifest)
    summary = report(root, manifest)
    return {"attached": attached, "pending": pending, "completed": summary["completed"],
            "historical_failed_review_runs": sum(len(b["records"]) for b in manifest.get("recovery_batches", [])),
            "scope": "最终状态按最新尝试，所有旧失败、耗时、重试和日志继续保留；停机等待时间不计入执行耗时。"}


def main():
    """两阶段显式操作，避免用户不知情地重复付费调用审核模型。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", required=True, type=Path)
    parser.add_argument("--phase", required=True, choices=("prepare", "finalize"))
    args = parser.parse_args()
    root = args.run_dir.resolve()
    result = prepare(root) if args.phase == "prepare" else finalize(root)
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
