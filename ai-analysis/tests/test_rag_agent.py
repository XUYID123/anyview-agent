"""Exercise all three RAG branches, source isolation, and checkpoint restoration."""
# 审核图测试：通过假模型主动触发路由、纠错、自检、冲突和重启恢复，核对最终状态。

import re

from langgraph.checkpoint.sqlite.aio import AsyncSqliteSaver
import pytest

from app.agent.graph import CodeReviewAgent
from app.agent.memory import HybridMemoryManager
from app.agent.schemas import ArbitrationPlan, CritiqueItem, CritiqueResult, RetrievalGrade
from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse, Diagnosis
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.service import KnowledgeService
from app.settings import Settings
from tests.test_knowledge import FakeEmbeddings, write_document


# 创建三个临时目录与独立索引，用相同假向量建立可控知识库。
def make_registry(tmp_path):
    services = {}
    for mode in ("adaptive", "corrective", "self"):
        root = tmp_path / mode
        write_document(root, f"{mode}.md", "zero")
        services[mode] = KnowledgeService(
            root, FakeEmbeddings(), tmp_path / f"{mode}.sqlite3",
            "test-model", knowledge_base=mode,
        )
        services[mode].reload()
    return KnowledgeRegistry(services["adaptive"], services["corrective"], services["self"])


# 工作流专用假模型：可控返回与计数使分支测试可重复、无外部费用。
class ReviewModel:
    # 设置假模型行为开关和调用计数器，用于稳定触发不同分支而非依赖真实模型随机输出。
    def __init__(self, corrective=False, self_check=False, invalid_citation=False):
        self.messages = []
        self.summaries = 0
        self.corrective = corrective
        self.force_self_check = self_check
        self.invalid_citation = invalid_citation
        self.critique_calls = 0

    # 生成可控除零候选：普通假模型只在正确性角色报告；嵌套重复模型让三个角色报告同一问题。
    async def review(self, messages):
        text = str(messages[-1].content)
        self.messages.append(text)
        if "逻辑正确性" not in str(messages[0].content):
            return CodeReviewResponse(summary="该领域无额外发现")
        citations = re.findall(r"\[(COR-[ACS]\d+)\]", text)
        reference = next((item for item in citations if "-S" in item), citations[0] if citations else "")
        if self.invalid_citation:
            reference = "INVALID"
        return CodeReviewResponse(summary="检查除数", diagnoses=[Diagnosis(
            category="runtime", reason="除数可能为零", evidence="第 1 行包含除法表达式",
            trigger_condition="除数为零时", suggested_fix="运算前检查除数",
            line=1, severity="HIGH", confidence=0.9,
            knowledge_ids=[reference] if reference else [],
        )])

    # 按开关将初次 adaptive 来源判不相关，以稳定触发 corrective 流程。
    async def grade_retrieval(self, query, sources):
        if self.corrective and sources and all(item.knowledge_base == "adaptive" for item in sources):
            return RetrievalGrade(relevant=False, reason="初次检索不够具体")
        return RetrievalGrade(relevant=bool(sources), reason="有可用片段" if sources else "无片段")

    # 按计数让首次自检缺证据、后续通过，返回每个候选的逐项自检结果。
    async def critique(self, request_text, response, sources):
        self.critique_calls += 1
        supported = not (self.force_self_check and self.critique_calls == 1)
        items = [CritiqueItem(kind="diagnosis", index=i, supported=supported,
            needs_knowledge=not supported, reason="需要审核规则" if not supported else "代码与引用一致")
            for i, _ in enumerate(response.diagnoses)]
        items.extend(CritiqueItem(kind="suggestion", index=i, supported=True)
                     for i, _ in enumerate(response.suggestions))
        return CritiqueResult(items=items)

    # 普通假模型保留全部已有 ID；嵌套冲突模型将全部候选放入 uncertain_ids 以测试降级。
    async def arbitrate(self, candidates):
        return ArbitrationPlan(summary="完成多 Agent 审核", keep_ids=[item["id"] for item in candidates])

    # 记录摘要调用次数并返回固定历史摘要，用于核对压缩阈值与重启恢复。
    async def summarize(self, messages):
        self.summaries += 1
        return "历史已定位除数为零。"


