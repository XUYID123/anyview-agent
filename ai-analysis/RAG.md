# Anyview RAG 构建与代码测评

## 已实现的链路

```text
离线：四套 Markdown 目录 → 标题/重叠分块 → 本地 BGE Embedding → 不可变 Chroma collection
     → 内存 BM25 验证 → JSON manifest 原子发布
在线：反馈归一化 → 题目考点 / 固定快照 → Adaptive常规RAG → 单次模型诊断
     → 必要时Corrective补充检索 / 再诊断一次 → 教学策略校验 / 受控问题模板
     → 最近教学结论 → SQLite Checkpointer
```

当前默认主图位于 `app/tutoring/workflow.py`，节点为 prepare、initial_rag、diagnose、retrieve_more、render、remember。通常只调用一次模型，最多一次受限 ReAct 检索循环，不再并行三个角色，也不额外调用评分、自检、仲裁或摘要模型。代码审核解释已有运行结果；不执行学生代码、不提供完整正确代码、不替代判题系统。完整类结构、接口与边界见 [教学审核说明](../../../教学审核Workflow重构说明.md)。

文档预处理 API `POST /api/v1/documents/preprocess` 支持 PDF/OFD、图片、Office、HTML、EPUB、RTF、CSV/TSV、ODT/ODS/ODP、TXT 和 Markdown 等常见格式。`auto` 模式将 PDF/OFD/图片路由到 MinerU V1，CSV/TSV/XLSX 到表格策略，TXT/Markdown 到文本策略，其余支持格式到本地 Unstructured；结果统一返回 Markdown 和结构化元素。预览接口只返回解析内容。

正式入库使用 `POST /api/v1/documents/ingest`：先保存原文件并返回 202 和文档 ID，再由持久化任务完成解析、Markdown 保存、标题/重叠分块及目标知识库索引发布。查询 `GET /api/v1/documents/{id}`，只有 `READY` 表示发布成功；`FAILED` 可调用 `POST /api/v1/documents/{id}/retry`。原文件及解析产物与知识目录分开，索引失败时撤回新知识文件并保留旧快照。启动恢复中断任务，目前只支持单实例单 worker。

## 常规检索、受限补查与知识隔离

- **常规 RAG**：读取 `knowledge_base/` 的 adaptive 版本，有限混合检索；明确编译失败/沙箱已通过不必检索。
- **受限 Agentic RAG / ReAct**：诊断模型缺少具体技术规则时选择 search_knowledge，由服务从 corrective 固定版本补查一次，再诊断并结束。
- **确定性教学校验**：检查当前证据、可见位置、引用身份和预算；提示由受控模板生成，不额外使用自检模型。self/resume 保留原用途，默认教学流程不读取。

所有检索结果带知识库名、来源路径哈希文档 ID、片段 ID、内容哈希和快照版本。向量、原正文和元数据保存在 Chroma，JSON manifest 管理当前及历史版本；BM25 只驻内存，冷访问从同版本正文重建。教学审核固定 adaptive/corrective 可用版本；引用核验按版本与 chunk_id 精确读取，不扫描全库向量。身份真实不代表语义诊断一定正确。历史版本不自动清理。

现有 `code` 字段继续支持单文件；多文件传 `files`，服务端按完整快照计算 code_version。轻量模型上下文只分析预算内的文本，并标明截断；call_chain/revision 接收兼容，但本版不发送给教学模型，也不推断调用图。新增可选 sandbox_feedback 供调用方传达明确沙箱状态。

## 本地使用

在 `ai-analysis` 目录执行：

