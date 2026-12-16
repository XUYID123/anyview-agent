"""获取官方资料，制作可追溯阅读包，再通过正式 HTTP 入库接口上传。

只导入事先选定的公开资料；下载正文始终当作数据，不执行其中代码或命令。
运行记录逐份刷盘，再次运行复用已登记任务，避免重复导入。
"""
import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from hashlib import sha256
import json
from pathlib import Path
import re
import sys
import time
from urllib.parse import urljoin

import httpx
from bs4 import BeautifulSoup, NavigableString, Tag

# 直接执行 tools 脚本时，也从固定服务目录加载配置，不依赖终端启动目录。
SERVICE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SERVICE_ROOT))
from app.settings import get_settings
from app.documents.storage import atomic_write

PACK_ROOT = SERVICE_ROOT / "data" / "source_imports" / "code-review-2026-10-10"
PLAN_PATH = SERVICE_ROOT / "evals" / "review_knowledge_sources.json"


def read_json(path: Path, default):
    """仅首次运行创建空记录；已存在文件损坏时明确失败，不能丢失上传登记。"""
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default


def save_manifest(data: dict) -> None:
    """每次下载/提交/完成都原子保存，进程中断后可以继续跟踪同一任务。"""
    atomic_write(PACK_ROOT / "manifest.json", json.dumps(data, ensure_ascii=False, indent=2).encode("utf-8"))


def fetch_source(item: dict) -> tuple[str, dict]:
    """下载固定清单内的官方来源，最多 3 MB；已有快照复用，保持阅读包稳定。"""
    target = PACK_ROOT / "downloads" / item["filename"]
    if target.exists():
        content = target.read_bytes()
        retrieved = datetime.fromtimestamp(target.stat().st_mtime, timezone.utc).isoformat()
    else:
        with httpx.Client(timeout=45, follow_redirects=True) as client:
            response = client.get(item["url"])
            response.raise_for_status()
            content = response.content
        if not content or len(content) > 3_000_000:
            raise ValueError("official source is empty or exceeds 3 MB")
        atomic_write(target, content)
        retrieved = datetime.now(timezone.utc).isoformat()
    return item["id"], {**item, "local_path": str(target), "sha256": sha256(content).hexdigest(),
                        "retrieved_at": retrieved, "bytes": len(content)}


def inline(node, base_url: str) -> str:
    """保留内联代码和来源链接；不执行 HTML 中的脚本或读取外部图片。"""
    if isinstance(node, NavigableString):
        return str(node)
    if not isinstance(node, Tag) or node.name in {"script", "style", "nav", "form"}:
        return ""
    text = "".join(inline(child, base_url) for child in node.children)
    if node.name == "code":
        return "`" + text.strip() + "`"
    if node.name == "a" and node.get("href"):
        return f"[{text}]({urljoin(base_url, node['href'])})"
    if node.name == "br":
        return "\n"
    return text


def html_block(node, base_url: str) -> str:
    """将精选章节转换为 Markdown，保留标题、代码、列表与定义项。"""
    if isinstance(node, NavigableString):
        return str(node)
    if not isinstance(node, Tag):
        return ""
    if node.name == "pre":
        return "\n```python\n" + node.get_text().strip() + "\n```\n"
    if re.fullmatch(r"h[1-6]", node.name):
        return "\n" + "#" * int(node.name[1]) + " " + inline(node, base_url).strip() + "\n"
    if node.name in {"p", "dt", "dd"}:
        return "\n" + inline(node, base_url).strip() + "\n"
    if node.name == "li":
        return "\n- " + inline(node, base_url).strip() + "\n"
    return "".join(html_block(child, base_url) for child in node.children)


def select_python(source: dict, selection: list[str]) -> str:
    """只选指定官方章节，移除站点导航及无关子章，防止整站内容污染检索。"""
    soup = BeautifulSoup(Path(source["local_path"]).read_bytes(), "html.parser")
    for node in soup.select(".headerlink, script, style, nav, form"):
        node.decompose()
    blocks = []
    for selector in selection:
        node = soup.select_one(selector)
        if node is None:
            raise ValueError(f"Python source section missing: {selector}")
        # methods-only 表示只保留 list 方法说明，栈/队列按独立选择加入。
        clone = BeautifulSoup(str(node), "html.parser")
        if selector == "#more-on-lists":
            for child in clone.select("section section"):
                child.decompose()
        blocks.append(html_block(clone, source["url"]))
    return "\n\n".join(blocks)


