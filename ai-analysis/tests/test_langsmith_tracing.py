"""真实 LangSmith SDK + 本地 HTTP 适配器验收；不连接云端、不调用付费模型。"""

import asyncio
import json
from threading import RLock
from uuid import UUID

import httpx
from langchain_core.messages import HumanMessage
from langchain_openai import ChatOpenAI
from langgraph.checkpoint.memory import InMemorySaver
from langsmith import tracing_context
import pytest
import requests
from requests.adapters import BaseAdapter
import urllib3.util.connection

import app.model.deepseek as model_module
import app.observability.langsmith_tracing as tracing_module
from app.observability.langsmith_tracing import LangSmithTracing
from app.observability.review_trace import TraceRecorder, event, read_events, span, trace_session, traced
from app.settings import Settings
from app.tutoring.workflow import HomeworkReviewService
from tests.test_tutoring import ModelStub, RegistryStub, request


# SDK后台线程需要完整批量配置；仅指定multipart开关会导致缺字段而停止上传。
_SERVER_INFO = {"batch_ingest_config": {"use_multipart_endpoint": False, "size_limit": 100,
    "size_limit_bytes": 20_000_000, "scale_up_nthreads_limit": 4,
    "scale_up_qsize_trigger": 1000, "scale_down_nempty_trigger": 4}}


class RecordingAdapter(BaseAdapter):
    """拦截 SDK 实际序列化后的 HTTP 请求；所有 URL 均在内存中响应。"""

    def __init__(self):
        self.batches = []
        self.lock = RLock()
        self.status_code = 200

    def send(self, request, **kwargs):
        """服务信息固定返回非 multipart 配置，便于逐项核对发送的 JSON。"""
        response = requests.Response()
        response.status_code, response.url, response.request = self.status_code, request.url, request
        if request.url.endswith("/info"):
            data = _SERVER_INFO
        else:
            data = {}
            if request.body:
                body = json.loads(request.body)
                with self.lock:
                    self.batches.append(body)
        response._content = json.dumps(data).encode()
        response.headers["Content-Type"] = "application/json"
        return response

    def close(self):
        """没有外部连接需要关闭。"""

    def runs(self):
        """合并同 ID 的 POST/PATCH，模拟云端最终 run；调用方先完成 flush。"""
        merged = {}
        with self.lock:
            for batch in self.batches:
                for phase in ("post", "patch"):
                    for run in batch.get(phase, []):
                        previous = merged.setdefault(run["id"], {})
                        # metadata 更新可能只是增量，须与起始身份/配置合并。
                        extra = previous.get("extra", {})
                        metadata = {**extra.get("metadata", {}), **run.get("extra", {}).get("metadata", {})}
                        previous.update(run)
                        if extra or run.get("extra"):
                            previous["extra"] = {**extra, **run.get("extra", {}), "metadata": metadata}
        return list(merged.values())


@pytest.fixture
def sdk_factory(monkeypatch):
    """替换网络适配器而非 trace/图回调，确保使用真实 SDK 的树结构和脱敏路径。"""
    adapter = RecordingAdapter()
    session = requests.Session()
    session.trust_env = False
    # SDK初始化会重挂HTTPAdapter；在Session发送边界拦截才能保证不访问任何真实网络。
    monkeypatch.setattr(requests.Session, "send", lambda self, request, **kwargs: adapter.send(request, **kwargs))
    def deny_http_connection(*args, **kwargs):
        """第二道独立保护：即使SDK绕过模拟发送，也禁止urllib3创建真实HTTP连接。"""
        raise AssertionError("real HTTP connection forbidden in LangSmith tests")
    monkeypatch.setattr(urllib3.util.connection, "create_connection", deny_http_connection)
    clients = []
    original_client = tracing_module.SanitizedClient
    def factory(**kwargs):
        """保留生产配置，只把服务地址的 HTTP 传输换成内存适配器。"""
        client = original_client(**kwargs, session=session,
                        info=_SERVER_INFO,
                        tracing_sampling_rate=1)
        clients.append(client)
        return client
    monkeypatch.setattr(tracing_module, "SanitizedClient", factory)
    yield adapter
    for client in clients:
        client.flush(timeout=5)
    session.close()


