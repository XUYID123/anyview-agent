# Anyview AI Code Analysis Service

独立的 Python AI 服务，负责分析学生代码、编译错误、运行结果和失败测试用例。

## 分层

```text
app/interfaces  FastAPI 路由和请求响应模型
app/tutoring    默认教学 Workflow、有限 RAG/ReAct、启发式提示与输出规则
app/agent       历史并行审核图，仅实验/旧回归参考，默认 API 不调用
app/model       DeepSeek OpenAI 兼容模型适配器
app/documents   统一解析策略、原文件/Markdown 存储、持久化入库队列
app/knowledge   三套审核知识库及简历库的索引、检索与快照版本
```

## 记忆设计

- LangGraph checkpointer 使用 SQLite 持久化图状态。
- `thread_id` 作为一次学生练习会话的记忆隔离键。
- 教学流程保留最近三条有限结论，模型最多读取最近两条，不产生摘要模型请求。
- 新教学图与旧三 Agent 图使用独立会话命名空间，同一教学会话的请求串行。
- 图状态的 `request` 仍可能包含完整代码；Checkpoint 不会因上下文裁剪自动删除，生产环境需要配置数据保留策略。

LangGraph 的 checkpointer 需要在调用时提供稳定的 `thread_id`，才能恢复同一会话状态。

## 知识库

四个知识目录分别服务 adaptive、corrective、self、resume。标题与重叠切块后，BGE/FastEmbed 用 passage_embed 生成文档向量，query_embed 生成问题向量。本地共享 `chromadb.PersistentClient` 在 `chroma_db/` 持久化每库每版本的独立 collection；JSON manifest 在 `data/knowledge_snapshots/` 保存当前和历史版本映射。无需独立 Chroma Server 或 PostgreSQL。

关键词路使用真实 LangChain `BM25Retriever`、rank_bm25 与统一 jieba/代码标识符分词器。按库、版本、语言缓存内存 BM25；冷访问先从 Chroma 分页读取正文/元数据，绝不读取全库向量。语言条件先过滤 general 与目标语言；关键词以词项交集判定匹配，允许零/负原始分数。向量路由 Chroma 执行有限候选近邻查询，`vector_score=1-distance`。两路按片段去重、RRF 融合、可选 Cross-Encoder 重排；重排模型延迟加载，可用 `KNOWLEDGE_RERANK_ENABLED=false` 关闭。

新项目运行 `.\.venv\Scripts\python.exe -m app.knowledge.ingest` 建索引。已有四个旧 SQLite 索引时，先停写 API，再显式执行 `.\.venv\Scripts\python.exe -m app.knowledge.migrate`，默认导入全部历史并保留旧文件作备份；在线运行不静默回退旧库。首次建库下载 Embedding 模型，不需要 DeepSeek 密钥；启动 API 不会自动下载模型或重建索引，缺失/不匹配索引返回 503。相对配置路径统一基于本服务目录，切换启动目录不会生成第二份索引。详细恢复与回退步骤见仓库根目录 `Chroma重构落地与迁移说明.md`。

默认审核已经切换为单一教学 Workflow：反馈归一化 → 题目考点/固定快照 → 常规 RAG → 一次模型诊断 → 按需一次补充检索/再诊断 → 受控启发式提示 → 会话保存。明确编译失败和沙箱已通过无需远端模型；其他请求默认最多两次模型调用、不重试。不会生成完整正确代码或标准答案。

新 `POST /api/v1/homework-reviews` 严格返回 `status/error_type/hint_suggestions/knowledge_points/encouragement`。原 `POST /api/v1/code-reviews` 的响应外壳保留，由同一教学流程适配，`agent_count=1`，知识来源正文不回传。新增 Python 含中文注释；类结构、方法、接口、Token 配置、模拟题目、调用示例与实际验证见 [教学审核 Workflow 重构说明](../../../教学审核Workflow重构说明.md)。

## 文档预处理

`POST /api/v1/documents/preprocess` 接收 multipart 文件并统一输出 Markdown 与结构化元素，可在现有知识切块器前使用。`parser=auto` 时，PDF/OFD 和图片默认走 MinerU，CSV/TSV/XLSX 走表格策略，TXT/Markdown 走文本策略，其余支持格式走本地 Unstructured。可显式指定 `unstructured/mineru/spreadsheet/plain_text`。入口先根据内容识别可可靠判断的格式，纠正错误文件名并记录 warnings。该接口只负责解析与格式归一化，不会自动写入知识目录或重建索引。