def select_markdown(source: dict, headings: list[str]) -> str:
    """按准确标题选择 Markdown 章节，识别代码围栏，避免把代码注释当成标题。"""
    text = Path(source["local_path"]).read_text(encoding="utf-8-sig")
    positions, fence = [], None
    lines = text.splitlines(keepends=True)
    for index, line in enumerate(lines):
        stripped = line.lstrip()
        marker = re.match(r"(`{3,}|~{3,})", stripped)
        if marker:
            character = marker.group(1)[0]
            fence = None if fence == character else character if fence is None else fence
            continue
        match = re.match(r"^(#{1,6})\s+(.+)", line) if fence is None else None
        if match:
            title = re.sub(r"<[^>]+>", "", match.group(2)).strip()
            positions.append((index, len(match.group(1)), title))
    output = []
    for wanted in headings:
        found = next((item for item in positions if item[2].startswith(wanted)), None)
        if found is None:
            raise ValueError(f"official Markdown section missing: {wanted}")
        start, level, _ = found
        end = next((index for index, other_level, _ in positions if index > start and other_level <= level), len(lines))
        output.append("".join(lines[start:end]))
    selected = "\n\n".join(output) if headings else text
    # 选摘后，未收录章节与相对文件链接应回到官方网页，避免指向本地不存在的章节。
    base_url = source.get("reference_url", source["url"])
    def resolve_link(match):
        target = match.group(1)
        if target.startswith(("https://", "http://", "mailto:")):
            return match.group(0)
        if "google.github.io" in base_url:
            target = re.sub(r"\.md(?=#|$)", ".html", target)
        return "](" + urljoin(base_url, target) + ")"
    return re.sub(r"\]\(([^\s)]+)\)", resolve_link, selected)


def prepare_document(spec: dict, sources: dict) -> bytes:
    """官方选摘、中文导读、项目编写案例明确分开，不把原创案例标成官方案例。"""
    header = f"# {spec['title']}\n\n"
    header += spec["intro"].strip() + "\n\n"
    header += "## 来源与适用范围\n\n"
    for key in spec["sources"]:
        source = sources[key]
        header += f"- 官方来源：[{source['name']}]({source.get('reference_url', source['url'])})；版本/范围：{source['version']}；原件 SHA-256：{source['sha256']}。\n"
    header += f"- 阅读包整理日期：2026-10-10。内容类型：{spec['kind']}。\n"
    body = spec.get("body", "")
    if spec.get("extract"):
        extract = spec["extract"]
        source = sources[extract["source"]]
        selected = select_python(source, extract["sections"]) if extract["type"] == "python_html" else select_markdown(source, extract.get("headings", []))
        body += "\n\n## 官方原文选摘\n\n" + selected
    if spec.get("license_source"):
        license_data = sources[spec["license_source"]]
        body += f"\n\n## 许可与改动说明\n\n{spec['license_note']} 原始许可：[许可文件]({license_data['url']})。本地归档保留完整许可；原文有选摘并新增中文导读。\n"
        if spec["license_source"] == "cpp_license":
            # C++ Foundation 许可要求复制时保留版权及许可声明，随选摘一并保存。
            body += "\n" + Path(license_data["local_path"]).read_text(encoding="utf-8-sig")
    result = (header + "\n" + body.strip() + "\n").encode("utf-8")
    if len(result) < 200 or len(result) > 100_000:
        raise ValueError("prepared document size outside curated budget")
    return result


def wait_task(client: httpx.Client, document_id: str, deadline: float = 900) -> dict:
    """等待 READY，记录真实失败；只轮询任务状态，不重复上传或重复解析。"""
    end = time.monotonic() + deadline
    while time.monotonic() < end:
        response = client.get(f"/api/v1/documents/{document_id}")
        response.raise_for_status()
        task = response.json()
        if task["status"] == "READY":
            return task
        if task["status"] == "FAILED":
            raise RuntimeError(f"ingestion failed: {task.get('failed_stage')} / {task.get('error_type')}")
        time.sleep(1)
    raise TimeoutError(f"task remains pending: {document_id}")


