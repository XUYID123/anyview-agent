"""把既有评测导出为中文分类目录；仅整理文件，不运行测试或调用模型。"""
import argparse
import csv
from datetime import datetime, timedelta, timezone
from hashlib import sha256
from html import escape
from html.parser import HTMLParser
import json
from pathlib import Path
import shutil
from urllib.parse import quote, unquote
import zipfile

SERVICE_ROOT = Path(__file__).resolve().parents[1]
# 原项目按background/backend/ai-analysis定位；单独部署服务时使用服务目录。
WORKSPACE_ROOT = (SERVICE_ROOT.parents[2] if SERVICE_ROOT.parent.name == "backend"
                  and SERVICE_ROOT.parent.parent.name == "background" else SERVICE_ROOT)

# 编号表达阅读顺序；文件名表达内容，不把易变化的记录数写入固定文件名。
FOLDERS = {
    "01_测试输入": "测试前准备的题目、场景与标准标签；不是模型回答。",
    "02_测试结果": "每次测试的请求、最终回答、评分和中断状态。",
    "03_评测报告": "供人阅读的结论、可筛选页面、评分标准和本批配置。",
    "04_调用与Token": "逐次模型、HTTP和工具调用；含耗时、错误、重试与token。",
    "05_过程日志": "完整可观察过程与原始日志；用于追溯上下文和核对载荷。",
    "06_校验与回执": "导出校验、来源哈希及已有验证回执；不是新的审核成绩。",
    "07_代码与配置": "新批次测试前冻结的本地源码、配置与依赖；旧批次缺失时明确标注。",
}

# 原文件与中文文件的映射保留在清单中，程序读取路径不需要改名。
EXPORTS = {
    "organized/results.json": ("02_测试结果/完整测试结果.json", "一次读取全部完成结果、统计和token；含原始请求及最终回答。"),
    "organized/results.jsonl": ("02_测试结果/逐条测试结果.jsonl", "每行一条逻辑结果，适合程序逐行读取。"),
    "organized/results.csv": ("02_测试结果/测试结果明细.csv", "用Excel筛选场景、评分、耗时和审核/裁判token。"),
    "organized/question_scenario_summary.csv": ("02_测试结果/题目场景汇总.csv", "按题目和场景汇总重复次数、达标数量、均分和波动。"),
    "organized/unfinished_attempts.json": ("02_测试结果/未完成请求.json", "中断请求，区分客户端响应与服务端终态，不补造分数。"),
    "organized/report.html": ("03_评测报告/可视化报告.html", "可筛选结果并展开回答、评分理由和逐次token。"),
    "organized/assessment.json": ("03_评测报告/评分与人工抽查.json", "评分权重、人工抽查证据和改进建议。"),
    "manifest.json": ("03_评测报告/批次运行信息.json", "本批参数、模型、代码/数据哈希、知识版本、计划及停止状态。"),
    "summary.json": ("03_评测报告/批次指标汇总.json", "质量、有效分、稳定性、错误与工具统计。"),
    "organized/model_calls.csv": ("04_调用与Token/模型调用明细.csv", "每行一次模型尝试，包含输入、输出、缓存、reasoning和错误。"),
    "organized/model_calls.jsonl": ("04_调用与Token/模型调用明细.jsonl", "模型调用完整结构，包含参数、角色、父子span、重试与usage。"),
    "organized/http_attempts.csv": ("04_调用与Token/HTTP请求明细.csv", "每次接口请求，包含重试和中断；不等于逻辑测试次数。"),
    "organized/http_attempts.jsonl": ("04_调用与Token/HTTP请求明细.jsonl", "每次实际请求与响应、耗时、错误和模型消耗。"),
    "organized/tool_calls.csv": ("04_调用与Token/工具调用明细.csv", "检索、向量化、重排、来源校验的次数与耗时。"),
    "organized/tool_calls.jsonl": ("04_调用与Token/工具调用明细.jsonl", "保留每次工具的完整参数和返回结果。"),
    "organized/token_summary.json": ("04_调用与Token/Token统计汇总.json", "审核、裁判、中断请求和各角色的已报告消耗。"),
    "organized/process_logs.jsonl": ("05_过程日志/完整过程日志.jsonl", "每行一份trace，内含完整事件数组；大载荷已展开。"),
    "organized/process_log_index.json": ("05_过程日志/日志定位索引.json", "按trace_id定位统一日志行号和本目录原始文件。"),
    "organized/export_validation.json": ("06_校验与回执/导出一致性检查.json", "行数、token算术和配置密钥脱敏的已有检查。"),
    "integrity_audit.json": ("06_校验与回执/原始日志核验.json", "次数、版本、span闭合与载荷SHA校验；部分批次会标记缺测。"),
    "dataset.jsonl": ("01_测试输入/本批次测试计划.jsonl", "本批冻结的测试场景及标签，不是已完成次数。"),
}


