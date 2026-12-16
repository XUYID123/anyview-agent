# Anyview 代码审核评估数据集 v1

本目录只存测试输入与标准标签，不被知识库加载器扫描，避免标准答案泄露给被测 Agent。

- `dataset.jsonl`：10道题、60个审核场景。每题1个normal、3个incorrect、1个boundary、1个exception。
- `contracts.jsonl`：6个请求Schema负例，预期HTTP422，不参与模型审核质量均分。
- `manifest.json`：数量、版本、重复次数与合成数据来源。

题目覆盖 Java 整数除法、数组求和、并发计数；Python 首次位置、阶乘、默认参数、原地过滤；C++ 生命周期、最大值；多文件 Python SQL 查询。

每行结构如下：

```json
{
  "id": "unique-case-id",
  "question": 1,
  "title": "题目名称",
  "scenario": "incorrect",
  "variant": "1",
  "request": {
    "exercise_id": 910001,
    "language": "java",
    "code": "由测试框架调用的代码片段",
    "source_path": "Solution.java",
    "question_content": "完整输入范围、输出、异常与边界契约"
  },
  "oracle": {
    "expected_http_status": 200,
    "issues": [{
      "id": "division_overflow",
      "description": "期望发现的实际问题",
      "patterns": ["溢出|overflow", "int|MIN_VALUE"],
      "file_path": "Solution.java",
      "line_ranges": [[4, 4]],
      "severity": "HIGH",
      "critical": true
    }],
    "accepted_behavior": "应如何判断",
    "evidence_origin": "原创合成夹具，非实测运行证据"
  }
}
```

`request` 严格按现有 `CodeReviewRequest` 设计，只有这部分发送给审核接口。`oracle` 仅供评估器与语义裁判使用。正常与边界答案的issues为空；边界样本在question_content中增加具体边界关注点。每次运行重写request_id/thread_id，避免共享会话污染重复实验。

其中编译输出和失败用例是合成夹具，不代表本次确实编译或运行过代码。Java/C++代码是函数/类片段，不要求main，Java调用方被明确限定在同一包。

新增题目时，应先写清契约，再编写正确答案与至少3种独立错误。不要在源码注释中标出错误标签。修改数据集后用新批次评估；已开始的批次会保存自己的数据集快照。

生成内置数据集：在服务目录执行 `.\.venv\Scripts\python.exe -m app.evaluation.dataset`。这是覆盖生成操作，不用于保留手工追加的数据；建议把自己的新增样本保存到另一个JSONL，再通过 `--dataset` 指定。

详见项目根目录的《代码审核自动化评估体系使用说明.md》。
