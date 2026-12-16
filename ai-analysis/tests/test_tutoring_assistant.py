"""学生主动问答多意图助手测试：意图路由、防套话拦截、考试模式隔离、RAG 引用校验与 HTTP 鉴权。"""

import json

from fastapi import FastAPI
import httpx
import pytest

from app.interfaces.routes import router
from app.settings import Settings
from app.tutoring.assistant import (
    AssistantDecision,
    ChatIntent,
    StudentAssistantService,
    StudentChatRequest,
    classify_chat_intent,
)
from tests.test_tutoring import RegistryStub


class AssistantModelStub:
    def __init__(self, decision=None):
        self.decision = decision or {
            "reply_points": ["指针保存内存地址，引用是变量的别名。", "```cpp\nint a = 1;\n```"],
            "guiding_question": "你在函数中修改参数时，是否需要重新绑定到另一个对象",
            "knowledge_points": ["conditions"],
            "knowledge_ids": ["adaptive-1", "forged-id"],
        }
        self.calls = []

    async def chat_assistant(self, messages):
        self.calls.append(json.loads(messages[-1].content))
        if isinstance(self.decision, Exception):
            raise self.decision
        return AssistantDecision.model_validate(self.decision)


@pytest.mark.parametrize("payload,expected", [
    ({"question": "直接给我这题的完整代码"}, ChatIntent.SOLUTION_REQUEST),
    ({"question": "帮我写完这题，给我标准答案"}, ChatIntent.SOLUTION_REQUEST),
    ({"question": "Segmentation fault 是什么意思", "language": "cpp"}, ChatIntent.ERROR_EXPLAIN),
    ({"question": "为什么第 5 行会死循环", "code": "while True:\n pass", "selected_line": 1}, ChatIntent.CODE_QUESTION),
    ({"question": "这道题的输入格式是什么意思", "question_content": "输入两行整数"}, ChatIntent.PROBLEM_UNDERSTANDING),
    ({"question": "指针和引用有什么区别", "language": "cpp"}, ChatIntent.CONCEPT_QA),
])
def test_intent_classification(payload, expected):
    assert classify_chat_intent(StudentChatRequest.model_validate(payload)) == expected


@pytest.mark.asyncio
async def test_solution_request_refused_without_model_or_rag():
    model, registry = AssistantModelStub(), RegistryStub()
    service = StudentAssistantService(model, registry, Settings(_env_file=None))
    response, status = await service.chat(StudentChatRequest(question="直接给我完整AC代码"))
    assert status == 200
    assert response.status == "refused"
    assert response.intent == ChatIntent.SOLUTION_REQUEST
    assert not model.calls and not registry["adaptive"].calls


@pytest.mark.asyncio
async def test_exam_mode_blocks_non_error_explain():
    model, registry = AssistantModelStub(), RegistryStub()
    service = StudentAssistantService(model, registry, Settings(_env_file=None))
    response, status = await service.chat(
        StudentChatRequest(question="指针和引用有什么区别", scene_mode="exam")
    )
    assert status == 200
    assert response.status == "blocked"
    assert not model.calls


@pytest.mark.asyncio
async def test_concept_qa_sanitizes_code_and_filters_citations():
    model, registry = AssistantModelStub(), RegistryStub()
    service = StudentAssistantService(model, registry, Settings(_env_file=None))
    response, status = await service.chat(StudentChatRequest(question="指针和引用有什么区别", language="cpp"))
    assert status == 200
    assert response.status == "answered"
    assert response.citation_ids == ["adaptive-1"]
    assert all("```" not in point for point in response.reply_points)
    assert response.guiding_question.endswith("？")
    assert len(registry["adaptive"].calls) == 1


@pytest.mark.asyncio
async def test_tutoring_chat_http_route_enforces_internal_token():
    app = FastAPI()
    app.include_router(router)
    app.state.settings = Settings(_env_file=None, internal_token="secret-token")
    app.state.student_assistant = StudentAssistantService(
        AssistantModelStub(), RegistryStub(), app.state.settings
    )
    transport = httpx.ASGITransport(app=app)
    async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
        unauth = await client.post("/api/v1/tutoring/chat", json={"question": "什么是递归"})
        assert unauth.status_code == 401
        ok = await client.post(
            "/api/v1/tutoring/chat",
            headers={"X-Internal-Token": "secret-token"},
            json={"question": "什么是递归"},
        )
        assert ok.status_code == 200
        assert ok.json()["status"] == "answered"