常见支持格式包括 PDF、图片、DOC/DOCX、PPT/PPTX、XLS/XLSX、HTML/MHTML、EPUB、RTF、CSV/TSV、ODT/ODS/ODP、TXT 和 Markdown，具体格式能力取决于对应解析器及其可选依赖。Unstructured 在 AI 服务进程本地运行；MinerU 通过独立 MinerU V1 HTTP 服务处理，需设置 `MINERU_API_URL`，若开启鉴权则设置 `MINERU_API_KEY`。复杂版式也可提交 `complex_layout=true` 强制选用 MinerU。

示例：

```powershell
curl.exe -X POST http://127.0.0.1:8000/api/v1/documents/preprocess `
  -F "file=@paper.pdf" `
  -F "parser=auto" `
  -F "language=zh"
```

MinerU 可使用其官方 V1 API 服务，例如 `mineru-kit api-server --host 127.0.0.1 --port 8001 --tier standard`；将 `MINERU_API_URL` 配为 `http://127.0.0.1:8001`。安装 `requirements.txt` 会安装 Unstructured 的全格式可选依赖和 multipart 支持。

## 正式文档入库

`DocumentIngestionService` 负责“保存原文件 → 调用现有解析器 → 保存 Markdown → 建索引”。`POST /api/v1/documents/ingest` 保存输入并提交任务，返回 **202 和 document_id**；后台处理完成后状态为 `READY`。原有 `/preprocess` 继续用于手动预览。

```powershell
curl.exe -X POST http://127.0.0.1:8000/api/v1/documents/ingest `
  -F "file=@paper.pdf" `
  -F "knowledge_base=adaptive" `
  -F "parser=auto"
# 用上传返回的 document_id 查询状态；READY 表示可以通过知识搜索接口检索。
curl.exe http://127.0.0.1:8000/api/v1/documents/<document_id>
```

`knowledge_base` 支持 `adaptive/corrective/self/resume`。原文件和解析产物默认保存在 `data/documents/<document_id>/`，任务状态保存在 `data/documents.sqlite3`；正式 Markdown 写入目标知识目录的 `documents/<document_id>.md`，再由现有切块器及 Embedding 构建索引。同名文件使用不同 ID，不覆盖已有文档。

可用 `GET /api/v1/documents/{id}/original`、`/markdown`、`/result` 下载原文件、Markdown 或结构化解析结果。失败任务用 `POST /api/v1/documents/{id}/retry` 重试；索引失败会撤回知识目录中的新文件，保留解析产物与原有索引快照。服务启动会继续中断任务。配置 `INTERNAL_TOKEN` 后，这些接口同样要求 `X-Internal-Token`。

当前实现使用本地 Chroma、内存 BM25 和文件，必须以**单 API 实例、单 worker**运行；容器部署需一起持久化 `chroma_db/`、`data/` 和四个知识目录。会话默认仍使用 AsyncSqliteSaver；`CHECKPOINTER_BACKEND=memory` 只用于测试，重启丢失会话。入库任务和图片资产的 SQLite 继续保留，不能与知识向量索引混淆。多实例部署需另行设计队列、分布式发布锁与共享存储。

详细构建、测试、接口示例和技术取舍见 [RAG 使用说明](RAG.md)。

知识搜索接口：

```text
POST http://127.0.0.1:8000/api/v1/knowledge/search
```

修改 Markdown 知识后，可按知识库分别调用以下内部接口增量更新向量；未变片段复用旧向量，删除的文件会从新快照中移除：

```text
POST http://127.0.0.1:8000/api/v1/knowledge/reload?knowledge_base=adaptive
```

## 本地运行

PowerShell：

```powershell
cd background/backend/ai-analysis
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
Copy-Item .env.example .env
python -m app.knowledge.ingest
# 在当前 PowerShell 会话中注入密钥；也可以写入被 Git 忽略的本地 .env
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

## 代码审核自动化评估

可选LangSmith运行追踪已接入当前教学Workflow；配置、正文隐藏、响应头和验收范围见 [LangSmith接入说明](LANGSMITH.md)。默认关闭，与本地评估日志和SQLite会话存盘分别管理。

既往 v1 评测包含10题/60场景和完整调用日志，历史结果继续保留。其“修复方案”评分不适合当前教学红线，运行工具检测到新架构后会阻止质量续跑；不要把旧分数用于新版。当前教学工程回归可离线运行：

```powershell
.\.venv\Scripts\python.exe -m pytest tests/test_tutoring.py -q
```

既往结果、中文报告、离线页面与完整脱敏日志仍在 `data/evaluation_runs/<批次>/` 和根目录“代码审核测试资料”。具体历史数据与日志边界见 [评估体系使用说明](../../../代码审核自动化评估体系使用说明.md)。新版真实教学质量尚未评测，没有恢复已停止的付费测试。