def main() -> None:
    """prepare 只获取/整理；默认经过现有 FastAPI 正式上传和后台处理，不直写知识目录。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--prepare-only", action="store_true")
    parser.add_argument("--api-url", default="http://127.0.0.1:8000")
    args = parser.parse_args()
    PACK_ROOT.mkdir(parents=True, exist_ok=True)
    plan = read_json(PLAN_PATH, {})
    manifest = read_json(PACK_ROOT / "manifest.json", {"date": "2026-10-10", "sources": {}, "documents": {}})
    # 独立下载并行，结果统一登记；任何来源缺失都停止，不用无来源内容冒充官方资料。
    with ThreadPoolExecutor(max_workers=4) as pool:
        for key, source in pool.map(fetch_source, plan["sources"]):
            manifest["sources"][key] = source
            save_manifest(manifest)
    for spec in plan["documents"]:
        content = prepare_document(spec, manifest["sources"])
        target = PACK_ROOT / "prepared" / spec["filename"]
        atomic_write(target, content)
        existing = manifest["documents"].get(spec["id"], {})
        digest = sha256(content).hexdigest()
        if existing.get("document_id") and existing["sha256"] != digest:
            raise ValueError("prepared content changed after upload; create a new import pack explicitly")
        manifest["documents"][spec["id"]] = {**existing, "title": spec["title"], "knowledge_base": spec["knowledge_base"],
            "language": spec["language"], "category": spec["category"], "tags": spec["tags"], "kind": spec["kind"],
            "sources": spec["sources"], "local_path": str(target), "sha256": digest}
    save_manifest(manifest)
    print(f"Prepared {len(plan['documents'])} documents from {len(plan['sources'])} source snapshots", flush=True)
    if args.prepare_only:
        return
    settings = get_settings()
    headers = {"X-Internal-Token": settings.internal_token} if settings.internal_token else {}
    with httpx.Client(base_url=args.api_url, headers=headers, timeout=60) as client:
        before = client.get("/api/v1/knowledge/status/all")
        before.raise_for_status()
        manifest.setdefault("before", before.json())
        save_manifest(manifest)
        for order, spec in enumerate(plan["documents"], 1):
            item = manifest["documents"][spec["id"]]
            if not item.get("document_id"):
                content = Path(item["local_path"]).read_bytes()
                response = client.post("/api/v1/documents/ingest", files={"file": (spec["filename"], content, "text/markdown")},
                    data={"knowledge_base": spec["knowledge_base"], "parser": "plain_text", "title": spec["title"],
                          "knowledge_language": spec["language"], "category": spec["category"], "tags": spec["tags"]})
                response.raise_for_status()
                submitted = response.json()
                item.update({"document_id": submitted["document_id"], "source": submitted["source"], "status": submitted["status"]})
                save_manifest(manifest)
            task = wait_task(client, item["document_id"])
            item.update({"status": task["status"], "parser": task["parser"], "warnings": task["warnings"], "index": task["index"]})
            # 检查上传原件哈希及持久化标准解析产物，确认通过了原有解析/入库链。
            if task["sha256"] != item["sha256"]:
                raise ValueError("uploaded original hash mismatch")
            parsed = client.get(f"/api/v1/documents/{item['document_id']}/result")
            parsed.raise_for_status()
            item["parsed_sha256"] = parsed.json()["sha256"]
            if item["parsed_sha256"] != item["sha256"]:
                raise ValueError("parsed original hash mismatch")
            item["elements"] = len(parsed.json()["elements"])
            save_manifest(manifest)
            print(f"[{order}/{len(plan['documents'])}] READY {spec['knowledge_base']} {spec['id']} chunks={task['index']['chunk_count']}", flush=True)
        after = client.get("/api/v1/knowledge/status/all")
        after.raise_for_status()
        manifest["after"] = after.json()
        manifest["completed_at"] = datetime.now(timezone.utc).isoformat()
        save_manifest(manifest)
    print("Import complete; " + str(PACK_ROOT / "manifest.json"), flush=True)


if __name__ == "__main__":
    main()
