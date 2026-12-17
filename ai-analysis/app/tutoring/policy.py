"""教学输出的确定性边界：清洗防泄题文本并核验定位/引用，未提供分析时回退受控模板。"""

import re

from app.tutoring.knowledge import QuestionKnowledge
from app.tutoring.schemas import (
    DiagnosisDecision, ErrorType, FeedbackSummary, HintFocus, HintPlan,
    KNOWLEDGE_LABELS, KnowledgePoint, TutoringResponse,
)


# 受控苏格拉底式问题不包含正确代码、具体修复语句或题目答案。
HINT_TEMPLATES = {
    HintFocus.COMPILE: "先定位编译器指出的第一个错误：附近的符号、缩进、声明和类型是否符合语言规则？",
    HintFocus.COMPARE: "选一个失败用例，逐步记录中间状态：实际结果从哪一步开始偏离题目要求？",
    HintFocus.BOUNDARY: "在题目允许的范围内，最小值、空输入或单元素输入会经过哪些分支？",
    HintFocus.CONDITION: "把判断条件成立与不成立的两条路径分别走一遍：是否遗漏了一类允许的输入？",
    HintFocus.TRACE: "手动记录每轮循环前后的状态：更新后是否仍满足你希望保持的不变式？",
    HintFocus.INDEX: "访问集合之前，当前下标是否一定落在有效范围内？首尾位置分别会发生什么？",
    HintFocus.COMPLEXITY: "输入规模扩大十倍时，核心操作大约增加多少次？是否存在重复处理同一部分数据？",
    HintFocus.EXCEPTION: "查看异常发生前的值和对象状态：触发该操作的前提是否始终成立？",
    HintFocus.CONTRACT: "先列出题目的输入范围和输出约定：目前的分支是否覆盖了这些约束？",
    HintFocus.RECURSION: "最小子问题能否停止递归？每次递归是否都向终止条件靠近？",
    HintFocus.NUMERIC: "参与运算的类型和数值范围是什么？整数除法、溢出或精度是否会影响中间结果？",
    HintFocus.SMALL: "构造题目范围内的一个最小例子，先手算再逐步对照程序状态，能否找到第一次差异？",
    HintFocus.STATE: "程序开始以及再次调用时，相关状态从哪里获得初值？是否残留了上一次处理的数据？",
}

DEFAULT_FOCI = {
    ErrorType.SYNTAX: [HintFocus.COMPILE],
    ErrorType.LOGICAL: [HintFocus.COMPARE, HintFocus.TRACE],
    # 边界问题也可能是数值/循环范围；不能默认假定代码在访问数组。
    ErrorType.BOUNDARY: [HintFocus.BOUNDARY, HintFocus.CONDITION],
    ErrorType.PERFORMANCE: [HintFocus.COMPLEXITY, HintFocus.SMALL],
    ErrorType.RUNTIME: [HintFocus.EXCEPTION, HintFocus.SMALL],
    ErrorType.UNKNOWN: [HintFocus.CONTRACT, HintFocus.SMALL],
}
DEFAULT_POINTS = {
    ErrorType.SYNTAX: [KnowledgePoint.SYNTAX],
    ErrorType.LOGICAL: [KnowledgePoint.CONDITIONS, KnowledgePoint.CONTRACT],
    ErrorType.BOUNDARY: [KnowledgePoint.BOUNDS],
    ErrorType.PERFORMANCE: [KnowledgePoint.COMPLEXITY],
    ErrorType.RUNTIME: [KnowledgePoint.EXCEPTIONS],
    ErrorType.UNKNOWN: [KnowledgePoint.CONTRACT],
}

