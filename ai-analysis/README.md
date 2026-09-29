# Anyview AI Code Analysis Service

独立的 Python AI 服务，负责分析学生代码、编译错误、运行结果和失败测试用例。

## 分层

```text
app/interfaces  FastAPI 路由和请求响应模型
app/agent       LangGraph 工作流、上下文记忆、混合摘要
app/model       DeepSeek OpenAI 兼容模型适配器
```

## 记忆设计

- LangGraph checkpointer 使用 SQLite 持久化图状态。
- `thread_id` 作为一次学生练习会话的记忆隔离键。
- 最近若干轮保留为原始结构化记录。
- 超过阈值后，旧记录由 DeepSeek 压缩为摘要，只保留最近轮次和摘要。
- 不把完整学生代码写入对话长期记忆，避免 checkpoint 无限膨胀和敏感信息泄露。

LangGraph 的 checkpointer 需要在调用时提供稳定的 `thread_id`，才能恢复同一会话状态。

## 本地运行

PowerShell：

```powershell
cd background/backend/ai-analysis
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
Copy-Item .env.example .env
# 在当前 PowerShell 会话中注入密钥；不要把真实密钥写入 .env 或 Git
$env:DEEPSEEK_API_KEY = Read-Host "DEEPSEEK_API_KEY"
uvicorn app.main:app --reload --port 8000
```

健康检查：

```text
GET http://127.0.0.1:8000/api/v1/health
```

代码分析接口：

```text
POST http://127.0.0.1:8000/api/v1/code-reviews
```

## 容器运行

```powershell
docker build -t anyview-ai-analysis:dev .
docker run --rm -p 8000:8000 `
  -e DEEPSEEK_API_KEY=$env:DEEPSEEK_API_KEY `
  -v "${PWD}\data:/app/data" `
  anyview-ai-analysis:dev
```

生产环境应使用 Docker Secret、CI/CD Secret 或云密钥管理，不要把真实 API Key 放入 `.env`、Dockerfile、日志或 Git 提交。