def fs_path(path):
    """支持Windows深层哈希载荷路径；JSON里的相对路径仍使用普通路径。"""
    path = Path(path).resolve()
    value = str(path)
    if value.startswith("\\\\?\\") or sys_platform() != "win32":
        return path
    return Path("\\\\?\\UNC\\" + value[2:] if value.startswith("\\\\") else "\\\\?\\" + value)


def sys_platform():
    """将平台判断集中到一个小函数，避免给非Windows路径添加扩展前缀。"""
    import sys
    return sys.platform


def validate_export(target, inventory):
    """离线核对复制哈希、CSV条数和相对链接，不重新执行任何测试。"""
    class Links(HTMLParser):
        def __init__(self):
            super().__init__()
            self.links = []

        def handle_starttag(self, tag, attrs):
            if tag == "a":
                self.links.extend(value for key, value in attrs if key == "href")

    bad_hashes, missing_links, changed = [], [], []
    for item in inventory["files"]:
        if sha256(fs_path(target / item["destination"]).read_bytes()).hexdigest() != item["destination_sha256"]:
            bad_hashes.append(item["destination"])
        if not item["contents_identical"]:
            changed.append(item["destination"])
    for relative in ("目录导航.html", "03_评测报告/可视化报告.html"):
        page = target / relative
        parser = Links()
        parser.feed(page.read_text(encoding="utf-8"))
        for link in parser.links:
            if not link.startswith(("http:", "https:", "#")) and not fs_path(page.parent / unquote(link)).exists():
                missing_links.append(link)
    log_index = json.loads((target / "05_过程日志/日志定位索引.json").read_text(encoding="utf-8"))
    missing_traces = [key for key, item in log_index.items() if not fs_path(target / "05_过程日志" / item["original_log"]).exists()]
    counts = {}
    for name, relative in {"results": "02_测试结果/测试结果明细.csv", "model_calls": "04_调用与Token/模型调用明细.csv",
                           "http_requests": "04_调用与Token/HTTP请求明细.csv", "tools": "04_调用与Token/工具调用明细.csv"}.items():
        # 回答摘要可能含换行，使用CSV解析器，而不是把物理行数当记录数。
        with (target / relative).open(encoding="utf-8-sig", newline="") as handle:
            counts[name] = len(list(csv.DictReader(handle)))
    data = json.loads((target / "02_测试结果/完整测试结果.json").read_text(encoding="utf-8"))
    missing_attempts = [attempt["trace_id"] for row in data["results"] for attempt in row["attempts"]
                        if not fs_path(target / "05_过程日志/原始日志/审核请求" / attempt["trace_id"] / "events.jsonl").exists()]
    result = {"kind": "offline_file_layout_validation", "new_tests": 0, "new_model_requests": 0,
              "copied_source_files": len(inventory["files"]), "changed_presentation_files": changed,
              "bad_hash_files": bad_hashes, "missing_html_links": missing_links,
              "missing_trace_index_links": missing_traces, "missing_record_trace_links": missing_attempts,
              "counts": counts, "valid": not (bad_hashes or missing_links or missing_traces or missing_attempts)}
    (target / "06_校验与回执/目录与链接检查.json").write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    if not result["valid"]:
        raise ValueError("分类导出的哈希或链接核对失败，请查看目录与链接检查.json")
    return result