```powershell
.\.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
.\.venv\Scripts\python.exe -m app.knowledge.ingest
.\.venv\Scripts\python.exe -m app.knowledge.evaluate
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

第一次入库会下载 `BAAI/bge-small-zh-v1.5` 到 `data/models`，之后复用本地缓存。第一次检索还会按需下载 `BAAI/bge-reranker-base`（约 1 GB）并在本机重排候选；模型无法加载时知识搜索接口返回 503，不会悄悄退回 RRF；教学业务记录降级并按已有反馈分析。离线或资源受限环境可设置 `KNOWLEDGE_RERANK_ENABLED=false`。DeepSeek 用于结构化教学诊断，Embedding 与重排独立在本机运行。[FastEmbed 支持的模型](https://qdrant.github.io/fastembed/examples/Supported_Models/)包含这两个模型。

## 接口

| 接口 | 用途 |
|---|---|
| `GET /api/v1/knowledge/status?knowledge_base=adaptive` | 查看指定索引与快照版本 |
| `GET /api/v1/knowledge/status/all` | 查看四套索引状态 |
| `POST /api/v1/knowledge/reload?knowledge_base=adaptive` | 重建指定知识库并发布新版本 |
| `POST /api/v1/knowledge/search` | 按请求体中的 `knowledge_base` 检索，不调用 DeepSeek |
| `POST /api/v1/documents/preprocess` | 预览 Markdown 和结构化元素，不保存文档或建索引 |
| `POST /api/v1/documents/ingest` | 保存原文件，后台解析、保存 Markdown、发布目标知识库索引 |
| `GET /api/v1/documents/{id}` | 查看持久化任务状态、失败阶段及索引统计 |
| `POST /api/v1/documents/{id}/retry` | 对失败任务重新排队，索引失败时复用解析产物 |
| `GET /api/v1/documents/{id}/original` | 下载原文件 |
| `GET /api/v1/documents/{id}/markdown` | 下载持久化 Markdown（包含知识元数据） |
| `GET /api/v1/documents/{id}/result` | 读取标准化 ParsedResult JSON |
| `POST /api/v1/knowledge/resume/upload` | 解析简历 PDF，保存图片资产，写入简历知识库并重建索引 |
| `GET /api/v1/knowledge/assets/{asset_id}` | 读取图片；S3 模式重定向至短时签名 URL |
| `GET /api/v1/knowledge/assets/{asset_id}/metadata` | 查看图片元数据 |
| `POST /api/v1/homework-reviews` | 新教学五字段 JSON，单一工作流、启发式提示与有限检索 |
| `POST /api/v1/code-reviews` | 同一教学流程的旧 JSON 适配外壳，agent_count=1 |

配置 `INTERNAL_TOKEN` 后，以上知识接口和审核接口需要 `X-Internal-Token` 请求头。空配置允许本机调试，不提供用户权限校验。Java 集成时应在 Java 层验证学生身份与会话归属，不能直接信任客户端传来的 `student_id` 和 `thread_id`。

上传文档中的 Markdown 内嵌 Base64 图片解码为独立文件，Markdown 留下 `asset://<asset_id>` 引用。向量和 BM25 只索引图片的替代文字，检索命中的片段通过 `asset_ids` 返回图片 ID；旧简历上传响应的 `image_assets` 也列出图片 ID 与读取接口。默认将图片放在 `data/knowledge_assets/`，元数据放在 SQLite；可配置 `KNOWLEDGE_ASSET_BACKEND=s3` 和私有 S3/MinIO 桶，图片与元数据 JSON 写入对象存储。已发布的历史快照可能继续引用旧资产，因此目前不自动删除图片。旧简历 PDF 上传接口维护共享 `resume.md`；正式 `/documents/ingest` 可向简历库新增 `documents/<id>.md`，允许多份资料共存，但仍是共享库，多用户隔离需要另行实现。

检索请求：

```json
{"query":"两个正整数相乘为什么会得到负数", "language":"java", "top_k":3}
```

审核请求：

```json
{
  "thread_id":"student-1001-exercise-2001",
  "student_id":1001,
  "exercise_id":2001,
  "language":"java",
  "code":"int a = 100000; int b = 100000; long result = a * b;",
  "question_content":"计算两个整数的乘积",
  "run_output":"结果与预期不一致",
  "failed_cases":[{"input":"100000 100000","expected":"10000000000","actual":"1410065408"}]
}
```

