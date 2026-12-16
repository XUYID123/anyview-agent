"""核验工具测试：有效批次应通过，缺测、版本错误和被篡改载荷必须失败。"""
from hashlib import sha256
import importlib.util
import json
from pathlib import Path

from app.observability.review_trace import TraceRecorder, span, trace_session


# 复用实际离线工具，不启动 API 或读取任何项目业务数据库。
spec = importlib.util.spec_from_file_location("evaluation_audit", Path(__file__).parents[1] / "tools/audit_evaluation.py")
audit_module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(audit_module)


def test_audit_valid_batch_and_detect_version_or_missing(tmp_path):
    """一个完整合成记录与两组破坏性变体，验证核验不会无条件报告成功。"""
    request = {"source_path": "a.py", "code": "print(1)"}
    cases = [{"id": "sample", "request": request}]
    versions = {"adaptive": "v1", "corrective": "v2", "self": "v3"}
    manifest = {"run_id": "test", "repetitions": 1, "finished_at": "test",
                "knowledge_versions": versions,
                "dataset_sha256": sha256(json.dumps(cases, ensure_ascii=False, sort_keys=True).encode()).hexdigest()}
    (tmp_path / "manifest.json").write_text(json.dumps(manifest), encoding="utf-8")
    (tmp_path / "dataset.jsonl").write_text(json.dumps(cases[0]) + "\n", encoding="utf-8")
    (tmp_path / "records").mkdir()
    (tmp_path / "judge_traces").mkdir()
    recorder = TraceRecorder(tmp_path / "traces", "ev_sample")
    with trace_session(recorder), span("request", "POST") as complete:
        complete({"status": 200})
    row = {"case_id": "sample", "repeat": 1, "request": request, "http_status": 200,
           "attempts": [{"trace_id": "ev_sample"}],
           "response": {"thread_id": "ev_sample", "review_id": "ev_sample",
                        "code_version": audit_module.source_version(request), "knowledge_versions": versions}}
    path = tmp_path / "records/sample-r1.json"
    path.write_text(json.dumps(row), encoding="utf-8")
    assert audit_module.audit(tmp_path)["complete"]
    row["response"]["code_version"] = "invalid"
    path.write_text(json.dumps(row), encoding="utf-8")
    assert any("源码版本" in e for e in audit_module.audit(tmp_path)["errors"])
    path.unlink()
    assert audit_module.audit(tmp_path)["missing"] == [("sample", 1)]


def test_audit_rejects_blob_tampering(tmp_path):
    """大载荷保存后若正文被改动，SHA 校验应识别，而非继续按旧上下文评分。"""
    recorder = TraceRecorder(tmp_path, "ev_blob")
    with trace_session(recorder), span("request", "POST", {"body": "文本" * 20000}):
        pass
    directory = tmp_path / "ev_blob"
    blob = next((directory / "blobs").glob("*.json"))
    blob.write_text("{}", encoding="utf-8")
    result = audit_module.check_trace(directory, require_request=True)
    assert any("hash mismatch" in error for error in result["errors"])
