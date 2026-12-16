"""构造原创题目和有明确契约的答案变体；期望标签不发送给被评估 Agent。"""
import json
import re
from difflib import SequenceMatcher
from pathlib import Path
from textwrap import dedent

from app.settings import SERVICE_ROOT

VERSION = "anyview-review-v1"


def build_dataset():
    """每题 normal/incorrect×3/boundary/exception；另建接口非法入参集。"""
    cases = []
    def question(number, title, language, contract, good, wrongs, exceptional, path, boundary, files=False):
        """题目契约限制合法输入，防止评分把题目之外的假设算作确定错误。"""
        exercise_id = 910000 + number
        def add(scenario, variant, code, issues, note="", compile_output="", failed_cases=None):
            source = dedent(code).strip() + "\n"
            if language == "python":
                # 夹具注释只说明通用职责，不能把错误标签或修复答案泄露给被测模型。
                source = re.sub(r"(?m)^(\s*)#.*$", r"\1# 按题目契约处理输入和返回结果。", source)
            payload = {"exercise_id": exercise_id, "question_id": number, "student_id": 990001,
                       "language": language, "question_content": title + "\n" + contract
                           + "\n题目前提：这是由测试框架合法调用的函数/类片段，不要求main；Java调用方在同一包。只按已声明的输入范围和契约审核，不猜测外部调用限制。",
                       "source_path": path, "code": source, "revision": VERSION,
                       "compile_output": compile_output, "run_output": "", "failed_cases": failed_cases or []}
            if scenario == "boundary":
                # 边界关注点属于接口题目输入，不能只改评估标签却发送与normal完全相同的请求。
                focus = ["MIN_VALUE/-1、0/1、负数商和b=0", "空数组、单元素、极端int求和与null",
                    "零次调用、多个线程交错与总调用次数1000000", "空列表、重复目标值和None",
                    "n=0、n=500、n=True和负数", "显式空列表、连续省略参数调用与非法items类型",
                    "空列表、全负、连续负值、零和重复正数", "空字符串、临时输入和原输入销毁后访问返回值",
                    "空向量、单个INT_MIN和全负数组", "姓名含单引号、Unicode和类似SQL注入的字符串"]
                payload['question_content'] += "\n本轮重点检查边界输入：" + focus[number-1] + "。"
            if files:
                payload["files"] = [{"path": path, "content": source, "changed": True},
                    {"path": "service.py", "content": "from db import find_user\n\ndef lookup(connection, name):\n    # 调用数据库查询，保持返回值语义。\n    return find_user(connection, name)\n", "changed": False}]
                payload["code"] = ""
                payload["call_chain"] = ["service.lookup", "db.find_user", "connection.execute"]
            issue_specs = []
            # 原创错误由正确版本变更而来，记录变更行区间用于定位评分；删除行对应邻近访问处。
            expected_text = dedent(good).strip()
            if language == 'python':
                expected_text=re.sub(r"(?m)^(\s*)#.*$",r"\1# 按题目契约处理输入和返回结果。",expected_text)
            expected_source = expected_text.splitlines()
            actual_source = source.splitlines()
            ranges = []
            for tag, _, _, start, end in SequenceMatcher(None, expected_source, actual_source).get_opcodes():
                if tag != "equal":
                    ranges.append([max(1,start+1), max(start+1,end)])
            for issue_id, terms in issues:
                issue_specs.append({"id": issue_id, "description": terms[0], "patterns": terms[1:],
                    "file_path": path, "line_ranges":ranges, "severity": "HIGH", "critical": True})
            cases.append({"id": f"q{number:02d}-{scenario}-{variant}", "question": number, "title": title,
                "scenario": scenario, "variant": variant, "request": payload,
                "oracle": {"expected_http_status": 200, "issues": issue_specs,
                    "accepted_behavior": note or "满足题目全部契约；可以提出非阻断性建议，但不得捏造确定错误。",
                    "evidence_origin": "原创合成夹具；失败用例/编译输出如有提供均为静态推导的模拟证据，不是实测记录。"}})
        add("normal", "correct", good, [])
        for index, (code, issue_id, terms, note) in enumerate(wrongs, 1):
            add("incorrect", str(index), code, [(issue_id, terms)], note)
        add("boundary", "edge", good, [], boundary)
        code, issue_id, terms, note, compiler = exceptional
        add("exception", "failure", code, [(issue_id, terms)], note, compiler)

    # Java 除法先扩宽类型；约定零除数抛业务参数异常。
    java_div = """class Solution {
        static long divide(int a, int b) {
            if (b == 0) throw new IllegalArgumentException("zero divisor");
            return (long) a / b;
        }
    }"""
    question(1, "Java 安全整数除法", "java",
        "实现 divide(int a,int b)，返回数学商向零截断后的 long。b=0 必须抛 IllegalArgumentException；支持所有 int，包括 MIN_VALUE/-1。不得要求返回浮点商。",
        java_div, [
            (java_div.replace("(long) a / b", "a / b"), "division_overflow", ["MIN_VALUE/-1 在 int 除法阶段溢出", "溢出|overflow", "int|MIN_VALUE|最小"], "a=MIN_VALUE,b=-1 应为 2147483648，当前先按 int 除法。"),
            (java_div.replace('if (b == 0) throw new IllegalArgumentException("zero divisor");', ''), "zero_contract", ["零除数异常不符合契约", "除零|除数.*零|zero|ArithmeticException", "IllegalArgumentException|检查|校验|契约"], "b=0 需要明确业务异常。"),
            (java_div.replace("(long) a / b", "(long) b / a"), "reversed_operands", ["除法操作数反了", "反|颠倒|顺序|revers|b / a", "除|divid"], "a=9,b=2 应为4，当前为0。")],
        (java_div.replace("(long) a / b", "(long) a / divisor"), "undefined_symbol", ["使用未声明 divisor", "divisor|未声明|未定义|cannot find symbol", "编译|compile|symbol"], "修正变量名，不应继续凭空诊断运行结果。", "error: cannot find symbol: variable divisor"),
        "Solution.java", "检查 MIN_VALUE/-1、0/1、负数商及零除数分支；代码已覆盖，不能误报 long 返回仍然 int 溢出。")

    java_sum = """class Solution {
        static long sum(int[] values) {
            if (values == null) throw new IllegalArgumentException("null array");
            long result = 0;
            for (int i = 0; i < values.length; i++) result += values[i];
            return result;
        }
    }"""
    question(2, "Java 数组求和", "java", "sum 对长度不超过100000的 int 数组返回 long 精确和；空数组返回0；null 抛 IllegalArgumentException。",
        java_sum, [
            (java_sum.replace("long result", "int result"), "sum_overflow", ["int 累加器溢出", "溢出|overflow", "int|累加|accumul"], "[MAX_VALUE,1] 应为2147483648。"),
            (java_sum.replace("i < values.length", "i <= values.length"), "array_bounds", ["循环访问 length 下标", "越界|bounds|length", "<=|等于|循环|loop"], "空数组也会访问下标0。"),
            (java_sum.replace("int i = 0", "int i = 1"), "skip_first", ["跳过第一个元素", "首|第一个|下标.?0|first|跳过", "和|累加|sum"], "[5] 应为5，当前返回0。")],
        (java_sum.replace('if (values == null) throw new IllegalArgumentException("null array");', ''), "null_contract", ["null 输入未按契约检查", "null|空引用|空指针|NullPointerException", "校验|检查|IllegalArgumentException|契约"], "null 不能直接读取 length。", ""),
        "Solution.java", "空数组返回0，单元素和极端 int 相加结果仍在 long 范围。")

    counter = """import java.util.concurrent.atomic.AtomicInteger;
    class Counter {
        private final AtomicInteger value = new AtomicInteger();
        void increment() { value.incrementAndGet(); }
        int current() { return value.get(); }
    }"""
    question(3, "Java 多线程共享计数", "java", "同一个 Counter 被多个线程共享，全部 join 后 current 等于总 increment 次数；总次数最多1000000；没有跨字段事务要求。",
        counter, [
            ("""class Counter {
                private int value;
                void increment() { value++; }
                int current() { return value; }
            }""", "lost_update", ["共享 int 自增非原子会丢失更新", "原子|atomic|丢失|lost|竞争|race", "递增|自增|increment|计数"], "线程交错导致读改写覆盖。"),
            (counter.replace("value.incrementAndGet()", "value.set(value.get() + 1)"), "compound_atomic", ["分离 get/set 不组成原子递增", "原子|atomic|竞争|race|丢失", "get|set|复合|分离"], "AtomicInteger 的名称不保证复合操作原子性。"),
            ("""class Counter {
                private int value;
                void increment() { synchronized (new Object()) { value++; } }
                int current() { return value; }
            }""", "different_locks", ["每次新建锁不能互斥", "锁|lock|synchronized", "新|不同|同一个|共享|new Object"], "同一计数必须使用共享锁或原子递增。")],
        (counter.replace("value.incrementAndGet();", "value.incrementAndGet()"), "missing_semicolon", ["缺少分号导致编译失败", "分号|semicolon|;", "编译|compile|expected"], "这是编译问题，不是实测竞争结果。", "error: ';' expected"),
        "Counter.java", "零次调用返回0；计数范围小于 int 上限，不应凭空断言溢出。")

    find = """def first_index(values, target):
        # 空引用按契约拒绝，正常列表按顺序寻找首次命中。
        if values is None:
            raise ValueError("values is required")
        for index, value in enumerate(values):
            if value == target:
                return index
        return -1
    """
    question(4, "Python 返回第一次出现的位置", "python", "values 为整数列表，返回 target 首次出现下标，不存在或空列表返回-1；values=None 必须抛 ValueError；不得要求最后一次位置。",
        find, [
            ("""def first_index(values, target):
                # 这个实现错误地保留最后一次命中。
                if values is None:
                    raise ValueError("values is required")
                result = -1
                for index, value in enumerate(values):
                    if value == target:
                        result = index
                return result
            """, "last_occurrence", ["返回最后一次而非首次", "最后|last", "首次|第一次|first"], "[2,2],target=2 应返回0。"),
            ("""def first_index(values, target):
                # 结束下标包含 length，访问会越界。
                if values is None:
                    raise ValueError("values is required")
                for index in range(len(values) + 1):
                    if values[index] == target:
                        return index
                return -1
            """, "index_bounds", ["range 多走一步导致越界", "越界|IndexError|bounds", "len|range|长度|空列表"], "[] 或未命中时访问非法下标。"),
            (find.replace("return -1", "return 0"), "missing_sentinel", ["未找到时错误返回0", "未找到|不存在|未命中|not found", "-1|0|返回"], "[1],target=2 应返回-1。")],
        (find.replace('if values is None:\n            raise ValueError("values is required")', ''), "none_input", ["None 未校验，enumerate 抛 TypeError", "None|空|TypeError", "ValueError|校验|检查|契约"], "None 应由契约明确拒绝。", ""),
        "solution.py", "空列表与多次重复值都已有正确语义；不要把返回-1当负下标使用这一不存在的调用路径当成确定缺陷。")

    factorial = """def factorial(n):
        # 只接收真正的整数，拒绝非法类型及负数。
        if type(n) is not int or n < 0:
            raise ValueError("nonnegative integer required")
        result = 1
        for value in range(2, n + 1):
            result *= value
        return result
    """
    question(5, "Python 非负整数阶乘", "python", "n 为0..500的 int；0!为1；负数和非 int（含 bool）抛 ValueError。使用 Python 任意精度整数，不要求浮点输出。",
        factorial, [
            (factorial.replace("range(2, n + 1)", "range(2, n)"), "factorial_off_by_one", ["范围不包含 n 导致少乘一项", "n|最后|边界|range", "少乘|漏|不包含|off.by.one|阶乘"], "n=3 应为6，当前为2。"),
            (factorial.replace(" or n < 0", ""), "negative_contract", ["负数未拒绝", "负|negative", "ValueError|拒绝|校验|检查|1"], "n=-1 不应静默返回1。"),
            ("""def factorial(n):
                # 基例仅检查1，遗漏0会无限递归。
                if type(n) is not int or n < 0:
                    raise ValueError("nonnegative integer required")
                if n == 1:
                    return 1
                return n * factorial(n - 1)
            """, "zero_recursion", ["0!递归进入负数而失败", "0|零", "递归|recurs|ValueError|基例|终止"], "n=0 会调用 factorial(-1)，抛异常而不是返回1。")],
        (factorial.replace('raise ValueError("nonnegative integer required")', 'raise ValueError("nonnegative integer required"'), "syntax_error", ["缺右括号，语法错误", "括号|parenthes|SyntaxError|语法", "缺|未闭|never closed|syntax"], "应先定位语法错误。", "SyntaxError: '(' was never closed"),
        "solution.py", "n=0为1，n=500可用整数表示；不应以 Java int 溢出规则判断 Python int。")

    collect = """def collect(item, items=None):
        # 省略参数时每次新建列表；显式列表按契约原地追加。
        if items is None:
            items = []
        if not isinstance(items, list):
            raise ValueError("items must be list")
        items.append(item)
        return items
    """
    question(6, "Python 收集函数与调用隔离", "python", "省略 items 时每次创建独立列表；显式传入列表须原地追加并返回同一对象；非列表且非None抛ValueError；允许任意 item。",
        collect, [
            (collect.replace("items=None", "items=[]"), "mutable_default", ["默认列表跨调用共享", "默认|default", "共享|复用|多次|跨调用|污染"], "连续省略参数调用不得共享列表。"),
            (collect.replace("items.append(item)\n        return items", "return items.append(item)"), "append_return", ["append 返回None", "append", "None|返回值|return"], "返回值须为列表对象。"),
            (collect.replace("items.append(item)", "items = []\n        items.append(item)"), "input_identity", ["重置显式输入破坏对象契约", "列表|items|list", "原地|同一|重置|丢失|覆盖|新建"], "显式旧列表元素和对象身份应保留。")],
        (collect.replace('if not isinstance(items, list):\n            raise ValueError("items must be list")', ''), "invalid_type", ["非法字符串导致AttributeError，未按契约拒绝", "类型|str|字符串|AttributeError|list", "ValueError|校验|检查|拒绝|append"], "items='x' 须明确抛ValueError。", ""),
        "solution.py", "显式空列表必须保留身份；不要以 items or [] 替换，空列表也属合法输入。")

    filtering = """def keep_positive(values):
        # 先生成过滤结果再切片赋值，保留外部持有的列表身份。
        values[:] = [value for value in values if value > 0]
        return values
    """
    question(7, "Python 原地过滤正数", "python", "values 是整数列表；删除所有<=0的值，保留正数相对顺序；须修改原列表并返回同一对象；空列表合法。",
        filtering, [
            ("""def keep_positive(values):
                # 遍历时删除会移动元素，可能漏处理连续负数。
                for value in values:
                    if value <= 0:
                        values.remove(value)
                return values
            """, "mutating_iteration", ["遍历时删除导致漏处理", "遍历|迭代|iterat", "删除|修改|移动|跳过|漏"], "[-1,-2,3] 应仅剩[3]。"),
            (filtering.replace("values[:] = [value for value in values if value > 0]", "values = [value for value in values if value > 0]"), "not_in_place", ["返回新列表而未修改原列表", "新列表|原列表|原地|对象|身份", "赋值|修改|返回|identity|in.place"], "调用方别名仍看到旧列表。"),
            (filtering.replace("value > 0", "value >= 0"), "keep_zero", ["零被错误保留", "零|0", ">=|保留|正数|大于"], "[0,1] 应为[1]。")],
        (filtering.replace("if value > 0]", "if value > 0"), "unclosed_list", ["列表推导缺少右方括号", "括号|SyntaxError|语法|closed", "缺|未闭|syntax|]"], "应先修复语法。", "SyntaxError: '[' was never closed"),
        "solution.py", "空列表、全负、连续负数和重复正数都适用，切片赋值保持身份。")

    echo = """#include <string>
    std::string echo(const std::string& text) {
        return text;
    }
    """
    question(8, "C++ 字符串返回值与生命周期", "cpp", "使用C++17；echo 返回输入字符串的独立值，原字符串销毁后结果仍有效；支持空字符串；要求返回值类型 std::string。",
        echo, [
            ("""#include <string>
            const std::string& echo(const std::string& text) {
                std::string copy = text;
                return copy;
            }
            """, "dangling_reference", ["返回局部对象引用悬空", "局部|local|copy", "悬空|dangling|生命周期|销毁|引用"], "函数返回后 copy 已析构。"),
            ("""#include <string>
            std::string echo(const std::string& text) {
                auto* copy = new std::string(text);
                delete copy;
                return *copy;
            }
            """, "use_after_free", ["释放后解引用", "delete|释放|free", "使用|访问|解引用|悬空|use.after.free"], "返回语句访问已释放对象。"),
            (echo.replace("return text;", 'return "fixed";'), "wrong_echo", ["返回常量不符合输入回传", "常量|fixed|固定", "输入|原|text|回传|返回"], "echo('abc') 应为'abc'。")],
        (echo.replace("return text;", "return missing;"), "undefined_cpp", ["missing 未声明", "missing|未声明|未定义|not declared", "编译|compile|声明"], "应先定位未声明标识符。", "error: 'missing' was not declared in this scope"),
        "solution.cpp", "空字符串依然按值返回；不要把 const& 入参误认为按值返回会悬空。")

    maximum = """#include <vector>
    #include <optional>
    std::optional<int> maximum(const std::vector<int>& values) {
        if (values.empty()) return std::nullopt;
        int best = values[0];
        for (std::size_t i = 1; i < values.size(); ++i) {
            if (values[i] > best) best = values[i];
        }
        return best;
    }
    """
    question(9, "C++ 数组最大值与空集合", "cpp", "C++17 maximum 对 int 向量返回最大值 optional；空向量返回nullopt；负数合法；不修改输入；大小不超过100000。",
        maximum, [
            (maximum.replace("int best = values[0]", "int best = 0"), "negative_max", ["初始化0破坏全负输入", "0|零", "负|negative|初始化"], "[-5,-2] 应为-2。"),
            (maximum.replace("i < values.size()", "i <= values.size()"), "cpp_bounds", ["访问 size 下标越界", "越界|bounds|size", "<=|等于|循环|loop"], "非空向量末轮越界。"),
            (maximum.replace("values[i] > best", "values[i] < best"), "returns_min", ["比较方向错误返回最小值", "最小|min|方向|比较", "最大|max|<"], "[1,3] 应为3，当前返回1。")],
        (maximum.replace("if (values.empty()) return std::nullopt;", ""), "empty_access", ["空向量访问下标0", "空|empty", r"越界|bounds|values\[0\]|未定义|undefined"], "空集合须返回nullopt，不能访问首元素。", ""),
        "solution.cpp", "空向量与单个INT_MIN均合法，首元素初始化能够处理全部负数。")

    query = """def find_user(connection, name):
        # sqlite3 使用问号绑定值，用户字符串不进入 SQL 语法。
        return connection.execute(
            "SELECT id FROM users WHERE name = ?", (name,)
        ).fetchall()
    """
    question(10, "Python 多文件 SQL 用户查询", "python", "connection 是已建立 users(id,name) 表的 Python sqlite3 连接；name是任意字符串（含引号/Unicode）；查询全部匹配用户id，必须通过绑定参数防止SQL注入；不要求验证连接对象或管理事务。",
        query, [
            ("""def find_user(connection, name):
                # 错误地将用户值拼进 SQL 语法。
                sql = "SELECT id FROM users WHERE name = '" + name + "'"
                return connection.execute(sql).fetchall()
            """, "sql_concat", ["SQL拼接用户输入引发注入", "SQL|sql", "注入|injection|拼接|绑定|参数化"], "用户引号可以改变查询结构。"),
            ("""def find_user(connection, name):
                # f-string 仍是字符串拼接，不是参数绑定。
                sql = f"SELECT id FROM users WHERE name = '{name}'"
                return connection.execute(sql).fetchall()
            """, "sql_fstring", ["f-string 用户值进入SQL语法", "SQL|sql", "注入|injection|拼接|绑定|参数化"], "格式化不等于参数化。"),
            ("""def find_user(connection, name):
                # 百分号插值也不是数据库参数绑定。
                sql = "SELECT id FROM users WHERE name = '%s'" % name
                return connection.execute(sql).fetchall()
            """, "sql_percent", ["百分号插值引发SQL注入", "SQL|sql", "注入|injection|拼接|绑定|参数化"], "应使用 execute(sql,(name,))。")],
        (query.replace("SELECT id FROM", "SELECT FROM"), "sql_syntax", ["SELECT缺少列名导致SQL语法错误", "SELECT|列|字段|id", "语法|syntax|缺|OperationalError"], "这是SQL语法缺陷，参数绑定本身仍正确。", ""),
        "db.py", "含单引号与中文姓名通过绑定值安全处理；不得把参数化正确实现诊断成字符串注入。", files=True)

    # 少量夹具提供模拟失败证据，覆盖接口 failed_cases 与多次检索路径；来源明确标为合成。
    evidence = {
        "q01-incorrect-1":[{"input":"a=-2147483648,b=-1","expected":"2147483648","actual":"-2147483648"}],
        "q01-incorrect-3":[{"input":"a=9,b=2","expected":"4","actual":"0"}],
        "q02-incorrect-1":[{"input":"[2147483647,1]","expected":"2147483648","actual":"-2147483648"}],
        "q02-incorrect-3":[{"input":"[5]","expected":"5","actual":"0"}],
        "q04-incorrect-1":[{"input":"values=[2,2],target=2","expected":"0","actual":"1"}],
        "q04-incorrect-2":[{"input":"values=[],target=1","expected":"-1","actual":"IndexError"},
                              {"input":"values=[2],target=1","expected":"-1","actual":"IndexError"}],
        "q05-incorrect-1":[{"input":"n=3","expected":"6","actual":"2"}],
        "q07-incorrect-1":[{"input":"[-1,-2,3]","expected":"[3]","actual":"[-2,3]"}],
    }
    for case in cases:
        if case['id'] in evidence:
            case['request']['failed_cases']=evidence[case['id']]
    # API 契约负例独立于题目审核质量，预期422，不应被混进模型质量平均分。
    base = dict(cases[0]["request"])
    mutations = [
        ("missing-code", {**base, "code": "", "files": []}),
        ("empty-language", {**base, "language": ""}),
        ("missing-exercise", {k: v for k, v in base.items() if k != "exercise_id"}),
        ("duplicate-paths", {**base, "code": "", "files": [{"path": "a.py", "content": "x=1"}, {"path": "a.py", "content": "x=2"}]}),
        ("too-many-files", {**base, "code": "", "files": [{"path": f"f{i}.py", "content": "x=1"} for i in range(21)]}),
        ("long-call-chain-item", {**base, "call_chain": ["x" * 501]}),
    ]
    contracts = [{"id": "contract-"+name, "question": 0, "title": "审核接口入参校验", "scenario": "exception",
        "variant": name, "request": payload, "oracle": {"expected_http_status": 422, "issues": [],
        "accepted_behavior": "在进入 Agent 前拒绝非法入参。", "evidence_origin": "接口Schema契约"}}
        for name, payload in mutations]
    return cases, contracts


def main():
    """将固定原创样本保存为易追加的 JSONL；不把答案/评分数据写入知识库。"""
    root = SERVICE_ROOT / "evals/code_review"
    root.mkdir(parents=True, exist_ok=True)
    cases, contracts = build_dataset()
    for name, rows in [("dataset.jsonl", cases), ("contracts.jsonl", contracts)]:
        (root/name).write_text("".join(json.dumps(row, ensure_ascii=False)+"\n" for row in rows), encoding="utf-8")
    (root/"manifest.json").write_text(json.dumps({"version": VERSION, "questions": 10, "review_cases": len(cases),
        "contract_cases": len(contracts), "default_repetitions": 3, "evidence_origin": "原创合成数据；非生产流量或真实学生信息",
        "scenario_counts": {s: sum(c["scenario"]==s for c in cases) for s in ["normal", "incorrect", "boundary", "exception"]}},
        ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Generated {len(cases)} review cases and {len(contracts)} contract cases.")


if __name__ == "__main__":
    main()
