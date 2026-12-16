"""离线整理已测试数据、完整可观察过程和逐次 token；不启动测试或调用模型。"""
import argparse
from collections import Counter, defaultdict
import csv
from datetime import datetime, timezone
import json
from pathlib import Path
import re
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from app.documents.storage import atomic_write
from app.evaluation.report import summarize, write_html
from app.observability.review_trace import read_events


def dump(path, value):
    """以原子方式保存汇总，原始 records 和原始事件日志保持不变。"""
    atomic_write(path, json.dumps(value, ensure_ascii=False, indent=2).encode())


def usage_totals(calls):
    """只累加供应商实际报告值；未知不能补零，子项不能再次加入总 token。"""
    fields = ("input_tokens", "output_tokens", "total_tokens", "cached_input_tokens", "uncached_input_tokens", "reasoning_tokens")
    values = {field: (sum(c[field] for c in calls if c.get(field) is not None)
                      if not calls or any(c.get(field) is not None for c in calls) else None) for field in fields}
    values.update(model_calls=len(calls), calls_with_usage=sum(c["usage_known"] for c in calls),
                  calls_without_usage=sum(not c["usage_known"] for c in calls))
    values["total_is_complete"] = values["calls_without_usage"] == 0
    return values


def role_for(event, starts, scope):
    """沿父 span 查找角色主节点，避免三个同名 specialist 节点混在一起。"""
    if scope == "judge":
        return "judge"
    current, visited = event.get("parent_span_id"), set()
    while current and current not in visited:
        visited.add(current)
        parent = starts.get(current, {})
        name = parent.get("name", "")
        # 新教学图复用同一日志/Token 导出，不能再把它误记成未知角色。
        if name.startswith("tutoring."):
            return "tutoring_workflow"
        if name.startswith("main."):
            return name.removeprefix("main.")
        current = parent.get("parent_span_id")
    return "unknown"


def extract_calls(events, trace_info):
    """模型调用按 span 一一关联；重试、取消、解析错误和缺失 usage 独立标记。"""
    starts = {e["span_id"]: e for e in events if e["phase"] == "start" and e.get("span_id")}
    ends = {e["span_id"]: e for e in events if e["phase"] in {"end", "error"} and e.get("span_id")}
    calls, tools = [], []
    for event in events:
        if event["phase"] != "start" or event["kind"] not in {"model", "tool"}:
            continue
        terminal = ends.get(event["span_id"])
        result = terminal.get("payload") or {} if terminal else {}
        inputs = event.get("payload") or {}
        role = role_for(event, starts, trace_info["scope"])
        base = {**trace_info, "call_id": event["span_id"], "operation": event["name"], "role": role,
                "parent_span_id": event.get("parent_span_id"), "started_at": event["time"],
                "ended_at": terminal["time"] if terminal else None,
                "duration_ms": round(terminal["duration_ms"], 3) if terminal else None,
                "start_sequence": event["sequence"], "end_sequence": terminal["sequence"] if terminal else None,
                "status": "completed" if terminal and terminal["phase"] == "end" else "error" if terminal else "incomplete"}
        if event["kind"] == "tool":
            tools.append({**base, "parameters": inputs, "result": result})
            continue
        raw = result.get("raw", result) if isinstance(result, dict) else {}
        raw = raw if isinstance(raw, dict) else {}
        usage = raw.get("usage_metadata") or {}
        response_metadata = raw.get("response_metadata") or {}
        provider_usage = response_metadata.get("token_usage") or {}
        parameters = inputs.get("parameters", {})
        error = result if terminal and terminal["phase"] == "error" else {}
        parsed_error = result.get("parsing_error") if isinstance(result, dict) else None
        retries = [e for e in events if e["kind"] == "retry" and e["name"] == event["name"]
                   and e.get("parent_span_id") == event.get("parent_span_id")
                   and e.get("payload", {}).get("attempt") == inputs.get("attempt")]
        calls.append({**base, "model": parameters.get("model"), "model_attempt": inputs.get("attempt"),
                      "parameters": parameters, "status": "parse_error" if parsed_error else base["status"],
                      "error_type": error.get("type") or (parsed_error.get("type") if isinstance(parsed_error, dict) else None), "error_message": error.get("message"),
                      "parse_error": parsed_error, "usage_known": bool(usage) or bool(provider_usage),
                      "input_tokens": usage.get("input_tokens", provider_usage.get("prompt_tokens")),
                      "output_tokens": usage.get("output_tokens", provider_usage.get("completion_tokens")),
                      "total_tokens": usage.get("total_tokens", provider_usage.get("total_tokens")),
                      "cached_input_tokens": usage.get("input_token_details", {}).get("cache_read", provider_usage.get("prompt_cache_hit_tokens")),
                      "uncached_input_tokens": provider_usage.get("prompt_cache_miss_tokens"),
                      "reasoning_tokens": usage.get("output_token_details", {}).get("reasoning"),
                      "retry_scheduled": bool(retries), "retry_delay_seconds": sum(e["payload"]["delay_seconds"] for e in retries)})
    return calls, tools


