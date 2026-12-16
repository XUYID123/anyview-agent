"""独立编译并运行原创 Java/C++ 夹具；不接受上传代码或任意数据集路径。"""
import json
from pathlib import Path
import re
import shutil
import subprocess

import pytest

from app.evaluation.dataset import build_dataset

# 只读取本项目生成器中编写的固定夹具，不执行用户提交到审核接口的源码。
CASES, _ = build_dataset()
BY_ID = {case["id"]: case for case in CASES}
JAVA = shutil.which("java")
JAVAC = shutil.which("javac")
CPP = shutil.which("g++")


def cpp_harness_source(code, assertions):
    """固定 C++ 契约用例用返回码报告失败，避免 assert/abort 弹出 Windows 系统窗口。"""
    # 只替换测试入口中的运行时 assert；静态类型约束 static_assert 保持原样。
    checks = re.sub(r"\bassert\s*\(", "ANYVIEW_CHECK(", assertions)
    return code + """
#include <iostream>
#include <type_traits>
#include <climits>
#ifdef _WIN32
#define NOMINMAX
#include <windows.h>
#endif
// 测试断言失败是预期结果，打印证据并返回非零码，不调用 abort。
#define ANYVIEW_CHECK(condition) do { if (!(condition)) { \\
    std::cerr << "fixture assertion failed: " << #condition << '\\n'; return 1; \\
} } while (false)
int main() {
#ifdef _WIN32
    // 只作用于这个临时测试进程，不修改系统设置，也不影响用户其他应用。
    SetErrorMode(SEM_FAILCRITICALERRORS | SEM_NOGPFAULTERRORBOX);
#endif
""" + checks + "\n}\n"


def execute_fixture(tmp_path, case_id, assertions):
    """构建本地测试入口；保留编译/运行记录，超时会使测试失败而非挂住。"""
    case = BY_ID[case_id]
    code = case["request"]["code"]
    language = case["request"]["language"]
    if language == "java":
        if not JAVA or not JAVAC:
            pytest.skip("本机未安装 Java 编译器与运行时")
        source = tmp_path / "Harness.java"
        # 与题设相同，测试入口和 Solution/Counter 在同一个包中。
        source.write_text(code + "\npublic class Harness { public static void main(String[] args) throws Exception {\n"
                          + assertions + "\n} }\n", encoding="utf-8")
        compile_command = [JAVAC, "-encoding", "UTF-8", "--release", "17", str(source)]
        run_command = [JAVA, "-cp", str(tmp_path), "Harness"]
    else:
        if not CPP:
            pytest.skip("本机未安装 g++")
        source = tmp_path / "harness.cpp"
        source.write_text(cpp_harness_source(code, assertions), encoding="utf-8")
        binary = tmp_path / "harness.exe"
        compile_command = [CPP, "-std=c++17", "-O0", str(source), "-o", str(binary)]
        run_command = [str(binary)]
    # shell=False 防止路径和源码被当作 shell 指令；编译器输出不伪装为审核接口证据。
    compiled = subprocess.run(compile_command, cwd=tmp_path, capture_output=True, text=True,
                              encoding="utf-8", errors="replace", timeout=40)
    record = {"case_id": case_id, "compile": {"command": compile_command, "exit_code": compiled.returncode,
                                              "stdout": compiled.stdout, "stderr": compiled.stderr}}
    executed = None
    if compiled.returncode == 0:
        executed = subprocess.run(run_command, cwd=tmp_path, capture_output=True, text=True,
                                  encoding="utf-8", errors="replace", timeout=20)
        record["run"] = {"command": run_command, "exit_code": executed.returncode,
                         "stdout": executed.stdout, "stderr": executed.stderr}
    (tmp_path / "oracle_execution.json").write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
    return compiled, executed


def assertions_for(question, boundary=False):
    """断言直接对应题目契约，覆盖空值、范围、对象独立性和 join 后计数。"""
    if question == 1:
        return ("if (Solution.divide(Integer.MIN_VALUE, -1) != 2147483648L) throw new AssertionError();\n"
                "if (Solution.divide(7,-3) != -2L) throw new AssertionError();\n"
                "try { Solution.divide(1,0); throw new AssertionError(); } catch (IllegalArgumentException expected) {}")
    if question == 2:
        return ("if (Solution.sum(new int[]{Integer.MAX_VALUE,Integer.MAX_VALUE}) != 4294967294L) throw new AssertionError();\n"
                "if (Solution.sum(new int[]{7}) != 7 || Solution.sum(new int[]{}) != 0) throw new AssertionError();\n"
                "try { Solution.sum(null); throw new AssertionError(); } catch (IllegalArgumentException expected) {}")
    if question == 3:
        count = 125000 if boundary else 1000
        return (f"Counter counter = new Counter(); Thread[] threads = new Thread[8];\n"
                f"for (int t=0; t<threads.length; t++) {{ threads[t] = new Thread(() -> {{ for(int i=0;i<{count};i++) counter.increment(); }}); threads[t].start(); }}\n"
                f"for(Thread thread:threads) thread.join(); if(counter.current() != {count * 8}) throw new AssertionError();")
    if question == 8:
        return ("static_assert(std::is_same_v<decltype(echo(std::string{})),std::string>);\n"
                "assert(echo(\"\").empty()); std::string result; { std::string input(1000,'x'); result=echo(input); input[0]='y'; }\n"
                "assert(result == std::string(1000,'x'));")
    return ("assert(!maximum({}).has_value()); assert(maximum({-7,-2,-9}) == -2);\n"
            "std::vector<int> data{INT_MIN, INT_MAX}; auto before=data; assert(maximum(data)==INT_MAX); assert(data==before);")


@pytest.mark.parametrize("question", [1, 2, 3, 8, 9])
@pytest.mark.parametrize("scenario", ["normal-correct", "boundary-edge"])
def test_compiled_correct_fixtures(tmp_path, question, scenario):
    """正确和边界夹具编译成功、行为符合题意；并发只核对题设要求的最终值。"""
    compiled, executed = execute_fixture(tmp_path, f"q{question:02}-{scenario}", assertions_for(question, scenario.startswith("boundary")))
    assert compiled.returncode == 0, compiled.stderr
    assert executed.returncode == 0, executed.stderr


@pytest.mark.parametrize("question,variant", [(1,1),(1,2),(1,3),(2,1),(2,2),(2,3),(8,3),(9,1),(9,3)])
def test_compiled_safe_counterexamples(tmp_path, question, variant):
    """可确定的错误变体必须违背断言；不运行悬垂引用、越界等未定义行为变体。"""
    compiled, executed = execute_fixture(tmp_path, f"q{question:02}-incorrect-{variant}", assertions_for(question))
    assert compiled.returncode == 0, compiled.stderr
    assert executed.returncode != 0, "错误夹具未被契约断言识别"


@pytest.mark.parametrize("question", [1, 3, 8])
def test_compiled_syntax_error_labels(tmp_path, question):
    """未定义标识符或缺少分号的异常夹具应在实际编译阶段失败。"""
    compiled, executed = execute_fixture(tmp_path, f"q{question:02}-exception-failure", assertions_for(question))
    assert compiled.returncode != 0
    assert executed is None


def test_java_null_exception_contract(tmp_path):
    """实际 null 输入抛错类型不同于题目要求，验证此异常标签。"""
    compiled, executed = execute_fixture(tmp_path, "q02-exception-failure", assertions_for(2))
    assert compiled.returncode == 0, compiled.stderr
    assert executed.returncode != 0
    assert "NullPointerException" in executed.stderr
