"""把内部诊断决策与面向学生的五字段响应分开，禁止直接透传模型文字。"""

from enum import StrEnum
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, model_validator


# 分类统一使用有限集合；服务故障与无法确认的问题也有明确类型。
class ErrorType(StrEnum):
    SYNTAX = "Syntax Error"
    LOGICAL = "Logical Error"
    BOUNDARY = "Boundary Error"
    PERFORMANCE = "Performance Issue"
    RUNTIME = "Runtime Error"
    UNKNOWN = "Uncertain"
    NONE = "None"
    SERVICE = "Service Unavailable"
    TIMEOUT = "Model Timeout"
    OUTPUT = "Model Output Error"


# 模型只能选择知识点编号；对外名称来自服务端目录，不能在名称中夹带答案。
class KnowledgePoint(StrEnum):
    SYNTAX = "syntax"
    CONDITIONS = "conditions"
    LOOP = "loop_invariant"
    INPUT = "input_domain"
    BOUNDS = "boundary_conditions"
    INDEX = "index_range"
    COMPLEXITY = "complexity"
    EXCEPTIONS = "exceptions"
    TYPES = "numeric_types"
    DIVISION = "integer_division"
    PRECISION = "numeric_precision"
    RECURSION = "recursion"
    SEARCH = "search"
    SORT = "sorting"
    HASH = "hashing"
    IO = "input_output"
    STATE = "state_initialization"
    CONTRACT = "test_contract"


KNOWLEDGE_LABELS = {
    KnowledgePoint.SYNTAX: "语法与编译错误定位", KnowledgePoint.CONDITIONS: "条件判断与分支覆盖",
    KnowledgePoint.LOOP: "循环状态与循环不变式", KnowledgePoint.INPUT: "输入约束与有效输入范围",
    KnowledgePoint.BOUNDS: "边界条件", KnowledgePoint.INDEX: "下标范围与集合访问",
    KnowledgePoint.COMPLEXITY: "时间复杂度与规模增长", KnowledgePoint.EXCEPTIONS: "异常触发条件",
    KnowledgePoint.TYPES: "数值类型与溢出", KnowledgePoint.DIVISION: "整数除法语义",
    KnowledgePoint.PRECISION: "浮点精度与比较", KnowledgePoint.RECURSION: "递归终止条件",
    KnowledgePoint.SEARCH: "查找范围与查找不变式", KnowledgePoint.SORT: "排序与比较规则",
    KnowledgePoint.HASH: "哈希与重复元素处理", KnowledgePoint.IO: "输入解析与输出格式",
    KnowledgePoint.STATE: "状态初始化与多次调用", KnowledgePoint.CONTRACT: "题目约束与测试契约",
}


# 提示关注点是有限的教学动作，既能定位问题，也无法表达整段替换代码。
class HintFocus(StrEnum):
    COMPILE = "compile_location"
    COMPARE = "compare_expected"
    BOUNDARY = "boundary"
    CONDITION = "condition"
    TRACE = "trace_state"
    INDEX = "index_range"
    COMPLEXITY = "complexity"
    EXCEPTION = "exception_trigger"
    CONTRACT = "input_contract"
    RECURSION = "recursion_base"
    NUMERIC = "numeric_semantics"
    SMALL = "small_example"
    STATE = "initial_state"


_HINT_FOCUS_ALIASES = {
    "syntax": HintFocus.COMPILE.value,
    "compile": HintFocus.COMPILE.value,
    "conditions": HintFocus.CONDITION.value,
    "loop": HintFocus.TRACE.value,
    "loop_invariant": HintFocus.TRACE.value,
    "boundary_conditions": HintFocus.BOUNDARY.value,
    "input_domain": HintFocus.CONTRACT.value,
    "input_output": HintFocus.CONTRACT.value,
    "test_contract": HintFocus.CONTRACT.value,
    "exceptions": HintFocus.EXCEPTION.value,
    "numeric_types": HintFocus.NUMERIC.value,
    "integer_division": HintFocus.NUMERIC.value,
    "numeric_precision": HintFocus.NUMERIC.value,
    "recursion": HintFocus.RECURSION.value,
    "state_initialization": HintFocus.STATE.value,
}
_VALID_HINT_FOCI = {item.value for item in HintFocus}
_VALID_KNOWLEDGE_POINTS = {item.value for item in KnowledgePoint}


