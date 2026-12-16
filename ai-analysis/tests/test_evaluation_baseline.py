"""验证评测源码归档的隔离、不可覆盖和跨批次变化识别，不使用真实模型。"""

from hashlib import sha256
import pytest
from app.evaluation.baseline import capture_baseline, compare_baselines, verify_baseline


def make_service(root):
    """构造最小服务及秘密/运行数据，确认归档只选择规定范围。"""
    (root / "app").mkdir(parents=True)
    (root / "app" / "main.py").write_text("VALUE = 1\n", encoding="utf-8")
    (root / ".env").write_text("DEEPSEEK_API_KEY=must-not-copy", encoding="utf-8")
    (root / "data").mkdir()
    (root / "data" / "checkpoints.sqlite3").write_bytes(b"private")
    return root


def test_snapshot_excludes_secrets_and_matches_historical_hash(tmp_path):
    """快照能按历史算法核对，且原始配置字典内的凭据不会泄露。"""
    root = make_service(tmp_path / "service")
    target = tmp_path / "snapshot"
    data = capture_baseline(root, target, {"knowledge_top_k": 3, "deepseek_api_key": "must-not-copy"})
    expected = sha256(b"app/main.py" + (root / "app/main.py").read_bytes()).hexdigest()
    assert data["application_source_sha256"] == expected
    assert data["configuration"] == {"knowledge_top_k": 3}
    assert not (target / "source/.env").exists()
    assert not (target / "source/data").exists()
    assert "must-not-copy" not in (target / "baseline.json").read_text(encoding="utf-8")
    assert verify_baseline(target)["valid"]
    with pytest.raises(ValueError, match="不能覆盖"):
        capture_baseline(root, target, {})


def test_comparison_separates_file_and_configuration_changes(tmp_path):
    """同一输入的两份快照可以明确显示改了哪个文件与 Top-K。"""
    root = make_service(tmp_path / "service")
    first, second = tmp_path / "first", tmp_path / "second"
    capture_baseline(root, first, {"knowledge_top_k": 3})
    (root / "app/main.py").write_text("VALUE = 2\n", encoding="utf-8")
    (root / "app/new.py").write_text("# 新节点\n", encoding="utf-8")
    capture_baseline(root, second, {"knowledge_top_k": 2})
    result = compare_baselines(first, second)
    assert result["modified_files"] == ["app/main.py"]
    assert result["added_files"] == ["app/new.py"]
    assert result["configuration"] == {"knowledge_top_k": {"before": 3, "after": 2}}
    # 篡改后拒绝比较，以免将损坏的备份当成真实代码差异。
    (second / "source/app/main.py").write_text("changed", encoding="utf-8")
    with pytest.raises(ValueError, match="校验失败"):
        compare_baselines(first, second)


def test_snapshot_rejects_source_mutation_and_recursive_target(tmp_path):
    """预期代码指纹不一致时拒绝归档，并禁止在源码中递归建立快照。"""
    root = make_service(tmp_path / "service")
    with pytest.raises(ValueError, match="代码已变化"):
        capture_baseline(root, tmp_path / "wrong", {}, expected_source_sha256="old-hash")
    with pytest.raises(ValueError, match="源码目录之外"):
        capture_baseline(root, root / "app/baseline", {})