# 使用较低的摘要阈值和保留轮数，使少量请求就能验证记忆压缩。
def make_memory(model):
    settings = Settings(_env_file=None, deepseek_api_key="", summary_trigger_turns=2, recent_turns_to_keep=1)
    return HybridMemoryManager(model, settings)


# 验证三角色、引用和版本；多轮触发摘要后重开 Checkpointer，确认同 thread 恢复、不同 thread 隔离。
@pytest.mark.asyncio
async def test_multi_agent_citations_and_checkpoint_resume(tmp_path):
    registry = make_registry(tmp_path)
    model = ReviewModel()
    request = CodeReviewRequest(thread_id="student-1-task-1", exercise_id=1, language="java",
                                code="int x = 1 / 0;", run_output="denominator")
    path = str(tmp_path / "checkpoint.sqlite3")
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(path) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        result = await agent.review(request)
        assert result.agent_count == 3
        assert result.review_id
        assert result.diagnoses[0].status == "verified"
        assert result.diagnoses[0].knowledge_ids == ["COR-A1"]
        assert result.knowledge_versions == registry.snapshot_versions()
        assert result.knowledge_sources[0].source == "adaptive.md"
        assert len(result.code_version) == 64
        await agent.review(request)
        await agent.review(request)
        assert model.summaries == 1
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(path) as saver:
        # 重新创建协调器模拟进程重启，通过相同 thread_id 读取之前持久化的摘要。
        restarted = CodeReviewAgent(model, make_memory(model), registry, saver)
        await restarted.review(request)
        assert any("历史已定位除数为零" in item for item in model.messages[-3:])
        another = request.model_copy(update={"thread_id": "student-2-task-1"})
        await restarted.review(another)
        assert all("历史已定位除数为零" not in item for item in model.messages[-3:])


# 分别构造局部编译错误和多文件请求，断言 none 跳检索与 iterative 检索轨迹。
@pytest.mark.asyncio
async def test_adaptive_direct_and_iterative_paths(tmp_path):
    registry, model = make_registry(tmp_path), ReviewModel()
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(str(tmp_path / "checkpoint.sqlite3")) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        direct = await agent.review(CodeReviewRequest(thread_id="direct", exercise_id=1, language="java",
            code="int x = 1 / 0;", compile_output="Syntax error: expected ;"))
        assert any(item.agent == "correctness" and item.stage == "adaptive" and item.trigger == "none"
                   for item in direct.rag_trace)
        assert not any(item.stage == "retrieve" for item in direct.rag_trace)
        iterative = await agent.review(CodeReviewRequest(thread_id="iterative", exercise_id=1, language="java",
            files=[
                {"path": "src/Main.java", "content": "int x = 1 / 0;"},
                {"path": "src/Helper.java", "content": "class Helper {}"},
            ], run_output="denominator"))
        assert any(item.agent == "correctness" and item.stage == "adaptive" and item.trigger == "iterative"
                   for item in iterative.rag_trace)
        assert any(item.stage == "retrieve" for item in iterative.rag_trace)


# 触发纠错及自检补查，核对来源库、引用前缀及最多两次 self_check。
@pytest.mark.asyncio
async def test_corrective_and_self_rag_are_bounded_and_traceable(tmp_path):
    registry, model = make_registry(tmp_path), ReviewModel(corrective=True, self_check=True)
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(str(tmp_path / "checkpoint.sqlite3")) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        result = await agent.review(CodeReviewRequest(thread_id="corrective-self", exercise_id=1,
            language="java", code="int x = 1 / 0;", run_output="denominator"))
        stages = [(item.agent, item.stage) for item in result.rag_trace]
        assert ("correctness", "corrective") in stages
        assert ("correctness", "self_retrieve") in stages
        assert sum(agent == "correctness" and stage == "self_check" for agent, stage in stages) == 2
        assert {item.knowledge_base for item in result.knowledge_sources} == {"adaptive", "corrective", "self"}
        assert result.diagnoses[0].knowledge_ids[0].startswith("COR-S")
        assert result.diagnoses[0].status == "verified"


