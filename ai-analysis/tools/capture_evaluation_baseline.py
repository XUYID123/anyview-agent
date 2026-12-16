"""离线保存、核验和比较评测代码基线，不启动测试或调用大模型。"""

import argparse
import json
from pathlib import Path
import sys

# 直接执行 tools 下的脚本也能导入当前服务，路径不依赖终端启动位置。
SERVICE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SERVICE_ROOT))
from app.evaluation.baseline import capture_baseline, compare_baselines, safe_configuration, verify_baseline
from app.settings import get_settings


def main():
    """capture 创建不可覆盖的快照，verify 校验，compare 输出结构化变化表。"""
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    capture = commands.add_parser("capture")
    capture.add_argument("--output", type=Path, required=True)
    capture.add_argument("--purpose", default="local_before_evaluation")
    verify = commands.add_parser("verify")
    verify.add_argument("--snapshot", type=Path, required=True)
    compare = commands.add_parser("compare")
    compare.add_argument("--before", type=Path, required=True)
    compare.add_argument("--after", type=Path, required=True)
    compare.add_argument("--output", type=Path)
    args = parser.parse_args()
    if args.command == "capture":
        data = capture_baseline(SERVICE_ROOT, args.output, safe_configuration(get_settings()), args.purpose)
        result = {"directory": str(args.output.resolve()), "source_sha256": data["application_source_sha256"],
                  "verification": verify_baseline(args.output)}
    elif args.command == "verify":
        result = verify_baseline(args.snapshot)
        if not result["valid"]:
            raise ValueError("基线文件损坏或已被修改")
    else:
        result = compare_baselines(args.before, args.after)
        if args.output:
            args.output.parent.mkdir(parents=True, exist_ok=True)
            if args.output.exists():
                raise ValueError("差异报告已经存在，请另选文件名以保留历史")
            args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
