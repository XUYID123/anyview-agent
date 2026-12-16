"""解析已有沙箱证据并进行有限 Python 语法检查，绝不执行用户源码。"""

import ast
import re

from app.interfaces.schemas import CodeReviewRequest
from app.tutoring.schemas import ErrorType, FeedbackSummary


class SandboxFeedbackParser:
    """保留结构化 verdict 的优先级；旧日志只依据明确错误标记推断。"""

    def parse(self, request: CodeReviewRequest) -> FeedbackSummary:
        """编译错误优先于运行错误；Python AST 只检查语法，不代表代码正确。"""
        result = FeedbackSummary()
        verdict = request.sandbox_feedback.verdict
        # 编译器成功日志中的 '0 errors' 不应被 'error' 子串误判。
        compile_error = bool(re.search(
            r"SyntaxError|IndentationError|TabError|(?:^|\n)[^\n]*\b(?:fatal )?error\s*:|错误\s*[:：]",
            request.compile_output, re.I,
        ))
        if verdict == "compile_failed" or (verdict == "unknown" and compile_error):
            result.failed = result.compile_failed = True
            result.error_type = ErrorType.SYNTAX
        # 限制 AST 输入大小；其工作在线程中完成，未检查的大文件必须留下说明。
        if request.language.lower() in {"python", "py", "python3"}:
            files = [(f.path, f.content) for f in request.files] or [(request.source_path, request.code)]
            for index, (path, content) in enumerate(files):
                if len(content) > 50_000:
                    result.notes.append(f"static_check_skipped:file={index}")
                    continue
                try:
                    ast.parse(content, filename=path)
                except SyntaxError as error:
                    result.failed = result.compile_failed = True
                    result.error_type = ErrorType.SYNTAX
                    result.static_file, result.static_line = index, error.lineno
                    break
                except (ValueError, RecursionError):
                    result.notes.append(f"static_check_incomplete:file={index}")
        if not result.compile_failed:
            output = request.run_output + "\n" + request.sandbox_feedback.exception_type
            # 明确 passed 时，stdout 中打印的异常名称不能被当成真实异常；失败用例仍能推翻 passed。
            heuristic = verdict == "unknown"
            timeout = verdict == "timeout" or (heuristic and bool(re.search(
                r"time limit exceeded|timed? out|\bTLE\b|运行超时|执行超时", output, re.I))
            )
            boundary = verdict != "passed" and bool(re.search(r"IndexError|(?:Array|String)IndexOutOfBoundsException|out of range", output, re.I))
            runtime = verdict == "runtime_error" or (heuristic and bool(re.search(
                r"ZeroDivisionError|ValueError|TypeError|KeyError|NullPointerException|ArithmeticException|Traceback \(most recent call last\)", output)))
            assertion = verdict == "assertion_failed" or bool(request.failed_cases) or (heuristic and bool(re.search(r"AssertionError|assertion failed", output, re.I)))
            if timeout:
                result.failed, result.error_type = True, ErrorType.PERFORMANCE
            elif boundary:
                result.failed, result.error_type = True, ErrorType.BOUNDARY
            elif runtime:
                result.failed, result.error_type = True, ErrorType.RUNTIME
            elif assertion:
                result.failed, result.error_type = True, ErrorType.LOGICAL
            elif request.sandbox_feedback.exit_code not in (None, 0):
                result.failed, result.error_type = True, ErrorType.RUNTIME
        # 仅明确的沙箱通过状态允许 pass；无报错/静态检查通过不能证明测试已通过。
        result.passed = verdict == "passed" and not result.failed
        if result.passed:
            result.error_type = ErrorType.NONE
        elif verdict == "passed":
            result.notes.append("sandbox_pass_contradicted_by_failure_evidence")
        return result