# 内部提示计划只含关注点和数字位置；不允许自由文本 suggested_fix/code/example。
class HintPlan(BaseModel):
    model_config = ConfigDict(extra="forbid")
    focus: HintFocus
    file_index: int | None = Field(default=None, ge=0, le=19)
    line: int | None = Field(default=None, ge=1)


# 一次模型调用同时完成诊断与下一动作选择，不再分别调用检索评分/自检/仲裁模型。
class DiagnosisDecision(BaseModel):
    model_config = ConfigDict(extra="forbid")
    action: Literal["finish", "search_knowledge"] = "finish"
    error_type: ErrorType = ErrorType.UNKNOWN
    confidence: float = Field(default=0, ge=0, le=1)
    evidence_kind: Literal["compile_output", "run_output", "failed_case", "static_check", "code", "insufficient"] = "insufficient"
    failed_case_index: int | None = Field(default=None, ge=0, le=19)
    hints: list[HintPlan] = Field(default_factory=list, max_length=3)
    knowledge_points: list[KnowledgePoint] = Field(default_factory=list, max_length=4)
    knowledge_ids: list[str] = Field(default_factory=list, max_length=4)
    query: str = Field(default="", max_length=180)
    # 面向学生的受控诊断解释与修改引导（后端会进行代码块清洗与防泄题核验）。
    error_analysis: str = Field(default="", max_length=260)
    root_cause: str = Field(default="", max_length=300)
    modification_hints: list[str] = Field(default_factory=list, max_length=3)
    # 只记录简短的公开证据说明，不要求、也不保存隐藏思维链；此字段不返回学生。
    public_reason: str = Field(default="", max_length=180)

    @model_validator(mode="before")
    @classmethod
    def clamp_model_fields(cls, data):
        """对模型偶发超长文本或多余列表项做安全截断，避免整次诊断因字数略超触发 Model Output Error。"""
        if not isinstance(data, dict):
            return data
        clamped = dict(data)
        for field_name, max_len in (("query", 180), ("error_analysis", 260), ("root_cause", 300), ("public_reason", 180)):
            val = clamped.get(field_name)
            if isinstance(val, str) and len(val) > max_len:
                clamped[field_name] = val[:max_len]
        for list_field, limit in (("hints", 3), ("knowledge_points", 4), ("knowledge_ids", 4), ("modification_hints", 3)):
            val = clamped.get(list_field)
            if isinstance(val, list):
                items = val[:limit]
                if list_field == "hints":
                    normalized_hints = []
                    for item in items:
                        if isinstance(item, dict):
                            item = dict(item)
                            raw_focus = item.get("focus")
                            if isinstance(raw_focus, str):
                                mapped = _HINT_FOCUS_ALIASES.get(raw_focus, raw_focus)
                                if mapped not in _VALID_HINT_FOCI:
                                    continue
                                item["focus"] = mapped
                            if item.get("line") is not None and isinstance(item.get("line"), int) and item["line"] < 1:
                                item["line"] = None
                        normalized_hints.append(item)
                    items = normalized_hints
                elif list_field == "knowledge_points":
                    items = [item for item in items if isinstance(item, str) and item in _VALID_KNOWLEDGE_POINTS]
                elif list_field == "modification_hints":
                    items = [item[:260] if isinstance(item, str) else item for item in items]
                clamped[list_field] = items
        conf = clamped.get("confidence")
        if isinstance(conf, (int, float)):
            clamped["confidence"] = max(0.0, min(1.0, float(conf)))
        return clamped

    @model_validator(mode="after")
    def action_needs_query(self):
        if self.action == "search_knowledge" and not self.query.strip():
            raise ValueError("search_knowledge requires a query")
        return self


# 新教学接口严格只有这五个字段；error 表示服务失败，inconclusive 表示证据不足，blocked 表示考试禁用。
class TutoringResponse(BaseModel):
    model_config = ConfigDict(extra="forbid")
    status: Literal["fail", "pass", "inconclusive", "blocked", "error"]
    error_type: ErrorType
    hint_suggestions: list[str] = Field(min_length=1, max_length=3)
    knowledge_points: list[str] = Field(default_factory=list, max_length=4)
    encouragement: str


# 反馈归一化结果不含原始堆栈，避免将任意日志文本直接用于学生提示。
class FeedbackSummary(BaseModel):
    error_type: ErrorType = ErrorType.UNKNOWN
    failed: bool = False
    passed: bool = False
    compile_failed: bool = False
    static_file: int | None = None
    static_line: int | None = None
    notes: list[str] = Field(default_factory=list)
