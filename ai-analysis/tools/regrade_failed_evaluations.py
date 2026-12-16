"""仅重评裁判失败的已保存回答，不再次运行审核图或重评其他成功样本。"""
import argparse
import asyncio
from datetime import datetime, timezone
import json
from pathlib import Path
import sys
from uuid import uuid4

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from app.documents.storage import atomic_write
from app.evaluation.report import write_report
from app.evaluation.run import judge_response, load_cases
from app.evaluation.scoring import score_response
from app.model.deepseek import DeepSeekModel
from app.observability.review_trace import safe_value
from app.settings import get_settings


async def execute(root):
    """使用与原评测相同的评分器；新旧裁判均保留，失败重评不能伪装为成功。"""
    settings = get_settings()
    model = DeepSeekModel(settings)
    manifest = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
    cases = {case["id"]: case for case in load_cases(root / "dataset.jsonl")}
    rows, retried = [], 0
    for path in sorted((root / "records").glob("*.json")):
        row = json.loads(path.read_text(encoding="utf-8"))
        if row["http_status"] == 200 and row["score"].get("method") == "judge-failed":
            row.setdefault("score_history", []).append({"score": row["score"], "judge_error": row.get("judge_error"),
                                                       "regraded_at": datetime.now(timezone.utc).isoformat()})
            try:
                judgment = await judge_response(model, cases[row["case_id"]], row["response"],
                                                row["trace_summary"]["complete"], root, "jg_" + uuid4().hex[:16], settings)
                row["score"] = score_response(cases[row["case_id"]], 200, row["response"],
                                              row["trace_summary"]["complete"], judgment)
                row["judgment"], row["judge_error"] = judgment, None
            except Exception as error:
                row["judge_error"] = {"type": type(error).__name__, "message": str(error)}
                # 保留原 judge-failed 分数，仍是 null/0，不使用规则分冒充语义分。
            atomic_write(path, json.dumps(safe_value(row, (settings.deepseek_api_key, settings.internal_token)),
                                         ensure_ascii=False, indent=2).encode())
            retried += 1
            print(row["case_id"], row["repeat"], row["score"].get("quality_score"), flush=True)
        rows.append(row)
    manifest.setdefault("failed_judge_regrading_history", []).append({"at": datetime.now(timezone.utc).isoformat(),
                                                                      "retried": retried, "model": settings.deepseek_model})
    atomic_write(root / "manifest.json", json.dumps(manifest, ensure_ascii=False, indent=2).encode())
    write_report(root, manifest, rows)


def main():
    """本工具会调用实际模型，应在余额恢复且整批评测停止写入时执行。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", type=Path, required=True)
    args = parser.parse_args()
    asyncio.run(execute(args.run_dir.resolve()))


if __name__ == "__main__":
    main()