# L3 阶梯提示（连续多次失败）：提供最小反例构造与分步自检引导，仍绝不泄露代码或答案。
L3_SELF_CHECK_TEMPLATES = {
    ErrorType.SYNTAX: "如果把报错行上下各 3 行单独抽出核对括号、分号与类型声明，哪一个符号最先违反语法规则？",
    ErrorType.LOGICAL: "尝试构造一个极简输入（如 1~2 个元素），手算每步变量值并与程序实际中间结果逐行对照，哪一步最早出现偏差？",
    ErrorType.BOUNDARY: "请专门用空输入、单元素和题目允许的最大/最小极值分别手推一遍，程序在哪一个边界上越界或漏判？",
    ErrorType.PERFORMANCE: "估算输入规模翻 10 倍时内层循环或递归调用的增长倍数，能否先排除重复计算或改用更低复杂度的数据结构？",
    ErrorType.RUNTIME: "在异常抛出前一行检查所有除数、下标和空对象引用，哪一个输入会让前置假设失效？",
}


_FENCED_CODE = re.compile(r"```[\s\S]*?```")


def _sanitize_student_text(text: str, max_len: int = 280) -> str:
    """移除模型可能夹带的 Markdown 代码块，避免直接泄露可粘贴答案。"""
    cleaned = _FENCED_CODE.sub("（已省略代码片段，请结合思路自行修改）", text or "")
    cleaned = " ".join(cleaned.split()).strip()
    return cleaned[:max_len]