def write_csv(path, rows, columns):
    """UTF-8 BOM 便于 Excel 直接查看；未知数值在 CSV 中留空。"""
    with path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=columns, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(rows)


def organize(root):
    """把已完成结果、没有最终 record 的尝试和所有日志统一整理到 organized。"""
    manifest = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
    rows = [json.loads(p.read_text(encoding="utf-8")) for p in sorted((root / "records").glob("*.json"))]
    cases = [json.loads(line) for line in (root / "dataset.jsonl").read_text(encoding="utf-8").splitlines() if line]
    by_request = {json.dumps(c["request"], ensure_ascii=False, sort_keys=True): c for c in cases}
    record_map, trace_info, attempts = {}, {}, {}
    for row in rows:
        logical = f"{row['case_id']}-r{row['repeat']}"
        record_map[logical] = row
        for attempt in row["attempts"]:
            trace_info[attempt["trace_id"]] = {"trace_id": attempt["trace_id"], "scope": "review",
                                             "case_id": row["case_id"], "question": row["question"],
                                             "scenario": row["scenario"], "repeat": row["repeat"], "http_attempt": attempt["attempt"]}
            attempts[attempt["trace_id"]] = {**trace_info[attempt["trace_id"]], **attempt, "logical_result_saved": True}
    # 有 HTTP 尝试文件但未来得及写完整 record 时，仍能知道客户端确实收到的状态。
    for path in sorted((root / "attempts").glob("*.json")):
        attempt = json.loads(path.read_text(encoding="utf-8"))
        if attempt["trace_id"] in attempts:
            continue
        match = re.fullmatch(r"(.+)-r(\d+)-a\d+", path.stem)
        if match:
            case = next(c for c in cases if c["id"] == match[1])
            attempts[attempt["trace_id"]] = {**attempt, "scope": "abandoned_review", "case_id": case["id"],
                                            "question": case["question"], "scenario": case["scenario"],
                                            "repeat": int(match[2]), "http_attempt": attempt["attempt"], "logical_result_saved": False}
    out = root / "organized"
    out.mkdir(exist_ok=True)
    directories = {}
    for name in ("traces", "orphan_traces"):
        folder = root / name
        if folder.exists():
            directories.update({p.name: p for p in folder.iterdir() if p.is_dir()})
    judge_root = root / "judge_traces"
    if judge_root.exists():
        directories.update({p.name: p for p in judge_root.iterdir() if p.is_dir()})
    calls, tools, process_index, unfinished = [], [], {}, []
    # 完整上下文流式写入 JSONL，逐 trace 一行，避免一次在内存装下全部大载荷。
    process_path = out / "process_logs.jsonl"
    with process_path.open("w", encoding="utf-8") as handle:
        for line_number, (name, directory) in enumerate(sorted(directories.items()), 1):
            events = read_events(directory, resolve_blobs=True)
            if not events:
                continue
            if directory.parent.name == "judge_traces":
                logical = next((key for key in record_map if name.startswith(key + "-")), None)
                row = record_map.get(logical, {})
                info = {"trace_id": name, "scope": "judge", "case_id": row.get("case_id"), "question": row.get("question"),
                        "scenario": row.get("scenario"), "repeat": row.get("repeat"), "http_attempt": None}
            else:
                info = trace_info.get(name)
                if info is None:
                    request = events[0].get("payload", {})
                    plain = {k: v for k, v in request.items() if k not in {"thread_id", "request_id"}}
                    case = by_request.get(json.dumps(plain, ensure_ascii=False, sort_keys=True), {})
                    saved = attempts.get(name, {})
                    info = {"trace_id": name, "scope": "abandoned_review", "case_id": case.get("id"), "question": case.get("question"),
                            "scenario": case.get("scenario"), "repeat": saved.get("repeat"), "http_attempt": saved.get("attempt")}
                    terminal = next((e for e in reversed(events) if e["kind"] == "request" and e["phase"] in {"end", "error"}), None)
                    unfinished.append({**info, "client_http_status": saved.get("http_status"),
                                       "server_http_status": terminal.get("payload", {}).get("status_code") if terminal else None,
                                       "client_status": "response_saved_result_pending" if saved else "unknown_after_interruption"})
                    if name not in attempts:
                        attempts[name] = {**info, "request": request, "http_status": None, "logical_result_saved": False,
                                          "started_at": events[0]["time"], "duration_ms": None, "timeout": None}
            extracted, extracted_tools = extract_calls(events, info)
            calls.extend(extracted)
            tools.extend(extracted_tools)
            process_index[name] = {**info, "line": len(process_index) + 1, "events": len(events), "original_log": str((directory / "events.jsonl").relative_to(root).as_posix())}
            handle.write(json.dumps({**info, "events": events}, ensure_ascii=False) + "\n")
    calls_by_trace = defaultdict(list)
    for call in calls:
        calls_by_trace[call["trace_id"]].append(call)
    for trace_id, attempt in attempts.items():
        attempt["token_usage"] = usage_totals(calls_by_trace[trace_id])
    for row in rows:
        selected = [c for c in calls if c["case_id"] == row["case_id"] and c["repeat"] == row["repeat"] and c["scope"] in {"review", "judge"}]
        row["model_calls"] = selected
        row["token_usage"] = {scope: usage_totals([c for c in selected if c["scope"] == scope]) for scope in ("review", "judge")}
        row["process_log_trace_ids"] = [key for key, value in process_index.items() if value["case_id"] == row["case_id"] and value["repeat"] == row["repeat"] and value["scope"] in {"review", "judge"}]
        for attempt in row["attempts"]:
            attempt["token_usage"] = attempts[attempt["trace_id"]]["token_usage"]
    token_summary = {scope: usage_totals([c for c in calls if c["scope"] == scope]) for scope in ("review", "judge", "abandoned_review")}
    token_summary["all"] = usage_totals(calls)
    token_summary["by_role"] = {role: usage_totals([c for c in calls if c["role"] == role]) for role in sorted({c["role"] for c in calls})}
    token_summary["note"] = "reasoning包含在output，缓存命中包含在input；不得再次相加。未知usage不是零，不估算费用。"
    summary = summarize(rows, manifest["planned_runs"])
    bundle = {"manifest": manifest, "summary": summary, "token_summary": token_summary, "results": rows,
              "unfinished_attempts": unfinished, "files": {"full_process": "process_logs.jsonl", "model_calls": "model_calls.jsonl", "tool_calls": "tool_calls.jsonl"}}
    dump(out / "results.json", bundle)
    dump(out / "token_summary.json", token_summary)
    dump(out / "process_log_index.json", process_index)
    dump(out / "unfinished_attempts.json", unfinished)
    for filename, data in (("results.jsonl", rows), ("model_calls.jsonl", calls), ("tool_calls.jsonl", tools), ("http_attempts.jsonl", list(attempts.values()))):
        with (out / filename).open("w", encoding="utf-8") as handle:
            for item in data:
                handle.write(json.dumps(item, ensure_ascii=False) + "\n")
    write_csv(out / "model_calls.csv", calls, ["case_id", "question", "scenario", "repeat", "scope", "role", "operation", "model", "trace_id", "call_id", "model_attempt", "status", "duration_ms", "usage_known", "input_tokens", "output_tokens", "total_tokens", "cached_input_tokens", "uncached_input_tokens", "reasoning_tokens", "retry_scheduled", "retry_delay_seconds", "error_type"])
    http_rows = [{**a, **a["token_usage"]} for a in attempts.values()]
    write_csv(out / "http_attempts.csv", http_rows, ["case_id", "question", "scenario", "repeat", "trace_id", "logical_result_saved", "http_status", "duration_ms", "model_calls", "calls_with_usage", "calls_without_usage", "input_tokens", "output_tokens", "total_tokens"])
    write_csv(out / "tool_calls.csv", tools, ["case_id", "question", "scenario", "repeat", "scope", "role", "operation", "trace_id", "call_id", "status", "duration_ms", "start_sequence", "end_sequence"])
    record_rows = [{**r, "quality_score": r["score"].get("quality_score"), "effective_score": r["score"].get("effective_score"),
                    "passed": r["score"].get("passed"), "review_tokens": r["token_usage"]["review"]["total_tokens"],
                    "judge_tokens": r["token_usage"]["judge"]["total_tokens"],
                    "unknown_usage_calls": r["token_usage"]["review"]["calls_without_usage"],
                    "summary_text": r.get("response", {}).get("summary") if isinstance(r.get("response"), dict) else None} for r in rows]
    write_csv(out / "results.csv", record_rows, ["case_id", "question", "scenario", "repeat", "http_status", "quality_score", "effective_score", "passed", "duration_ms", "api_duration_ms", "review_tokens", "judge_tokens", "unknown_usage_calls", "summary_text"])
    write_csv(out / "question_scenario_summary.csv", summary["groups"], ["question", "scenario", "runs", "passed", "mean", "stddev"])
    # 复用原报告渲染器，仅在离线产物里增添 token 列和详情，不改变运行中的接口。
    write_html(out, bundle)
    html_path = out / "report.html"
    html = html_path.read_text(encoding="utf-8")
    html = html.replace("<th>结果</th>", "<th>审核 token</th><th>裁判 token</th><th>结果</th>")
    html = html.replace("r.score.passed?'达标':'未达标'", "(r.token_usage.review.total_tokens??'未知')+(r.token_usage.review.total_is_complete?'':'*'),r.token_usage.judge.total_tokens??'未知',r.score.passed?'达标':'未达标'")
    html = html.replace("['工具、耗时与重试',r.attempts]", "['工具、耗时与重试',r.attempts],['逐次模型 token',r.model_calls]")
    html = html.replace("'traces/'", "'../traces/'")
    status = "已按用户要求停止" if manifest.get("status") == "stopped_by_user" else "批次结束" if manifest.get("finished_at") else "批次未完成"
    html = html.replace("<h1>Anyview", f"<p>状态：{status}。未完成样本不补造分数。<a href='model_calls.csv'>逐次 token CSV</a> · <a href='results.json'>完整结构化结果</a></p><p>token为供应商已报告数量；*表示仍有调用未返回usage。reasoning已包含在输出，缓存命中已包含在输入。</p><h1>Anyview")
    atomic_write(html_path, html.encode())
    return {"completed": len(rows), "unfinished_attempts": len(unfinished), "http_attempts": len(attempts),
            "model_calls": len(calls), "tool_calls": len(tools), "process_traces": len(process_index),
            "process_events": sum(v["events"] for v in process_index.values()), "token_summary": token_summary}


def main():
    """在停止测试后执行，只读取已有日志；不触发模型、检索或编译测试。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", required=True, type=Path)
    parser.add_argument("--export-dir", type=Path, help="中文分类查看目录；默认放测试数据集/待归档/<批次>/代码审核测试资料")
    args = parser.parse_args()
    result = organize(args.run_dir.resolve())
    # 同时生成中文分类目录和可携带ZIP，运行器仍使用原始固定路径。
    from tools.export_evaluation_package import export_package
    result["presentation"] = export_package(args.run_dir.resolve(), args.export_dir)
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