def settings(**changes):
    """固定测试配置；所有密钥为测试字符串，不读取开发者的 .env。"""
    return Settings(_env_file=None, langsmith_tracing=True, langsmith_api_key="ls-fixture-secret",
                    langsmith_endpoint="http://127.0.0.1:1", deepseek_api_key="model-fixture-secret",
                    internal_token="internal-fixture-secret", **changes)


def service(tracing, model=None):
    """保持原工作流及检查点机制，只替代模型和知识内容。"""
    return HomeworkReviewService(model or ModelStub(), RegistryStub(), InMemorySaver(),
                                 tracing.settings, tracing=tracing)


def test_disabled_and_missing_key_never_construct_client(monkeypatch, caplog):
    """关闭和缺密钥都不创建远端客户端，也不因配置问题阻断业务启动。"""
    def forbidden(**kwargs):
        """若调用即失败，证明关闭分支确实没有初始化 SDK 客户端。"""
        raise AssertionError("client must not be constructed")
    monkeypatch.setattr(tracing_module, "SanitizedClient", forbidden)
    assert not LangSmithTracing(Settings(_env_file=None, langsmith_tracing=False)).enabled
    assert not LangSmithTracing(Settings(_env_file=None, langsmith_tracing=True, langsmith_api_key="")).enabled
    assert "LANGSMITH_API_KEY" in caplog.text


@pytest.mark.asyncio
async def test_graph_root_headers_privacy_and_node_tree(sdk_factory, monkeypatch):
    """经真实 HTTP 路由执行图：五字段不变、根 ID 可关联、节点正文默认隐藏。"""
    import app.main as main
    tracing = LangSmithTracing(settings())
    monkeypatch.setattr(main, "get_settings", lambda: tracing.settings)
    monkeypatch.setattr(main.app.state, "settings", tracing.settings, raising=False)
    monkeypatch.setattr(main.app.state, "homework_review", service(tracing), raising=False)
    payload = request(thread_id="private-client-session", student_id=17, question_id=9,
                      code="student_private_value = 0").model_dump(mode="json")
    async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main.app), base_url="http://test") as client:
        response = await client.post("/api/v1/homework-reviews", json=payload,
                                     headers={"X-Internal-Token": "internal-fixture-secret"})
    assert response.status_code == 200
    assert set(response.json()) == {"status", "error_type", "hint_suggestions", "knowledge_points", "encouragement"}
    assert UUID(response.headers["X-LangSmith-Run-Id"]).hex == response.headers["X-Review-Id"]
    await tracing.close()
    runs = sdk_factory.runs()
    root = next(run for run in runs if run["name"] == "anyview.homework_review")
    assert root["id"] == response.headers["X-LangSmith-Run-Id"]
    assert not root.get("error") and root["extra"]["metadata"]["model_calls"] == 1
    assert root["extra"]["metadata"]["session_id"].startswith("tutoring-v1:")
    assert {"prepare", "initial_rag", "diagnose", "render", "remember"} <= {run["name"] for run in runs}
    assert all(run["trace_id"] == root["id"] for run in runs)
    assert all(not run.get("inputs") and not run.get("outputs") for run in runs)
    wire = json.dumps(sdk_factory.batches)
    assert "private-client-session" not in wire and "student_private_value" not in wire
    assert "internal-fixture-secret" not in wire and "model-fixture-secret" not in wire


