"""固定小样本检索评估；衡量来源命中，不代表代码分析正确率。"""
# 检索评估入口：读取固定样例，统计目标来源是否进入 Top-3，保存逐条耗时与命中报告。

import asyncio
import json
from pathlib import Path
from time import perf_counter

from app.knowledge.factory import create_knowledge_service
from app.settings import get_settings


# 逐条执行固定检索案例，计算来源 Hit@3 和耗时，写 JSON 报告；不评判代码诊断正确性。
async def main() -> None:
    root = Path(__file__).resolve().parents[2]
    cases = json.loads((root / "evals" / "retrieval.json").read_text(encoding="utf-8"))
    service = create_knowledge_service(get_settings())
    details = []
    # 每条案例包含 query、language 和期望来源；计时包括本次实际检索，首轮可能含模型加载。
    for case in cases:
        start = perf_counter()
        matches = await service.search(case["query"], case["language"], top_k=3)
        sources = [item.source for item in matches]
        details.append({
            **case, "hit": case["source"] in sources, "retrieved_sources": sources,
            "elapsed_ms": round((perf_counter() - start) * 1000, 2),
        })
    # 统计的是来源进入 Top-3 的比例，不是诊断正确率，也不是并发压测。
    report = {
        "case_count": len(cases), "hit_at_3": sum(item["hit"] for item in details) / len(cases),
        "scope": "bundled small-sample retrieval only; not generation accuracy or load testing",
        "details": details,
    }
    # 报告也固定在服务目录，避免启动目录改变造成结果分散。
    output = root / "data" / "retrieval-evaluation.json"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({"case_count": len(cases), "hits": sum(item["hit"] for item in details), "report": str(output)}))


# 仅作为模块直接运行时启动评估，导入文件不会自动调用模型。
if __name__ == "__main__":
    asyncio.run(main())
