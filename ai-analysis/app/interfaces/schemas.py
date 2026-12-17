"""FastAPI 服务对外暴露的请求和响应数据结构。"""
# 对外数据契约：声明请求限制和响应字段，使调用方不必解析模型自然语言。

from typing import Literal

from pydantic import BaseModel, Field, HttpUrl, model_validator

from app.knowledge.schemas import KnowledgeSource


# 模型图片输入：URL 或 data URL 及图片细节档位，最多由请求层限制八张。
class ImageInput(BaseModel):
    url: HttpUrl | str = Field(description="HTTP(S) URL or a data URL")
    detail: Literal["low", "high", "original", "auto"] = "auto"


# 已有失败用例证据：输入、期望输出与实际输出；Agent 不会重新执行该用例。
class FailedCase(BaseModel):
    input: str = Field(default="", max_length=10_000)
    expected: str = Field(default="", max_length=10_000)
    actual: str = Field(default="", max_length=10_000)


# 多文件源码项：路径、内容和 changed 标记；changed 当前不表示只审核变化行。
class SourceFile(BaseModel):
    path: str = Field(min_length=1, max_length=500)
    content: str = Field(max_length=120_000)
    changed: bool = True


# 沙箱回传的结构化事实；本服务只读取反馈，不执行学生代码、不把日志文字当作执行状态。
class SandboxFeedback(BaseModel):
    verdict: Literal["unknown", "passed", "compile_failed", "assertion_failed", "timeout", "runtime_error"] = "unknown"
    exception_type: str = Field(default="", max_length=120)
    exit_code: int | None = None
    duration_ms: float | None = Field(default=None, ge=0)
    passed_tests: int | None = Field(default=None, ge=0)
    total_tests: int | None = Field(default=None, ge=0)

    # 明确矛盾的统计直接拒绝，避免把失败作业标为通过。
    @model_validator(mode="after")
    def consistent_test_counts(self):
        if self.verdict == "passed" and self.total_tests == 0:
            raise ValueError("passed verdict requires at least one test when counts are supplied")
        if self.total_tests is not None and self.passed_tests is not None:
            if self.passed_tests > self.total_tests:
                raise ValueError("passed_tests cannot exceed total_tests")
            if self.verdict == "passed" and self.passed_tests != self.total_tests:
                raise ValueError("passed verdict contradicts test counts")
        if self.verdict == "passed" and self.exit_code not in (None, 0):
            raise ValueError("passed verdict contradicts exit_code")
        return self


# 审核输入：身份/会话、源码、题目、执行证据、调用链与可选图片。
class CodeReviewRequest(BaseModel):
    # thread_id 决定恢复哪一条已经持久化的 LangGraph 会话。
    # 请求编号用于结果关联，thread_id 用于持久化会话；两者都不自动实现用户授权或幂等。
    request_id: str | None = None
    thread_id: str | None = None
    student_id: int | None = None
    exercise_id: int
    question_id: int | None = None
    language: str = Field(min_length=1, max_length=32)
    # 允许单段源码或多文件；Field 限制单字段，跨字段的总量约束在下方验证器处理。
    code: str = Field(default="", max_length=120_000)
    source_path: str = Field(default="submission", max_length=500)
    files: list[SourceFile] = Field(default_factory=list, max_length=20)
    revision: str | None = Field(default=None, max_length=200)
    call_chain: list[str] = Field(default_factory=list, max_length=30)
    # 调用方提供的已有执行证据；审核模式不会自己生成新的运行输出。
    compile_output: str = Field(default="", max_length=30_000)
    run_output: str = Field(default="", max_length=30_000)
    question_content: str = Field(default="", max_length=30_000)
    failed_cases: list[FailedCase] = Field(default_factory=list, max_length=20)
    images: list[ImageInput] = Field(default_factory=list, max_length=8)
    # 新增可选字段；旧 Java/测试调用只传 compile_output 等字段仍然有效。
    sandbox_feedback: SandboxFeedback = Field(default_factory=SandboxFeedback)
    scene_mode: Literal["practice", "exam"] = "practice"

    # 验证跨字段约束：必须有源码或文件、路径不能重复、总大小和调用链单项长度不得越界。
    @model_validator(mode="after")
    def require_code_or_files(self):
        if not self.code and not self.files:
            raise ValueError("code or files is required")
        if len({item.path for item in self.files}) != len(self.files):
            raise ValueError("files must have unique paths")
        if sum(len(item.content) for item in self.files) > 300_000:
            raise ValueError("files exceed the total size limit")
        if any(len(item) > 500 for item in self.call_chain):
            raise ValueError("call_chain entry is too long")
        return self


# 一条可定位的诊断：原因、依据、触发条件、修复方案及角色/知识引用；状态并非运行验证结论。
class Diagnosis(BaseModel):
    line: int | None = None
    end_line: int | None = None
    file_path: str = ""
    category: str
    reason: str
    evidence: str = ""
    trigger_condition: str = ""
    suggested_fix: str = ""
    severity: Literal["HIGH", "MEDIUM", "LOW"] = "MEDIUM"
    # 待验证状态默认开启；confidence 是模型/工作流字段，不是经统计校准的概率。
    status: Literal["verified", "unverified"] = "unverified"
    confidence: float = Field(default=0.5, ge=0, le=1)
    agent: str = ""
    knowledge_ids: list[str] = Field(default_factory=list)


# 改进建议：优先级、行动、示例以及生成角色和引用来源。
class Suggestion(BaseModel):
    priority: Literal["HIGH", "MEDIUM", "LOW"]
    action: str
    example: str = ""
    agent: str = ""
    knowledge_ids: list[str] = Field(default_factory=list)


# 检索过程记录：角色、阶段、触发原因、库/快照和引用，供调用方追溯分支。
class RagTrace(BaseModel):
    agent: str
    stage: str
    trigger: str
    knowledge_base: str = ""
    snapshot_version: str = ""
    citation_ids: list[str] = Field(default_factory=list)
    detail: str = ""


# 统一审核结果：聚合诊断/建议，并携带会话、源码版本、知识版本和过程证据。
class CodeReviewResponse(BaseModel):
    # 使用结构化响应，避免 Java 调用方依赖模型返回的自然语言格式。
    summary: str
    diagnoses: list[Diagnosis] = Field(default_factory=list)
    suggestions: list[Suggestion] = Field(default_factory=list)
    tests_to_try: list[str] = Field(default_factory=list)
    limitations: str = ""
    thread_id: str = ""
    review_id: str = ""
    review_mode: Literal["static_analysis"] = "static_analysis"
    # 这些来源和版本由工作流最终汇总，用于重现本轮知识依据。
    knowledge_sources: list[KnowledgeSource] = Field(default_factory=list)
    code_version: str = ""
    knowledge_versions: dict[str, str] = Field(default_factory=dict)
    rag_trace: list[RagTrace] = Field(default_factory=list)
    agent_count: int = 1