def export_package(run_dir, destination=None):
    """复制原始证据并改进展示名称；原始运行目录和固定脚本路径继续保留。"""
    root = Path(run_dir).resolve()
    manifest = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
    organized = root / "organized"
    if not (organized / "results.json").exists():
        raise ValueError("请先运行 organize_evaluation.py 生成 organized 结果")
    bundle = json.loads((organized / "results.json").read_text(encoding="utf-8"))
    local_date = datetime.fromisoformat(manifest["created_at"]).astimezone(timezone(timedelta(hours=8))).strftime("%Y-%m-%d")
    # 新导出统一进入测试数据集；待归档区可重新生成，已命名的历史批次由用户单独保存。
    target = Path(destination).resolve() if destination else WORKSPACE_ROOT / "测试数据集" / "待归档" / root.name / "代码审核测试资料" / f"{local_date}_代码审核_{root.name.rsplit('-', 1)[-1]}"
    # 展示目录必须与原始记录分开，防止覆盖原件或递归复制。
    if target == root or target.is_relative_to(root):
        raise ValueError("中文查看目录不能位于原始批次内部")
    if target.exists() and any(target.iterdir()):
        marker = target / "06_校验与回执/文件来源与哈希.json"
        if not marker.is_file():
            raise ValueError("目标必须为空，或是此前导出的中文查看目录，避免混入无关文件")
        previous = json.loads(marker.read_text(encoding="utf-8"))
        if Path(previous["original_run"]).resolve() != root:
            raise ValueError("目标目录属于另一批次，请使用独立目录")
    target.mkdir(parents=True, exist_ok=True)
    entries, descriptions = [], {key: [] for key in FOLDERS}

    def copy(source, relative, purpose):
        """保留来源和两侧SHA，变更链接的展示文件会在最后重新计算目标SHA。"""
        source = Path(source)
        if not fs_path(source).is_file():
            return False
        dest = target / relative
        fs_path(dest).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(fs_path(source), fs_path(dest))
        entries.append({"source": str(source.resolve()), "destination": relative, "purpose": purpose,
                        "source_sha256": sha256(fs_path(source).read_bytes()).hexdigest()})
        category = relative.split("/")[0]
        if category in descriptions and "/原始日志/" not in relative:
            descriptions[category].append((relative[len(category) + 1:], purpose))
        return True

    for old, (new, purpose) in EXPORTS.items():
        copy(root / old, new, purpose)
    # 只导出运行器测试前实际保存的代码，绝不拿当前源码补成历史测试源码。
    baseline = root / "code_baseline"
    if (baseline / "baseline.json").exists():
        for source in baseline.rglob("*"):
            if source.is_file():
                relative = source.relative_to(baseline).as_posix()
                copy(source, "07_代码与配置/" + relative, "测试前冻结的本地源码或非敏感配置；逐文件SHA见baseline.json。")
    for old, new, purpose in (
        ("dataset.jsonl", "审核场景.jsonl", "全部60个审核场景及标准标签，供后续评测使用。"),
        ("contracts.jsonl", "接口校验场景.jsonl", "6个非法入参场景，预期HTTP422。"),
        ("manifest.json", "数据集版本信息.json", "数据集版本、题目数量及默认重复次数。"),
        ("README.md", "场景编写说明.md", "入参/标准标签结构、场景定义与扩充规则。"),
    ):
        copy(SERVICE_ROOT / "evals/code_review" / old, "01_测试输入/" + new, purpose)
    copy(WORKSPACE_ROOT / "代码审核自动化评估阶段报告.md", "03_评测报告/阶段评测报告.md", "本阶段结论、样例证据、失败及局限。")
    copy(WORKSPACE_ROOT / "代码审核自动化评估体系使用说明.md", "03_评测报告/评估体系使用说明.md", "运行、评分、日志、断点恢复和离线整理说明。")

    unfinished = {item["trace_id"] for item in bundle.get("unfinished_attempts", [])}
    raw_map, raw_counts = {}, {"审核请求": 0, "评分裁判": 0, "中断请求": 0}
    for folder in ("traces", "judge_traces", "orphan_traces"):
        source_folder = root / folder
        if not source_folder.exists():
            continue
        for directory in source_folder.iterdir():
            if not directory.is_dir():
                continue
            kind = "评分裁判" if folder == "judge_traces" else "中断请求" if directory.name in unfinished else "审核请求"
            prefix = f"05_过程日志/原始日志/{kind}/{directory.name}"
            raw_map[f"{folder}/{directory.name}/events.jsonl"] = prefix + "/events.jsonl"
            raw_counts[kind] += 1
            for source in fs_path(directory).rglob("*"):
                if source.is_file():
                    copy(source, prefix + "/" + source.relative_to(fs_path(directory)).as_posix(), "原始事件或完整载荷；文件名/正文不修改，以保持哈希与引用。")

    # 改展示文件的相对链接，浏览页面和统一日志索引可在新目录及解压后使用。
    index_file = target / "05_过程日志/日志定位索引.json"
    index = json.loads(index_file.read_text(encoding="utf-8"))
    for item in index.values():
        if item.get("original_log") in raw_map:
            item["original_log"] = raw_map[item["original_log"]].removeprefix("05_过程日志/")
    index_file.write_text(json.dumps(index, ensure_ascii=False, indent=2), encoding="utf-8")
    results_file = target / "02_测试结果/完整测试结果.json"
    data = json.loads(results_file.read_text(encoding="utf-8"))
    data["files"] = {"full_process": "../05_过程日志/完整过程日志.jsonl", "model_calls": "../04_调用与Token/模型调用明细.jsonl", "tool_calls": "../04_调用与Token/工具调用明细.jsonl"}
    results_file.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    page = target / "03_评测报告/可视化报告.html"
    html = page.read_text(encoding="utf-8").replace("'../traces/'", "'../05_过程日志/原始日志/审核请求/'")
    html = html.replace("href='model_calls.csv'", "href='../04_调用与Token/模型调用明细.csv'")
    html = html.replace("href='results.json'", "href='../02_测试结果/完整测试结果.json'")
    page.write_text(html, encoding="utf-8")

    # 只收集已有回执，不执行编译/单测；临时目录不存在时从先前归档读取回执。
    receipt_names = {"evaluation-complete-regression.xml": "完整回归验证.xml", "evaluation-oracles.xml": "Python夹具验证.xml", "compiled-oracles.xml": "Java与Cpp夹具验证.xml", "evaluation-recovery.xml": "恢复与核验工具验证.xml"}
    old_archive = root / "evaluation_delivery.zip"
    for old, new in receipt_names.items():
        if copy(SERVICE_ROOT / ".qa" / old, "06_校验与回执/" + new, "已有自动化验证的JUnit回执；不是本次重新测试。"):
            continue
        if old_archive.exists():
            with zipfile.ZipFile(old_archive) as archive:
                member = "verification/" + old
                if member in archive.namelist():
                    dest = target / "06_校验与回执" / new
                    dest.write_bytes(archive.read(member))
                    descriptions["06_校验与回执"].append((new, "从此前交付包读取的已有JUnit验证回执。"))

    descriptions["06_校验与回执"].append(("文件来源与哈希.json", "列出原文件、中文文件名、两侧SHA及是否只调整展示链接。"))
    for folder, description in FOLDERS.items():
        directory = target / folder
        directory.mkdir(exist_ok=True)
        content = [f"# {folder}", "", description, "", "| 文件 | 用途 |", "|---|---|"]
        content.extend(f"| [{name}]({quote(name)}) | {purpose} |" for name, purpose in descriptions[folder])
        if folder == "05_过程日志":
            content.extend(["", f"原始日志分为审核请求{raw_counts['审核请求']}份、评分裁判{raw_counts['评分裁判']}份、中断请求{raw_counts['中断请求']}份。",
                            "每个trace目录的events.jsonl是按时间记录的事件；blobs是事件引用的大载荷。SHA文件名和trace编号用于核对，不改名。统一日志已展开载荷，通常先读统一日志即可。"])
        if folder == "04_调用与Token":
            content.extend(["", "CSV适合Excel查看，JSONL每行保存一个完整对象。未知usage为空，不等于0。缓存属于输入，reasoning属于输出；两个子项不再次加到总token。"])
        if folder == "06_校验与回执":
            content.extend(["", "原始日志核验标记的112条缺测与批次未结束是本阶段状态，不代表导出载荷损坏。XML是已有单元/夹具测试回执，不是新增真实模型评测。"])
            content.append("目录与链接检查.json记录分类后的页面链接、日志定位与文件哈希核对，不会发起新的测试。")
        if folder == "07_代码与配置":
            content.append("该基线来自评估机本地工作区；需确认API已用相同代码与配置重启。")
            if not (baseline / "baseline.json").exists():
                content.append("本历史批次没有测试前完整源码快照，仅manifest总指纹；这里不补造当时源码。")
        (directory / "README.md").write_text("\n".join(content) + "\n", encoding="utf-8")

    summary = bundle["summary"]
    readme = ["# 代码审核测试资料：从这里开始", "", f"对应原始批次：`{root.name}`。这是中文分类查看版，程序原始记录仍在 `{root}`。",
              "", f"当前批次状态：`{manifest.get('status', 'finished' if manifest.get('finished_at') else 'partial')}`；{summary['completed']}/{summary['planned']}条结果，另{len(unfinished)}条中断请求；未完成{summary['missing']}条。原始目录和本目录是同一批数据，不重复计数。",
              "", "先打开 [目录导航.html](目录导航.html)；查看结论打开 [可视化报告](03_评测报告/可视化报告.html)。",
              "", "| 目录 | 作用 |", "|---|---|"]
    readme.extend(f"| [{folder}]({folder}/README.md) | {purpose} |" for folder, purpose in FOLDERS.items())
    readme.extend(["", "文件名规则：目录编号表示阅读顺序；中文文件名说明用途；日期按北京时间。CSV给人筛选、JSON给程序整批读取、JSONL逐行读取、HTML浏览、MD说明、XML保存验证回执。",
                   "", "关联规则：case_id对应测试场景，repeat是同一场景第几次测试，trace_id对应一次HTTP尝试或评分过程，call_id/span_id对应其中一次模型或工具调用。",
                   "", "原文件名示例：q02-incorrect-2-r1.json表示第2题、第2个错误变体、第1次测试；末尾a2表示第2次HTTP尝试。normal是正常，incorrect是错误，boundary是边界，exception是异常。",
                   "", "原始运行批次：180110Z-3abc6fdb是2次预跑/重新评分；181643Z-bc65313c是主批次；185316Z-f84e646e是18次接口校验补充批次，已合并进主批次，不能再次加总。",
                   "", "本目录用于阅读、分享和备份。继续自动评测仍使用服务data/evaluation_runs里的原始批次；evals是题目，tests是自动化测试代码，.qa是运行这些代码的临时产物。"])
    (target / "README.md").write_text("\n".join(readme) + "\n", encoding="utf-8")
    cards = "".join(f"<section><h2>{escape(folder)}</h2><p>{escape(purpose)}</p><ul>" + "".join(f"<li><a href='{quote(folder + '/' + name)}'>{escape(name)}</a> — {escape(description)}</li>" for name, description in descriptions[folder]) + "</ul></section>" for folder, purpose in FOLDERS.items())
    (target / "目录导航.html").write_text(f"<!doctype html><html lang='zh'><meta charset='utf-8'><title>测试资料目录导航</title><style>body{{font:16px system-ui;color:#233044;background:#f4f6fa;max-width:1050px;margin:40px auto;padding:20px}}section{{background:white;border-radius:12px;padding:22px;margin:18px 0}}li{{margin:12px 0;overflow-wrap:anywhere}}a{{color:#1754a7}}h1{{font-size:28px}}</style><h1>代码审核测试资料</h1><p>已停止；{summary['completed']}条结果 / {summary['planned']}条计划。目录编号表示阅读顺序。</p><p><a href='03_评测报告/可视化报告.html'>先看测试结果与回答</a> · <a href='04_调用与Token/模型调用明细.csv'>查看每次模型token</a></p>{cards}</html>", encoding="utf-8")

    for entry in entries:
        dest = target / entry["destination"]
        entry["destination_sha256"] = sha256(fs_path(dest).read_bytes()).hexdigest()
        entry["contents_identical"] = entry["source_sha256"] == entry["destination_sha256"]
    inventory = {"original_run": str(root), "presentation_directory": str(target), "raw_trace_counts": raw_counts,
                 "note": "原始数据复制不修改；仅展示页面、日志索引及结果files引用改为新相对路径。", "files": entries}
    (target / "06_校验与回执/文件来源与哈希.json").write_text(json.dumps(inventory, ensure_ascii=False, indent=2), encoding="utf-8")
    verification = validate_export(target, inventory)
    archive_path = target.with_suffix(".zip")
    with zipfile.ZipFile(archive_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
        for path in fs_path(target).rglob("*"):
            if path.is_file():
                archive.write(path, target.name + "/" + path.relative_to(fs_path(target)).as_posix())
    return {"directory": str(target), "archive": str(archive_path), "source_files": len(entries), "raw_trace_counts": raw_counts,
            "verification": verification}


def main():
    """指定原始批次即可重建中文分类副本，不启动任何测试。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", required=True, type=Path)
    parser.add_argument("--export-dir", type=Path)
    args = parser.parse_args()
    print(json.dumps(export_package(args.run_dir, args.export_dir), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
