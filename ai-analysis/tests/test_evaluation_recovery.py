"""失败重跑数据整理测试：历史不可丢失，重复 finalize 不得重复累计。"""
import importlib.util
import json
from pathlib import Path


spec = importlib.util.spec_from_file_location("evaluation_recovery", Path(__file__).parents[1] / "tools/recover_evaluation.py")
recovery = importlib.util.module_from_spec(spec)
spec.loader.exec_module(recovery)


def test_failed_http_recovery_preserves_history_and_is_idempotent(tmp_path):
    """先归档失败，再模拟成功续跑；失败记录、尝试与耗时应完整合并。"""
    manifest = {"run_id": "test", "mode": "live-http", "dataset_version": "test", "planned_runs": 1}
    (tmp_path / "records").mkdir()
    recovery.save_json(tmp_path / "manifest.json", manifest)
    row = {"case_id": "case", "question": 1, "title": "case", "scenario": "incorrect", "repeat": 1,
           "expected_http_status": 200, "expected_issue_count": 1, "http_status": 502, "request": {"code": "code"},
           "response": {"detail": "provider failed"}, "attempts": [{"trace_id": "old", "duration_ms": 4}],
           "duration_ms": 5, "api_duration_ms": 4, "error_type": "HTTP_502",
           "score": {"method": "http-failed", "quality_score": None, "effective_score": 0, "passed": False},
           "trace_summary": {"complete": True, "tool_calls": {"knowledge.search": 1}, "token_usage": {"total_tokens": 10},
                             "model_attempts": 1, "model_retries": 0}}
    path = tmp_path / "records/case-r1.json"
    recovery.save_json(path, row)
    assert recovery.prepare(tmp_path)["prepared"] == 1
    assert not path.exists()
    # 模拟归档索引已提交、原件槽位未移除时崩溃；重试仍只保留一份历史。
    recovery.save_json(path, row)
    assert recovery.prepare(tmp_path)["prepared"] == 0
    assert not path.exists()
    row.update(http_status=200, error_type=None, response={"diagnoses": []}, attempts=[{"trace_id": "new", "duration_ms": 8}],
               duration_ms=9, api_duration_ms=8)
    recovery.save_json(path, row)
    assert recovery.finalize(tmp_path)["attached"] == 1
    result = recovery.read_json(path)
    assert [attempt["trace_id"] for attempt in result["attempts"]] == ["old", "new"]
    assert result["api_duration_ms"] == 12 and result["duration_ms"] == 14
    assert result["trace_summary"]["token_usage"]["total_tokens"] == 20
    assert result["score_history"][0]["http_status"] == 502
    assert recovery.finalize(tmp_path)["attached"] == 0
    assert recovery.read_json(path) == result
