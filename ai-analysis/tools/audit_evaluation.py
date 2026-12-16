"""独立核验已结束的评测批次：检查次数、输入版本、完整日志和公开 usage。"""
import argparse
from collections import Counter
from hashlib import sha256
import json
from pathlib import Path
import sys

# 直接执行 tools 脚本时，也从本服务目录导入现有日志读取器。
SERVICE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SERVICE_ROOT))
from app.documents.storage import atomic_write
from app.observability.review_trace import read_events


def source_version(request):
    """按实际审核图的规则计算版本：只使用路径和正文，不使用任务编号。"""
    files = request.get("files") or []
    payload = ([(f["path"], f["content"]) for f in sorted(files, key=lambda f: f["path"])]
               if files else [(request.get("source_path"), request["code"])])
    return sha256(json.dumps(payload, ensure_ascii=False).encode()).hexdigest()


def check_trace(directory, require_request):
    """逐个解析完整载荷；读取器会核对 blob 的 SHA-256 与目录边界。"""
    errors = []
    counters = Counter()
    usage = Counter()
    try:
        events = read_events(directory, resolve_blobs=True)
    except Exception as error:
        return {"errors": [f"{type(error).__name__}: {error}"], "events": 0}
    if not events:
        errors.append("没有事件日志")
    starts = {}
    terminals = Counter()
    sequences = []
    for event in events:
        sequences.append(event["sequence"])
        kind, phase = event["kind"], event["phase"]
        counters[f"{kind}.{phase}"] += 1
        span_id = event.get("span_id")
        if phase == "start" and span_id:
            if span_id in starts:
                errors.append(f"重复 span: {span_id}")
            starts[span_id] = event
        elif phase in {"end", "error"} and span_id:
            terminals[span_id] += 1
        if kind == "model" and phase == "end":
            payload = event.get("payload") or {}
            raw = payload.get("raw", payload)
            if isinstance(raw, dict):
                metadata = raw.get("usage_metadata") or {}
                for name in ("input_tokens", "output_tokens", "total_tokens"):
                    usage[name] += metadata.get(name, 0)
                # 仅保留供应商报告的数量，不读取隐藏思考内容。
                usage["reasoning_tokens"] += metadata.get("output_token_details", {}).get("reasoning", 0)
    if sequences != list(range(1, len(events) + 1)):
        errors.append("事件序号缺失、重复或顺序错误")
    for span_id, event in starts.items():
        if terminals[span_id] != 1:
            errors.append(f"span 未恰好结束一次: {event['name']} ({span_id})")
        parent = event.get("parent_span_id")
        if parent and parent not in starts:
            errors.append(f"父 span 不存在: {parent}")
    if set(terminals) - set(starts):
        errors.append("存在没有起点的终态 span")
    if require_request and counters["request.end"] + counters["request.error"] != 1:
        errors.append("HTTP 请求日志缺少唯一终态")
    return {"errors": errors, "events": len(events), "counts": dict(counters), "token_usage": dict(usage)}


def audit(root):
    """读取冻结的输入和结果，区分批次完整性与模型质量，不重新调用审核服务。"""
    manifest = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
    cases = [json.loads(line) for line in (root / "dataset.jsonl").read_text(encoding="utf-8").splitlines() if line]
    cases_by_id = {case["id"]: case for case in cases}
    expected = {(case["id"], repeat) for case in cases for repeat in range(1, manifest["repetitions"] + 1)}
    errors, seen, rows = [], set(), []
    trace_checks = {}
    actual_ids = set()
    frozen_hash = sha256(json.dumps(cases, ensure_ascii=False, sort_keys=True).encode()).hexdigest()
    if frozen_hash != manifest["dataset_sha256"]:
        errors.append("批次数据集哈希不一致")
    if not manifest.get("finished_at"):
        errors.append("批次尚未记录 finished_at")
    for path in sorted((root / "records").glob("*.json")):
        row = json.loads(path.read_text(encoding="utf-8"))
        rows.append(row)
        key = (row["case_id"], row["repeat"])
        if key in seen or key not in expected:
            errors.append(f"重复或计划外结果: {key}")
        seen.add(key)
        case = cases_by_id.get(row["case_id"])
        if case and row["request"] != case["request"]:
            errors.append(f"记录输入与冻结样本不一致: {key}")
        for attempt in row["attempts"]:
            trace_id = attempt["trace_id"]
            if trace_id in actual_ids:
                errors.append(f"不同尝试复用了会话编号: {trace_id}")
            actual_ids.add(trace_id)
            trace_checks[trace_id] = check_trace(root / "traces" / trace_id, require_request=True)
        body = row.get("response")
        if row["http_status"] == 200 and isinstance(body, dict):
            last_id = row["attempts"][-1]["trace_id"]
            if body.get("thread_id") != last_id or body.get("review_id") != last_id:
                errors.append(f"响应编号与最后一次实际尝试不一致: {key}")
            if body.get("code_version") != source_version(row["request"]):
                errors.append(f"源码版本不一致: {key}")
            if body.get("knowledge_versions") != manifest["knowledge_versions"]:
                errors.append(f"知识版本不一致: {key}")
            for source in body.get("knowledge_sources", []):
                if source.get("snapshot_version") != manifest["knowledge_versions"].get(source.get("knowledge_base")):
                    errors.append(f"引用知识版本不一致: {key}")
    missing = sorted(expected - seen)
    if missing:
        errors.append(f"缺少 {len(missing)} 次计划结果")
    judge_root = root / "judge_traces"
    # 只测非法入参时没有裁判目录，这是正常情况，不能误报文件不存在。
    judge_checks = {p.name: check_trace(p, require_request=False)
                    for p in sorted(judge_root.iterdir()) if p.is_dir()} if judge_root.exists() else {}
    for name, result in {**trace_checks, **judge_checks}.items():
        if result["errors"]:
            errors.extend(f"{name}: {error}" for error in result["errors"])
    audit_usage, judge_usage = Counter(), Counter()
    for check in trace_checks.values():
        audit_usage.update(check.get("token_usage", {}))
    for check in judge_checks.values():
        judge_usage.update(check.get("token_usage", {}))
    return {
        "run_id": manifest["run_id"], "complete": not errors, "errors": errors,
        "planned": len(expected), "records": len(rows), "missing": missing,
        "http_attempts": len(actual_ids), "review_trace_directories": len(trace_checks),
        "judge_trace_directories": len(judge_checks),
        "review_events": sum(c["events"] for c in trace_checks.values()),
        "judge_events": sum(c["events"] for c in judge_checks.values()),
        "review_token_usage": dict(audit_usage), "judge_token_usage": dict(judge_usage),
        "traces": trace_checks, "judge_traces": judge_checks,
        "scope": "只核验已记录的数据和日志；不证明模型结论正确，不恢复隐藏思维链，不换算费用。",
    }


def main():
    """将详细核验报告写回该批次，控制台只输出摘要和核验错误。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", type=Path, required=True)
    args = parser.parse_args()
    root = args.run_dir.resolve()
    result = audit(root)
    atomic_write(root / "integrity_audit.json", json.dumps(result, ensure_ascii=False, indent=2).encode())
    print(json.dumps({k: v for k, v in result.items() if k not in {"traces", "judge_traces"}}, ensure_ascii=False, indent=2))
    raise SystemExit(0 if result["complete"] else 1)


if __name__ == "__main__":
    main()