# 让假模型引用不存在编号，确认引用被过滤，诊断标为待验证并给出限制。
@pytest.mark.asyncio
async def test_invalid_citation_is_removed_and_finding_is_unverified(tmp_path):
    registry, model = make_registry(tmp_path), ReviewModel(invalid_citation=True)
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(str(tmp_path / "checkpoint.sqlite3")) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        result = await agent.review(CodeReviewRequest(thread_id="bad-cite", exercise_id=1,
            language="java", code="int x = 1 / 0;", run_output="denominator"))
        assert result.diagnoses[0].knowledge_ids == []
        assert result.diagnoses[0].status == "unverified"
        assert "无效" in result.limitations or "依据" in result.limitations


# 更新 adaptive 后仍查询旧快照；验证版本隔离、伪造哈希被拒绝和另外两库独立检索。
@pytest.mark.asyncio
async def test_isolated_indexes_and_pinned_old_snapshot(tmp_path):
    registry = make_registry(tmp_path)
    versions = registry.snapshot_versions()
    paths = {str(registry[mode].store.path) for mode in versions}
    assert len(paths) == 3
    # 先保存旧来源，再更新库；之后固定旧快照验证历史引用仍能被核对。
    old = (await registry["adaptive"].search("denominator", "java", snapshot_version=versions["adaptive"]))[0]
    assert old.knowledge_base == "adaptive"
    assert registry.validate_source(old, versions)
    assert not registry.validate_source(old.model_copy(update={"document_id": "forged"}), versions)
    write_document(tmp_path / "adaptive", "adaptive.md", "null")
    registry["adaptive"].reload()
    assert registry.snapshot_versions()["adaptive"] != versions["adaptive"]
    pinned = await registry["adaptive"].search("denominator", "java", snapshot_version=versions["adaptive"])
    assert pinned[0].excerpt == old.excerpt
    assert registry.validate_source(old, versions)
    assert not registry.validate_source(old, registry.snapshot_versions())
    for mode in ("corrective", "self"):
        result = await registry[mode].search("denominator", "java", snapshot_version=versions[mode])
        assert result[0].knowledge_base == mode
        assert result[0].source == f"{mode}.md"


# 让三个角色输出相同诊断，确认仲裁后的确定性去重只保留一项。
@pytest.mark.asyncio
async def test_duplicate_findings_are_merged_after_arbitration(tmp_path):
    # 重复诊断场景的假模型，覆盖三个角色输出同一问题的情况。
    class DuplicateModel(ReviewModel):
        # 生成可控除零候选：普通假模型只在正确性角色报告；嵌套重复模型让三个角色报告同一问题。
        async def review(self, messages):
            text = str(messages[-1].content)
            self.messages.append(text)
            return CodeReviewResponse(summary="重复问题", diagnoses=[Diagnosis(
                category="runtime", reason="除数可能为零", line=1,
                evidence="第 1 行包含除法表达式", trigger_condition="除数为零时",
                suggested_fix="运算前检查除数", confidence=0.8,
            )])

    registry, model = make_registry(tmp_path), DuplicateModel()
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(str(tmp_path / "checkpoint.sqlite3")) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        result = await agent.review(CodeReviewRequest(thread_id="duplicate", exercise_id=1,
            language="java", code="int x = 1 / 0;", run_output="denominator"))
        assert len(result.diagnoses) == 1
        assert result.diagnoses[0].status == "verified"


# 将候选全部标为有冲突，确认最终状态降级且 confidence 不超过 0.4。
@pytest.mark.asyncio
async def test_arbitrator_conflict_is_marked_unverified(tmp_path):
    # 冲突仲裁场景的假模型，强制把所有候选标成待验证。
    class ConflictModel(ReviewModel):
        # 普通假模型保留全部已有 ID；嵌套冲突模型将全部候选放入 uncertain_ids 以测试降级。
        async def arbitrate(self, candidates):
            return ArbitrationPlan(summary="证据存在冲突", uncertain_ids=[item["id"] for item in candidates])

    registry, model = make_registry(tmp_path), ConflictModel()
    # 使用临时 SQLite 保存真实图状态，模型和检索向量仍是假对象；断言重点是工作流行为。
    async with AsyncSqliteSaver.from_conn_string(str(tmp_path / "checkpoint.sqlite3")) as saver:
        agent = CodeReviewAgent(model, make_memory(model), registry, saver)
        result = await agent.review(CodeReviewRequest(thread_id="conflict", exercise_id=1,
            language="java", code="int x = 1 / 0;", run_output="denominator"))
        assert result.diagnoses[0].status == "unverified"
        assert result.diagnoses[0].confidence <= 0.4