@pytest.mark.asyncio
async def test_tools_threads_and_local_logs_coexist(sdk_factory, tmp_path):
    """真实 SDK 父子关系跨工作线程保持；无需评测编号也能追踪工具。"""
    tracing = LangSmithTracing(settings(langsmith_hide_inputs=False, langsmith_hide_outputs=False))
    @traced("tool", "fixture.retrieval")
    def retrieval():
        """返回同时含秘密与公开正文的数据，验证发送端与本地记录各自脱敏。"""
        return {"text": "public model-fixture-secret", "student_id": 17,
                "reasoning_content": "hidden-thought", "public_reason": "公开检索依据"}
    async def run(label):
        """两条审核同时执行，不允许跨会话绑定工具父节点。"""
        recorder = TraceRecorder(tmp_path, label, secrets=tracing.secrets)
        with trace_session(recorder), tracing.review(request(), label, "tutoring-v1:" + label) as root:
            result = await asyncio.to_thread(retrieval)
            tracing.finish(root, outputs=result)
    ids = ["1" * 32, "2" * 32]
    await asyncio.gather(*(run(label) for label in ids))
    await tracing.close()
    runs = sdk_factory.runs()
    tools = [run for run in runs if run["name"] == "fixture.retrieval"]
    assert len(tools) == 2 and {UUID(run["trace_id"]).hex for run in tools} == set(ids)
    assert all(run["parent_run_id"] == run["trace_id"] for run in tools)
    for label in ids:
        assert len(read_events(tmp_path / label)) == 2
    wire = json.dumps(sdk_factory.batches, ensure_ascii=False)
    assert "model-fixture-secret" not in wire and "hidden-thought" not in wire
    assert "公开检索依据" in wire and "[REDACTED]" in wire


@pytest.mark.asyncio
async def test_native_llm_usage_not_double_counted(sdk_factory):
    """实际 ChatOpenAI 回调保留供应商 usage；模型包装层是 chain，不重复增加 llm。"""
    tracing = LangSmithTracing(settings())
    def respond(request):
        """模拟供应商返回明确 Token 数字，完全不访问 DeepSeek。"""
        return httpx.Response(200, json={"id": "fixture", "object": "chat.completion", "created": 1,
            "model": "fixture", "usage": {"prompt_tokens": 13, "completion_tokens": 7, "total_tokens": 20},
            "choices": [{"index": 0, "finish_reason": "stop", "message": {"role": "assistant", "content": "private-answer"}}]})
    async with httpx.AsyncClient(transport=httpx.MockTransport(respond)) as http:
        model = ChatOpenAI(api_key="model-fixture-secret", model="fixture", http_async_client=http)
        with tracing.review(request(), "3" * 32, "tutoring-v1:fixture"):
            with span("model", "fixture.model") as complete:
                complete(await model.ainvoke([HumanMessage(content="private-prompt")]))
    await tracing.close()
    runs = sdk_factory.runs()
    llms = [run for run in runs if run["run_type"] == "llm"]
    assert len(llms) == 1
    assert llms[0]["extra"]["metadata"]["usage_metadata"]["total_tokens"] == 20
    assert llms[0]["extra"]["metadata"]["usage_metadata"]["input_tokens"] == 13
    wire = json.dumps(sdk_factory.batches)
    assert "private-prompt" not in wire and "private-answer" not in wire


@pytest.mark.asyncio
async def test_faults_and_deadline_record_service_error(sdk_factory):
    """整体超时仍返回原504；图取消与根运行都保留错误类型而非原始堆栈。"""
    tracing = LangSmithTracing(settings(tutoring_timeout_seconds=1))
    class SlowModel(ModelStub):
        """超过请求截止时间的模型替身，不执行任何远程调用。"""
        async def diagnose_tutoring(self, messages):
            """等待被超时取消。"""
            await asyncio.sleep(2)
    outcome = await service(tracing, SlowModel()).review_detailed(request())
    assert outcome.http_status == 504
    await tracing.close()
    root = next(run for run in sdk_factory.runs() if run["name"] == "anyview.homework_review")
    assert root["error"] == "ModelTimeout" and root["extra"]["metadata"]["http_status"] == 504