新接口仅返回 status、error_type、hint_suggestions、knowledge_points、encouragement。旧接口保留 review_id、code_version、knowledge_versions、rag_trace、diagnoses/suggestions 等字段；只固定 adaptive/corrective，来源 excerpt 为空，避免题解正文泄漏。引用 ID 从实际检索来源选择，伪造编号会移除；行号必须属于本轮可见源码。位置合法不能证明模型判断正确，不声明已执行代码。

## 索引与检索设计

- 使用 LangChain Markdown 标题切分器和递归切分器；默认 450 字符、60 字符重叠，不是 token 精确计数。文档标题和标签也参与向量编码。
- 内容、来源和元数据哈希产生稳定片段 ID，未变化的片段跳过向量化。模型或切分参数变化后重建全部向量。
- 所有向量校验成功后写新 Chroma collection，验证查询与 BM25，再原子替换 manifest。发布日志用于崩溃恢复；提交前失败撤回正文，提交后只补 READY。
- 按 `language` 过滤并支持 `c++ → cpp`、`py → python` 别名。公共知识使用 `general`。
- BM25 使用 jieba 固定词典、固定工程词表和完整英文标识符，文档/查询同规则。keyword_score 来自 rank_bm25 的 get_scores；匹配依靠词项交集，不能过滤全部零/负分。Chroma cosine distance 转为 1-distance；RRF 用 `1/(60+rank)` 融合两路有界候选，再重排并截断 Top-K。
- `KNOWLEDGE_MIN_SIMILARITY` 只约束向量召回，不是回答置信度；关键词仍可独立命中。结果按 `rerank_score` 排序；`score` 保留原 RRF 分数，两者都不是正确概率。关闭重排时 `rerank_score` 为 `null`，结果仍按 RRF 排序。

## 选型与边界

| 选择 | 当前理由 | 后续边界 |
|---|---|---|
| 本地 PersistentClient + 内存 BM25Retriever | 开箱即用，向量查询交给 Chroma，不需要独立服务 | BM25 冷构建与全语料评分有成本；限定单实例/单 worker |
| 本地 BGE 与 DeepSeek 分工 | Embedding 与生成解耦，不依赖生成模型提供向量 API | 首次需下载模型，CPU 推理增加本机资源消耗 |
| BM25 + 向量 + RRF + Cross-Encoder | 兼顾异常名精确匹配与自然语言语义，再重排候选 | 增加约 1 GB 模型缓存与查询推理耗时；尚无重排前后的准确率评测 |
| LangGraph Checkpointer | 持久化同一会话；新教学图串行处理同会话请求 | 会话权限仍由上层验证，历史检查点清理需另行配置 |

四库共用 Chroma 持久化目录，collection/manifest 隔离库与版本。旧知识 SQLite 仅作只读迁移源和备份；Checkpoint、任务、资产元数据另存 SQLite。裁剪模型上下文不会自动删除 Checkpoint 中历史请求的代码。Chroma 内部可能存在 chroma.sqlite3，这是 Chroma 自己管理的存储。

## 验证

自动化测试使用可控 Embedding 和假模型验证状态/引用，不消耗 DeepSeek 额度。真实本地 Embedding 评估使用 `evals/retrieval.json` 中的 7 条问题，报告保存为 `data/retrieval-evaluation.json`；只反映示例来源的 Hit@3，不代表代码诊断准确率或并发性能。

旧多 Agent/BGE 早期评估和此前已停止的真实评测继续作为历史记录保留，不代表新教学架构效果。最新全量工程回归 172 项通过，随后新增边界知识关联检查，教学模块单独回归 31 项通过；使用模型替身/模拟 HTTP，同时核验真实 Chroma/BM25 来源，没有付费模型调用。模型接口使用 JSON mode 和 Pydantic 约束，完整结果见教学审核说明。

Java 到 FastAPI 的业务调用尚未实现。Dockerfile 包含四个知识目录；需挂载 Chroma、data 与知识目录并以一个 worker 运行。最新重构验收和迁移结果见仓库根目录 `Chroma重构落地与迁移说明.md`；上述早期评估数据仅保留为历史记录。
