# Anyview LangSmith 接入说明

接入日期：2026-10-13。LangSmith 用于查看审核链路，不替换 LangGraph、Chroma、BM25、会话数据库或本地评估体系。

## 1. 已接入的范围

```text
POST /api/v1/homework-reviews 或 /api/v1/code-reviews
  → HTTP入参校验与内部令牌检查
  → anyview.homework_review（一次审核一个根追踪）
      → LangGraph
          → prepare
          → initial_rag
              → knowledge.search
                  → embedding.embed_query / reranker.rerank（实际执行时才产生）
          → diagnose
              → model.tutoring_diagnose（chain：调用尝试包装）
                  → ChatOpenAI（llm：真实模型调用及供应商 usage）
          → retrieve_more → diagnose（仅满足补查条件时）
          → render
          → remember
  → 原接口响应
```

只记录实际执行的节点/工具；没有检索命中、缓存复用或跳过模型时，不补造调用。明确语法错误或沙箱已通过仍可零模型调用。没有新增评分裁判、自检或摘要调用。

新接口正文仍只有 status、error_type、hint_suggestions、knowledge_points、encouragement。开启且成功建立根追踪时，增加 `X-LangSmith-Run-Id` 响应头；它是根运行 UUID，等于 `X-Review-Id` 对应 UUID 的带连字符形式。该编号证明本地建立追踪，不保证云端已接收。

旧 `/code-reviews` 进入同一服务，成功正文仍带 review_id；可通过该编号查找 LangSmith 根 metadata.review_id。旧接口不新增学生响应字段。

422、鉴权失败、未配置模型而在路由返回503的请求尚未进入审核服务，不产生云端根追踪。本地带 `X-Evaluation-Trace-Id` 的日志仍可记录校验和配置错误。其他HTTP路由及独立入库worker不在本次云端接入范围内。

## 2. 配置与启用

SDK已在 `requirements.txt` 显式锁定 `langsmith==0.14.1`。本次开发环境已存在该版本；其他环境安装依赖：

```powershell
Set-Location 'C:\Users\xuyidong\IdeaProjects\Anyview\background\backend\ai-analysis'
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

在服务目录本地 `.env` 加入以下字段，填入自己的 LangSmith 密钥，然后重启API：

```dotenv
LANGSMITH_TRACING=true
LANGSMITH_API_KEY=填写自己的LangSmith密钥
LANGSMITH_ENDPOINT=https://api.smith.langchain.com
LANGSMITH_PROJECT=anyview-tutoring-dev
LANGSMITH_WORKSPACE_ID=
LANGSMITH_HIDE_INPUTS=true
LANGSMITH_HIDE_OUTPUTS=true
LANGSMITH_FLUSH_TIMEOUT_SECONDS=5
```

LangSmith密钥和DeepSeek密钥是两个不同服务的凭据。多工作区密钥按实际账户设置workspace_id；endpoint按自己的部署/区域修改。默认开关是false，未填写密钥时明确告警并关闭追踪，审核业务不因此停止。本次没有修改真实 `.env` 或填写任何凭据。

`Settings`读取固定服务根目录的 `.env`，客户端显式接收endpoint、key和project，避免只写入Pydantic配置却没有传入SDK的问题。环境变量仍优先于 `.env`；由于get_settings缓存和客户端生命周期复用，修改后要重启服务。

开启正文查看时，显式设置：

```dotenv
LANGSMITH_HIDE_INPUTS=false
LANGSMITH_HIDE_OUTPUTS=false
```

此时会把学生代码、题目、模型Prompt、知识片段、历史上下文和输出发送到配置的LangSmith服务。前端不需要也不应配置LangSmith密钥。该选项只改变追踪内容，不改变发送给模型的业务内容。

## 3. 如何查看一条审核

1. 在自己配置的LangSmith项目中查看新追踪，根名称为 `anyview.homework_review`。
2. 用HTTP响应头 `X-LangSmith-Run-Id` 对应根运行，或用metadata.review_id定位。
3. 展开LangGraph节点及工具/模型子运行，查看实际耗时、错误和usage。
4. 根metadata记录session_id哈希、语言、架构、Top-K、补查额度、输出Token上限、截止时间、HTTP状态、业务状态、代码哈希和固定知识版本。

连续会话每次审核各有独立根运行，通过相同哈希session_id关联。原始thread_id和学生/作业/题目ID不会作为明文元数据发送。

以下示例只提供故意错误的代码。服务已配置生成模型时，它会走AST语法反馈分支，不调用生成模型，适合先确认节点追踪；不是正常诊断质量测试。

```powershell
$payload = @{
    thread_id = 'langsmith-first-check'
    exercise_id = 900001
    language = 'python'
    code = 'if True print(1)'
} | ConvertTo-Json
$response = Invoke-WebRequest -Method Post `
    -Uri 'http://127.0.0.1:8000/api/v1/homework-reviews' `
    -ContentType 'application/json' -Body $payload