@pytest.mark.asyncio
async def test_disabled_overrides_ambient_tracing(monkeypatch, sdk_factory):
    """父上下文或操作系统开启追踪时，项目关闭状态仍不上传本次审核。"""
    enabled = LangSmithTracing(settings())
    disabled = LangSmithTracing(Settings(_env_file=None, langsmith_tracing=False))
    monkeypatch.setenv("LANGSMITH_TRACING", "true")
    with tracing_context(enabled=True, client=enabled.client):
        outcome = await service(disabled).review_detailed(request())
    await enabled.close()
    assert outcome.http_status == 200 and outcome.langsmith_run_id == ""
    assert not sdk_factory.batches


@pytest.mark.asyncio
async def test_trace_failure_does_not_change_business(monkeypatch, sdk_factory):
    """SDK开始/完成/关闭失败不改变审核响应；业务异常仍正常传播。"""
    tracing = LangSmithTracing(settings())
    # SDK 客户端同样使用内存网络适配器；以下再替换开始追踪的上下文。
    class BrokenTrace:
        """模拟本地 SDK 开始追踪失败。"""
        def __init__(self, *args, **kwargs):
            pass
        def __enter__(self):
            raise RuntimeError("fixture tracing error")
        def __exit__(self, *args):
            pass
    monkeypatch.setattr(tracing_module, "trace", BrokenTrace)
    outcome = await service(tracing).review_detailed(request())
    assert outcome.http_status == 200 and not outcome.langsmith_run_id
    # 关闭失败单独模拟，不访问真实 SDK 的网络队列。
    class BrokenFlush:
        """模拟SDK关闭失败。"""
        def flush(self, timeout):
            raise RuntimeError("fixture flush error")
    tracing.client = BrokenFlush()
    await tracing.close()


def test_error_events_metadata_redaction():
    """检查输入/输出以外的错误事件通道，并证明不修改原始字典。"""
    tracing = LangSmithTracing(Settings(_env_file=None, deepseek_api_key="secret-fixture"))
    original = {"id": UUID("4" * 32), "error": "ValueError: student-private secret-fixture",
                "events": [{"name": "retry", "time": "now", "kwargs": {"code": "student-private"}}],
                "extra": {"metadata": {"student_id": 123, "api_key": "secret-fixture"}}}
    result = tracing.process_runs([original])[0]
    assert result["id"] == original["id"] and result["error"] == "ValueError"
    assert result["events"] == [{"name": "retry", "time": "now"}]
    assert "student-private" not in json.dumps(result, default=str)
    assert original["extra"]["metadata"]["student_id"] == 123


def test_sdk_wire_guard_without_asyncio(sdk_factory):
    """同步预检真实SDK的发送入口与网络阻断；不需要创建异步事件循环。"""
    tracing = LangSmithTracing(settings())
    with tracing.review(request(), "5" * 32, "tutoring-v1:guard") as root:
        tracing.finish(root, outputs={"checked": True})
    tracing.client.flush(timeout=5)
    assert any(run["name"] == "anyview.homework_review" for run in sdk_factory.runs())
    with pytest.raises(AssertionError, match="real HTTP connection forbidden"):
        urllib3.util.connection.create_connection(("127.0.0.1", 1))


@pytest.mark.asyncio
async def test_upload_rejected_does_not_fail_review(sdk_factory, caplog):
    """模拟追踪服务401，用真实SDK验证后台上传失败不会变成审核接口失败。"""
    sdk_factory.status_code = 401
    tracing = LangSmithTracing(settings())
    outcome = await service(tracing).review_detailed(request())
    await tracing.close()
    assert outcome.http_status == 200 and outcome.response.status == "fail"
    assert sdk_factory.batches and "LangSmith tracing failure" in caplog.text
