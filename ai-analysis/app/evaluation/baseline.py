"""评测代码基线：离线保存源码、非敏感配置和哈希，供不同批次比较。"""

from datetime import datetime, timezone
from hashlib import sha256
from importlib.metadata import PackageNotFoundError, version
import json
from pathlib import Path


# 只允许这些运行参数进入归档；API 密钥、内部鉴权和对象存储凭据不在列表中。
CONFIG_FIELDS = (
    "deepseek_model", "deepseek_summary_model", "model_timeout_seconds", "model_max_retries",
    "checkpointer_backend", "knowledge_top_k", "embedding_model", "knowledge_rerank_enabled",
    "knowledge_reranker_model", "knowledge_rerank_candidates", "knowledge_chunk_size",
    "knowledge_chunk_overlap", "knowledge_min_similarity", "knowledge_bm25_cache_entries",
    "knowledge_chroma_page_size", "summary_trigger_turns", "recent_turns_to_keep",
    "tutoring_react_steps", "tutoring_max_output_tokens", "tutoring_model_max_retries",
    "tutoring_thinking", "tutoring_timeout_seconds", "tutoring_context_chars",
    "tutoring_code_chars", "tutoring_rag_top_k",
)
DEPENDENCIES = (
    "fastapi", "pydantic", "langgraph", "langgraph-checkpoint-sqlite", "langchain-core",
    "langchain-openai", "langchain-community", "chromadb", "fastembed", "jieba",
    "rank_bm25", "numpy", "httpx", "openai", "pytest",
)


def safe_configuration(settings) -> dict:
    """逐个读取白名单参数；不先导出整个 Settings，避免凭据进入中间文件。"""
    return {name: getattr(settings, name) for name in CONFIG_FIELDS if hasattr(settings, name)}


def application_fingerprint(root: Path) -> str:
    """沿用历史 manifest 的 app/**/*.py 指纹算法，便于核对历史批次。"""
    root = Path(root).resolve()
    return sha256(b"".join(
        path.relative_to(root).as_posix().encode() + path.read_bytes()
        for path in sorted((root / "app").rglob("*.py"))
    )).hexdigest()


def _source_files(root: Path):
    """只选服务实现、测试和公开说明；排除 .env、运行库、模型与缓存。"""
    suffixes = {".py", ".json", ".jsonl", ".md", ".ps1", ".toml", ".txt", ".yaml", ".yml"}
    for folder in ("app", "tests", "tools", "evals", "resources", "examples"):
        for path in sorted((root / folder).rglob("*")):
            if (path.is_file() and path.suffix in suffixes
                    and "__pycache__" not in path.parts and not path.name.startswith(".env")
                    and not path.is_symlink()):
                yield path
    # 不复制 .env.example，防止将来有人在示例文件误填真实密钥；安全配置单独记录。
    for name in ("requirements.txt", "requirements-dev.txt", "pyproject.toml", "Dockerfile", "README.md", "RAG.md"):
        path = root / name
        if path.is_file() and not path.is_symlink():
            yield path


def capture_baseline(root: Path, target: Path, configuration: dict,
                     purpose: str = "local_before_evaluation", expected_source_sha256: str | None = None) -> dict:
    """创建不可覆盖的本地源码快照；复制后校验每份文件和总指纹。"""
    root, target = Path(root).resolve(), Path(target).resolve()
    if target == root or any(target.is_relative_to(root / name) for name in ("app", "tests", "tools", "evals", "resources", "examples")):
        raise ValueError("快照必须位于源码目录之外，避免递归复制")
    if target.exists() and any(target.iterdir()):
        raise ValueError("已有基线不能覆盖；请使用新批次目录")
    before = application_fingerprint(root)
    if expected_source_sha256 is not None and before != expected_source_sha256:
        raise ValueError("创建快照前代码已变化，请重新创建评测批次")
    target.mkdir(parents=True, exist_ok=True)
    files = {}
    for source in _source_files(root):
        relative = source.relative_to(root).as_posix()
        destination = target / "source" / relative
        destination.parent.mkdir(parents=True, exist_ok=True)
        raw = source.read_bytes()
        destination.write_bytes(raw)
        if destination.read_bytes() != raw or source.read_bytes() != raw:
            raise ValueError(f"复制期间文件发生变化：{relative}")
        files[relative] = {"sha256": sha256(raw).hexdigest(), "bytes": len(raw)}
    # 再检查整个 app，防止复制时应用源码被同时编辑而混合多个状态。
    if application_fingerprint(root) != before or application_fingerprint(target / "source") != before:
        raise ValueError("复制期间应用代码变化，快照不可作为测试基线")
    dependencies = {}
    for package in DEPENDENCIES:
        try:
            dependencies[package] = version(package)
        except PackageNotFoundError:
            dependencies[package] = "not-installed"
    data = {
        "format": 1, "captured_at": datetime.now(timezone.utc).isoformat(), "purpose": purpose,
        "source_root": str(root), "application_source_sha256": before,
        "configuration": {key: configuration[key] for key in CONFIG_FIELDS if key in configuration},
        "dependencies": dependencies, "files": files,
        "scope": "本地工作区源码与本地配置；不证明已启动 API 进程加载的是同一版本。",
        "excluded": [".env 与凭据", "Chroma 数据", "会话/入库 SQLite", "原文件与个人简历", "模型缓存"],
    }
    (target / "baseline.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    return data


def verify_baseline(target: Path) -> dict:
    """离线核对基线内部路径和文件哈希，不调用接口或模型。"""
    target = Path(target).resolve()
    data = json.loads((target / "baseline.json").read_text(encoding="utf-8"))
    bad = []
    for relative, item in data["files"].items():
        path = (target / "source" / relative).resolve()
        if (not path.is_relative_to(target / "source") or not path.is_file()
                or sha256(path.read_bytes()).hexdigest() != item["sha256"]):
            bad.append(relative)
    source_valid = application_fingerprint(target / "source") == data["application_source_sha256"]
    return {"valid": not bad and source_valid, "files": len(data["files"]), "bad_files": bad,
            "application_fingerprint_valid": source_valid}


def compare_baselines(before: Path, after: Path) -> dict:
    """比较源码、测试输入、配置及依赖；变化列表不自动声称某项是效果变化的原因。"""
    first, second = [], []
    for path, output in ((before, first), (after, second)):
        checked = verify_baseline(path)
        if not checked["valid"]:
            raise ValueError(f"基线校验失败：{path}")
        output.append(json.loads((Path(path) / "baseline.json").read_text(encoding="utf-8")))
    old, new = first[0], second[0]
    previous, current = old["files"], new["files"]
    changes = {}
    for section in ("configuration", "dependencies"):
        a, b = old[section], new[section]
        changes[section] = {key: {"before": a.get(key), "after": b.get(key)}
                            for key in sorted(a.keys() | b.keys()) if a.get(key) != b.get(key)}
    return {"before": str(Path(before).resolve()), "after": str(Path(after).resolve()),
            "added_files": sorted(current.keys() - previous.keys()),
            "removed_files": sorted(previous.keys() - current.keys()),
            "modified_files": sorted(key for key in previous.keys() & current.keys()
                                     if previous[key]["sha256"] != current[key]["sha256"]),
            **changes, "interpretation": "这是变更证据；因果结论仍需同题、同知识版本、同评分规则的重复对照。"}