class TeachingPolicy:
    """校验当前证据、行号和引用，未知输入不开放自由文本兜底。"""

    def normalize(self, decision: DiagnosisDecision, feedback: FeedbackSummary,
                  context: dict, valid_citations: set[str]) -> DiagnosisDecision:
        """固定事实优先于模型分类；不足以支持的代码推断降为 Uncertain。"""
        decision = decision.model_copy(deep=True)
        visible = {f["file_index"]: f["visible_lines"] for f in context["files"]}
        for hint in decision.hints:
            if hint.file_index not in visible or hint.line is None or hint.line > visible.get(hint.file_index, 0):
                hint.file_index = hint.line = None
        decision.knowledge_ids = [i for i in dict.fromkeys(decision.knowledge_ids) if i in valid_citations]
        evidence_ok = {
            "compile_output": feedback.compile_failed,
            "static_check": feedback.static_line is not None,
            "run_output": bool(context["run_output"]) and feedback.failed,
            "failed_case": decision.failed_case_index in {c["index"] for c in context["failed_cases"]},
            "code": any(h.line is not None for h in decision.hints),
            "insufficient": False,
        }[decision.evidence_kind]
        if feedback.compile_failed or feedback.error_type in {ErrorType.PERFORMANCE, ErrorType.BOUNDARY, ErrorType.RUNTIME}:
            decision.error_type = feedback.error_type
        elif feedback.failed:
            # 断言失败还可以细分成边界/逻辑，但模型不能将已失败的作业宣告通过。
            if decision.error_type not in {ErrorType.LOGICAL, ErrorType.BOUNDARY, ErrorType.PERFORMANCE, ErrorType.RUNTIME} or not evidence_ok:
                decision.error_type = ErrorType.LOGICAL
        elif feedback.passed:
            decision.error_type = ErrorType.NONE
        elif not evidence_ok or decision.confidence < 0.55 or decision.error_type not in DEFAULT_FOCI:
            decision.error_type = ErrorType.UNKNOWN
        if decision.error_type == ErrorType.UNKNOWN:
            # 未获证据支持的具体位置、动作与分析不应作为确诊向学生展示。
            decision.hints = []
            decision.knowledge_points = []
            decision.knowledge_ids = []
            decision.error_analysis = ""
            decision.root_cause = ""
            decision.modification_hints = []
        return decision

    def render(self, decision: DiagnosisDecision, feedback: FeedbackSummary,
               question: QuestionKnowledge | None, hint_level: int = 1) -> TutoringResponse:
        """所有对外字符串均来自常量或数字位置，模型 public_reason 不进入响应。"""
        if feedback.passed:
            return TutoringResponse(status="pass", error_type=ErrorType.NONE,
                hint_suggestions=["当前提供的沙箱测试已通过；你能再设计一个题目范围内的边界用例检查思路吗？"],
                knowledge_points=[KNOWLEDGE_LABELS[KnowledgePoint.CONTRACT]],
                encouragement="继续主动验证边界，你会更有把握地解释自己的程序。")
        kind = decision.error_type
        hints = []
        if kind != ErrorType.UNKNOWN and (
            decision.error_analysis.strip() or decision.root_cause.strip() or decision.modification_hints
        ):
            analysis = _sanitize_student_text(decision.error_analysis, 260)
            cause = _sanitize_student_text(decision.root_cause, 300)
            if analysis:
                hints.append(f"报错分析：{analysis}")
            if cause:
                hints.append(f"错误原因：{cause}")
            for raw_hint in decision.modification_hints:
                cleaned_hint = _sanitize_student_text(raw_hint, 260)
                if cleaned_hint and len(hints) < 3:
                    formatted = f"修改提示：{cleaned_hint}"
                    if formatted not in hints:
                        hints.append(formatted)
            if hint_level >= 3 and kind in L3_SELF_CHECK_TEMPLATES and len(hints) < 3:
                hints.append(L3_SELF_CHECK_TEMPLATES[kind])
        if not hints:
            plans = decision.hints or [HintPlan(focus=f) for f in DEFAULT_FOCI.get(kind, DEFAULT_FOCI[ErrorType.UNKNOWN])]
            # 编译反馈不能被模型改写成循环/复杂度建议；确定性分类也保留一个直接相关的提示。
            primary = DEFAULT_FOCI.get(kind, DEFAULT_FOCI[ErrorType.UNKNOWN])[0]
            if primary not in {p.focus for p in plans}:
                plans = [HintPlan(focus=primary), *plans][:3]
            for plan in plans[:3]:
                location = f"观察第 {plan.file_index + 1} 个文件第 {plan.line} 行附近：" if plan.file_index is not None and plan.line else ""
                text = location + HINT_TEMPLATES[plan.focus]
                if text not in hints:
                    hints.append(text)
            if hint_level >= 3 and kind in L3_SELF_CHECK_TEMPLATES:
                l3_hint = L3_SELF_CHECK_TEMPLATES[kind]
                if l3_hint not in hints:
                    hints = [*hints[:2], l3_hint]
        points = list(dict.fromkeys([*DEFAULT_POINTS.get(kind, []),
            *(question.knowledge_points if question else []), *decision.knowledge_points]))[:4]
        if kind == ErrorType.UNKNOWN:
            hints = ["目前证据不足：能否提供题目约束，以及一个包含输入、期望输出和实际输出的失败用例？", *hints][:3]
        encouragement = (
            "你已经尝试了多轮排查，试着用最小反例缩小范围，问题很快就能水落石出。" if hint_level >= 3
            else "结合上一轮思路再聚焦关键分支，你正在一步步逼近根因。" if hint_level == 2
            else "先找到一个最小差异，再验证自己的想法；每一步排查都在帮助你理解程序。"
        )
        return TutoringResponse(status="inconclusive" if kind == ErrorType.UNKNOWN else "fail",
            error_type=kind, hint_suggestions=hints, knowledge_points=[KNOWLEDGE_LABELS[p] for p in points],
            encouragement=encouragement)

    @staticmethod
    def unavailable(kind: ErrorType) -> TutoringResponse:
        """故障不冒充诊断成功；返回可立即采取的排查动作，仍不提供答案。"""
        return TutoringResponse(status="error", error_type=kind,
            hint_suggestions=["暂时无法完成 AI 诊断。先保留首个失败用例的输入、期望输出、实际输出和错误位置，再重试审核。"],
            knowledge_points=[], encouragement="你已经积累了排查线索，服务恢复后可以继续逐步验证。")
