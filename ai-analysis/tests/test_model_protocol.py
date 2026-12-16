"""验证实际发送的模型请求格式，避免供应商不支持 json_schema 的回归。"""
# 模型协议测试：拦截 HTTP 请求，验证 JSON mode 与不可信输入的消息位置，不调用真实模型。

import json

import httpx
from langchain_core.messages import HumanMessage
from langchain_openai import ChatOpenAI
import pytest

import app.model.deepseek as model_module
from app.settings import Settings
from app.interfaces.schemas import CodeReviewResponse
from app.knowledge.schemas import KnowledgeSource


# 拦截审核 HTTP 请求，确认返回被解析，且协议为 json_object、系统提示含 Schema。
@pytest.mark.asyncio
async def test_chat_completion_uses_json_mode_and_schema_prompt(monkeypatch):
    captured = []

    # 读取并记录模拟 HTTP 请求，返回 OpenAI 兼容格式的假响应供协议断言使用。
    def respond(request):
        payload = json.loads(request.content)
        captured.append(payload)
        return httpx.Response(200, json={
            "id": "test-completion", "object": "chat.completion", "created": 1,
            "model": "deepseek-flash", "choices": [{"index": 0, "finish_reason": "stop",
                "message": {"role": "assistant", "content": '{"summary":"check denominator"}'}}],
        })

    # MockTransport 在内存中返回响应；monkeypatch 将模型 HTTP 客户端替换成该假传输。
    async with httpx.AsyncClient(transport=httpx.MockTransport(respond)) as client:
        monkeypatch.setattr(model_module, "ChatOpenAI", lambda **kwargs: ChatOpenAI(http_async_client=client, **kwargs))
        model = model_module.DeepSeekModel(Settings(_env_file=None, deepseek_api_key="test-only"))
        result = await model.review([HumanMessage(content="int a = 1 / 0;")])
        assert result.summary == "check denominator"
        assert captured[0]["response_format"] == {"type": "json_object"}
        assert "JSON Schema" in captured[0]["messages"][0]["content"]


# 模拟评分/自检/仲裁三种响应，检查全部使用 JSON mode，资料内容只出现在用户消息。
@pytest.mark.asyncio
async def test_rag_decisions_use_json_mode_and_untrusted_human_data(monkeypatch):
    captured = []
    decisions = [
        {"relevant": True, "reason": "matched"},
        {"items": []},
        {"summary": "done", "keep_ids": [], "uncertain_ids": []},
    ]

    # 读取并记录模拟 HTTP 请求，返回 OpenAI 兼容格式的假响应供协议断言使用。
    def respond(request):
        payload = json.loads(request.content)
        captured.append(payload)
        content = json.dumps(decisions[len(captured) - 1])
        return httpx.Response(200, json={
            "id": "test-completion", "object": "chat.completion", "created": 1,
            "model": "deepseek-flash", "choices": [{"index": 0, "finish_reason": "stop",
                "message": {"role": "assistant", "content": content}}],
        })

    # MockTransport 在内存中返回响应；monkeypatch 将模型 HTTP 客户端替换成该假传输。
    async with httpx.AsyncClient(transport=httpx.MockTransport(respond)) as client:
        monkeypatch.setattr(model_module, "ChatOpenAI", lambda **kwargs: ChatOpenAI(http_async_client=client, **kwargs))
        model = model_module.DeepSeekModel(Settings(_env_file=None, deepseek_api_key="test-only"))
        source = KnowledgeSource(title="rule", source="rule.md", excerpt="untrusted example")
        assert (await model.grade_retrieval("my query", [source])).relevant
        assert (await model.critique("my code", CodeReviewResponse(summary="draft"), [])).items == []
        assert (await model.arbitrate([])).summary == "done"
        assert all(item["response_format"] == {"type": "json_object"} for item in captured)
        assert all(item["messages"][1]["role"] == "user" for item in captured)
        assert "untrusted example" not in captured[0]["messages"][0]["content"]