$response.Headers
$response.Content
```

若配置了INTERNAL_TOKEN，则在请求中另外传匹配的X-Internal-Token；不要把真实令牌写进共享示例。新接口未配置DeepSeek模型时，在路由直接返回503，不产生服务根追踪。

## 4. 隐藏、脱敏和Token口径

默认hide_inputs/hide_outputs=true：隐藏全部run输入和输出正文，但保留run层级、时间、业务指标及模型usage metadata。安装环境的实际LangChain ChatOpenAI回调会把供应商usage写入extra.metadata.usage_metadata；本次通过SDK实际发送载荷验收，不自行估算Token。

模型调用尝试包装标记为chain，真正ChatOpenAI调用标记为llm，避免将同一调用重复计数。没有供应商usage的失败调用不补零、不伪造Token或费用。缓存/推理Token的分类取决于供应商实际返回字段；不把它们额外加到已包含的total_tokens上。

即使开启正文，客户端仍会递归遮蔽已知配置密钥、API key/authorization/password等敏感字段、原始身份字段以及reasoning_content/chain_of_thought。复制数据脱敏，不修改原始请求、模型消息或业务输出。异常仅上传错误类型，隐藏模式的事件只上传名称和时间；SDK序列化前处理整个run，覆盖输入输出之外的异常、事件和模型配置。

这不是任意文本的完整隐私检测器：开启正文后，学生写在代码/题目中的姓名或其他个人信息可能仍在正文中。默认隐藏正文可以避免这些内容进入云端。过程记录为公开动作和可观察调用，不获取隐藏思维链。

## 5. 三类存储互相独立

| 功能 | 存放位置 | 开关/作用 |
|---|---|---|
| LangSmith追踪 | 配置的远端LangSmith项目 | LANGSMITH_TRACING；展示运行树和观测指标 |
| 本地评估过程日志 | data/evaluation_traces/或原评估工具目录 | EVALUATION_TRACE_ENABLED + 评测请求头；原始评估工具继续使用 |
| LangGraph会话检查点 | 默认data/checkpoints.sqlite3 | CHECKPOINTER_BACKEND；状态恢复，不是追踪页面 |

关闭LangSmith不会清除会话或本地历史日志；没有自动上传历史评测结果/数据集，也没有自动启动在线LangSmith评估或评分裁判。

## 6. 实现文件与失败处理

| 文件 | 职责 |
|---|---|
| app/settings.py | 开关、项目、密钥、正文隐藏及关闭等待预算 |
| app/observability/langsmith_tracing.py | 共享SDK客户端、根运行、脱敏、事件、工具span、关闭flush |
| app/observability/review_trace.py | 保留本地日志并桥接现有工具/模型埋点 |
| app/tutoring/workflow.py | 独立review_id根运行、原工作流调用与终态metadata |
| app/interfaces/routes.py | 新接口可选响应头，原学生JSON保持兼容 |
| app/main.py | 生命周期共享客户端与关闭；HTTP范围约束 |
| tests/test_langsmith_tracing.py | 真SDK、模拟传输、并发/线程、脱敏、usage和失败验收 |

主流程继续使用LangGraph原生追踪，避免再为每个图节点重复创建手动span。工具桥接覆盖knowledge.search、embedding.embed_query及reranker.rerank等已有埋点，不使用伪工具调用。单API实例的多个请求复用SDK客户端，ContextVar隔离父子关系并传播到工作线程。

客户端继承SDK的Client，在公开create_run/update_run入口处理POST/PATCH，再进入原生后台批量队列。本次验证发现0.14.1的额外process_buffered_run_ops异步处理存在flush返回时尚未提交到主队列的时序窗口，因此最终没有启用该额外缓冲。

云端不可用、密钥无效或SDK开始/结束/flush失败不应改写原审核结果；后台上传可能失败或丢失，不保证离线持久化补传。应用日志只由自定义告警记录异常类型，SDK自身也可能输出上传失败告警。SDK后台上传不阻塞每次HTTP等待云端送达，仍存在序列化和队列开销，未虚构生产性能或费用。

正常作业status=fail且HTTP200是成功完成的一次审核，根运行不标服务错误；HTTP502/503/504等故障将根运行标error。应用退出时调用SDK flush(timeout=配置值)并放在线程执行。timeout主要限制队列/后台任务等待，不是强制终止所有SDK线程、同步flush步骤或网络请求的保证；未flush完成的追踪可能丢失。

## 7. 本次验收

最终验收通过：10项LangSmith专项测试，另有42项原有教学/接口/本地评估日志兼容测试，共52个不同测试用例。最后一轮又复核其中2项HTTP日志测试，该轮12项通过，9.174秒；兼容测试42项通过，13.215秒。完整回执见 [LANGSMITH-验收.json](LANGSMITH-验收.json)、[最终专项及HTTP复核XML](.qa/langsmith-final-20261013.xml)、[兼容XML](.qa/langsmith-compatibility-20261013.xml)。

覆盖关闭/缺密钥、真实图节点层级与HTTP响应头、身份字段脱敏、工作线程与并发父子关系、本地日志共存、ChatOpenAI原生usage（模拟13输入+7输出=20，只计一次llm）、整体超时、SDK开始/关闭失败、模拟上传401不中断审核、原始异常和事件不泄露正文。当前SDK满足安装环境的LangChain Core/Community声明的依赖约束；应用源码指纹见JSON回执。

测试用真实LangSmith SDK、实际LangGraph和ChatOpenAI MockTransport，全部数据和凭据为合成夹具。调试初期SDK重挂HTTP适配器，曾向无效测试域名尝试连接，未连接真实LangSmith；最终改为requests.Session.send发送边界拦截、urllib3真实HTTP连接阻断以及回环测试地址http://127.0.0.1:1，同步发送保护预检及最终测试均通过。受限Windows环境创建事件循环时卡在socketpair，随后以正常本机权限执行离线测试；没有更改Windows全局设置。

未调用DeepSeek、未运行学生源码、未恢复历史评测或上传已有数据集。实际云端鉴权、网络连通和页面展示需本地配置密钥后确认，不能将离线通过当作云端已连接。

后续重复离线验收：

```powershell
.\.venv\Scripts\python.exe -m pytest tests/test_langsmith_tracing.py tests/test_tutoring.py tests/test_review_evaluation.py tests/test_knowledge_api.py tests/test_schemas.py tests/test_evaluation_audit.py -q
```

官方依据：[程序化tracing_context](https://docs.langchain.com/langsmith/trace-without-env-vars)、[LangChain追踪和关闭](https://docs.langchain.com/langsmith/trace-with-langchain)、[输入输出及元数据隐藏](https://docs.langchain.com/langsmith/mask-inputs-outputs)。
