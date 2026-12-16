"""API 验证：未建索引、内部鉴权、重建及搜索。"""
# 接口集成测试：在临时数据与假模型上验证鉴权、索引生命周期及完整审核响应。

from fastapi.testclient import TestClient

from app.main import app
import app.main as main_module
from app.settings import Settings
from tests.test_knowledge import make_service, write_document
from tests.test_rag_agent import make_registry
from tests.test_tutoring import ModelStub


# 使用 TestClient 验证健康检查、内部鉴权、索引从未就绪到更新和检索，以及非法 Top-K 参数。
def test_knowledge_api_lifecycle(monkeypatch, tmp_path):
    write_document(tmp_path / "docs", "division.md", "zero")
    service = make_service(tmp_path)
    settings = Settings(_env_file=None, deepseek_api_key="", internal_token="test-token",
                        checkpoint_path=str(tmp_path / "chat.sqlite3"),
                        document_storage_path=str(tmp_path / "uploads"),
                        document_ingestion_index_path=str(tmp_path / "ingestion.sqlite3"),
                        knowledge_asset_path=str(tmp_path / "assets"),
                        knowledge_asset_index_path=str(tmp_path / "assets.sqlite3"))
    monkeypatch.setattr(main_module, "get_settings", lambda: settings)
    monkeypatch.setattr(main_module, "create_knowledge_service", lambda _: service)
    headers = {"X-Internal-Token": "test-token"}
    # 进入上下文触发应用 lifespan，退出时关闭资源；断言同时覆盖状态码与响应内容。
    with TestClient(app) as client:
        assert client.get("/api/v1/health").status_code == 200
        assert client.post("/api/v1/knowledge/reload").status_code == 401
        assert client.post("/api/v1/knowledge/search", headers=headers, json={"query": "denominator"}).status_code == 503
        assert client.post("/api/v1/knowledge/reload", headers=headers).json()["chunk_count"] == 1
        assert client.get("/api/v1/knowledge/status", headers=headers).json()["ready"]
        result = client.post("/api/v1/knowledge/search", headers=headers, json={"query": "denominator", "language": "java"})
        assert result.status_code == 200
        assert result.json()["items"][0]["source"] == "division.md"
        assert client.post("/api/v1/knowledge/search", headers=headers, json={"query": "x", "top_k": 100}).status_code == 422


# 用假模型和隔离索引检查兼容 HTTP 外壳；默认已经切换为单一教学工作流。
def test_multi_agent_http_and_isolated_knowledge_routes(monkeypatch, tmp_path):
    registry = make_registry(tmp_path)
    model = ModelStub()
    settings = Settings(_env_file=None, deepseek_api_key="test-only", internal_token="test-token",
                        checkpoint_path=str(tmp_path / "chat.sqlite3"),
                        document_storage_path=str(tmp_path / "uploads"),
                        document_ingestion_index_path=str(tmp_path / "ingestion.sqlite3"),
                        knowledge_asset_path=str(tmp_path / "assets"),
                        knowledge_asset_index_path=str(tmp_path / "assets.sqlite3"))
    monkeypatch.setattr(main_module, "get_settings", lambda: settings)
    monkeypatch.setattr(main_module, "create_knowledge_service", lambda _: registry["adaptive"])
    monkeypatch.setattr(main_module, "create_knowledge_registry", lambda _settings, _adaptive: registry)
    monkeypatch.setattr(main_module, "DeepSeekModel", lambda _settings: model)
    headers = {"X-Internal-Token": "test-token"}
    # 进入上下文触发应用 lifespan，退出时关闭资源；断言同时覆盖状态码与响应内容。
    with TestClient(app) as client:
        statuses = client.get("/api/v1/knowledge/status/all", headers=headers).json()
        assert set(statuses) == {"adaptive", "corrective", "self"}
        result = client.post("/api/v1/knowledge/search", headers=headers,
            json={"query": "denominator", "knowledge_base": "corrective", "language": "java"})
        assert result.status_code == 200
        assert result.json()["items"][0]["source"] == "corrective.md"
        assert result.json()["items"][0]["knowledge_base"] == "corrective"
        review = client.post("/api/v1/code-reviews", headers=headers, json={
            "thread_id": "http-review", "exercise_id": 1, "language": "java",
            "code": "int x = 1 / 0;", "run_output": "denominator",
        })
        assert review.status_code == 200
        assert review.json()["agent_count"] == 1
        assert review.json()["knowledge_versions"] == {k: v for k, v in registry.snapshot_versions().items() if k != "self"}
        assert client.post("/api/v1/code-reviews", json={"exercise_id": 1,
            "language": "java", "code": "int x = 1 / 0;"}).status_code == 401
