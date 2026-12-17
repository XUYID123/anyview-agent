# Anyview AI Code Analysis & Tutoring Agent (`ai-analysis`)

> 本服务是 Anyview 编程学习平台的独立 Python FastAPI AI 引擎，负责**学生提交代码后的诊断分析**与**学生主动问答学习辅导**。
> 为方便快速理解项目，本文档严格分为两大块：**「一、项目代码内容」** 与 **「二、项目文件内容」**。

---

## 一、项目代码内容（核心逻辑与模块协作）

### 1.1 整体调用链路

```text
Java 业务服务 ──(HTTP + X-Internal-Token)──► FastAPI 接口层 (app/interfaces/)
                                               │
        ┌──────────────────────────────────────┼──────────────────────────────────────┐
        ▼                                      ▼                                      ▼
【业务模块 1：提交后诊断】              【业务模块 2：主动问答助手】           【离线文档入库与检索】
HomeworkReviewService                  StudentAssistantService                 DocumentIngestionService
(app/tutoring/workflow.py)             (app/tutoring/assistant.py)             (app/documents/ingestion.py)
  ├─ prepare (证据/AST/Diff/L1-L3)       ├─ classify_chat_intent (5意图)         ├─ MinerU / Unstructured 解析
  ├─ initial_rag (adaptive)              ├─ 要答案拒答 / exam考试拦截 (0.1ms)    ├─ ImageAssetStore 抽离图片
  ├─ diagnose (DeepSeek 枚举+解释)       ├─ adaptive 混合检索                    ├─ Markdown 标题+重叠切分
  ├─ retrieve_more (corrective ≤1)       ├─ DeepSeek 受控问答 + Citation核验     └─ Chroma/BM25 原子快照发布
  ├─ render (TeachingPolicy 防泄题)       └─ 代码块清洗后返回引导问题
  └─ remember (AsyncSqliteSaver)
        │                                      │
        └──────────────────┬───────────────────┘
                           ▼
        【底座 1：混合 RAG 检索引擎 (app/knowledge/)】
        BGE-small-zh 向量 + jieba/BM25 关键词 → RRF 融合 → 来源去重(max=1) → 按需 Rerank → 快照版本核验
                           │
                           ▼
        【底座 2：模型适配与可观测/评测 (app/model/, app/observability/, app/evaluation/)】
        DeepSeek JSON Mode | LangSmith 脱敏追踪 | 本地 TraceRecorder | LLM-as-a-Judge 评测
```

---

### 1.2 各代码目录核心职责

#### 1. 入口与配置层：`app/main.py`、`app/settings.py`
* **[app/main.py](./app/main.py)**：FastAPI 入口与 `lifespan` 生命周期管理。
  * 启动时按序完成：初始化 `DocumentPreprocessor` / `ImageAssetStore` → 加载 `knowledge_registry` → 执行四库崩溃恢复（`recover()`）→ 启动后台入库队列 → 挂载 `AsyncSqliteSaver` 检查点、诊断服务 `homework_review` 与主动问答服务 `student_assistant`。
  * 注册两个 HTTP 中间件：`scope_langsmith_tracing`（默认屏蔽无关请求向 LangSmith 上报）与 `capture_evaluation_trace`（仅带评测头且鉴权通过时记录脱敏日志）。
* **[app/settings.py](./app/settings.py)**：基于 `pydantic-settings` 的集中配置中心，所有相对路径统一锚定 `SERVICE_ROOT`（`ai-analysis/` 目录）。

#### 2. HTTP 接口层：`app/interfaces/`
* **[routes.py](./app/interfaces/routes.py)**：提供全部 `/api/v1/*` 路由（统一支持 `X-Internal-Token` 内部鉴权）：
  * `POST /api/v1/homework-reviews`：提交后诊断主接口（返回严格 5 字段 `TutoringResponse`）；
  * `POST /api/v1/code-reviews`：旧版兼容外壳（底层复用 `LegacyReviewAdapter` 调同一套教学工作流，不传出题解正文）；
  * `POST /api/v1/tutoring/chat`：主动问答学习助手接口（返回 `StudentChatResponse`）；
  * `POST /api/v1/knowledge/search`、`POST /api/v1/knowledge/reload`、`GET /api/v1/knowledge/status*`：知识检索与增量重建；
  * `POST /api/v1/documents/preprocess`、`POST /api/v1/knowledge/resume/upload`：文档预处理与简历 PDF 隔离入库；
  * `GET /api/v1/health`：健康检查。
* **[document_ingestion_routes.py](./app/interfaces/document_ingestion_routes.py)**：正式文档异步入库（`POST /api/v1/documents/ingest` 返回 202）、任务状态查询、结果下载与失败重试。
* **[schemas.py](./app/interfaces/schemas.py)**：对外请求的严格 Pydantic 契约（`CodeReviewRequest`、`SandboxFeedback`、`FailedCase` 等）。

#### 3. 核心教学与 Agent 业务层：`app/tutoring/`
* **[workflow.py](./app/tutoring/workflow.py)**（`HomeworkReviewService`）：
  * 基于 LangGraph 的 **6 节点状态机**：`prepare → initial_rag → diagnose ↔ retrieve_more → render → remember`。
  * **并发与会话隔离**：使用 `tutoring-v1:` + `(thread_id, student_id, exercise_id, question_id)` SHA-256 哈希做检查点键防串题；通过 `WeakValueDictionary` + `asyncio.Lock` 实现同会话串行、跨会话高并发；外层带 `asyncio.timeout` 超时熔断。
  * **分流原则**：明确通过（`feedback.passed`）直接短路（0 次 LLM）；所有失败（含编译失败、运行时异常、WA、TLE）全部进入 RAG + 大模型诊断。
* **[assistant.py](./app/tutoring/assistant.py)**（`StudentAssistantService`）：
  * 基于 LangGraph + `Checkpointer`（`tutoring-chat-v1:` 隔离命名空间 + 4 轮对话记忆）实现 **两级意图路由** 与 **三模式并发控制**：
    * **三模式并发控制（`delivery_mode`）**：支持 `queue`（排队等待前问完成并继承记忆）、`interrupt`（立即取消前问且不污染记忆，优先回答新问）与 `merge`（取消前问并自动合并原问题/上下文与补充提问重新回答）；
    * Level 1 确定性门控（`0.1ms`）：`exam` 考试全禁用、显性索要答案拒答、缺上下文澄清（`clarification_needed`），以及报错/代码行快路径直通；
    * Level 2 轻量 LLM 路由（8+1 意图）：识别 `problem_understanding`、`approach_guidance`、`concept_qa`、`error_explain`、`code_question`、`test_case_help`、隐晦 `solution_request` 与 `out_of_scope` 越界闲聊，仅对需要知识的意图触发 RAG。
* **[schemas.py](./app/tutoring/schemas.py)**：定义内部强约束结构 `DiagnosisDecision`（`extra="forbid"`）和对外 5 字段 `TutoringResponse`。包含 `clamp_model_fields` 前置归一化（映射近义 `HintFocus` 别名如 `loop_invariant → trace_state`、截断偶发超长文本），防止 `502` 校验失败。
* **[policy.py](./app/tutoring/policy.py)**（`TeachingPolicy`）：
  * 核验沙箱客观事实优先权、清空越界行号、剔除非法引用、弱证据（`<0.55`）降级 `Uncertain`；
  * 用正则剥离 Markdown 代码块防泄题，组装「报错分析 / 错误原因 / 修改提示」（叠加 L1→L3 阶梯自检提示）。
* **[feedback.py](./app/tutoring/feedback.py)**（`SandboxFeedbackParser`）：解析编译/运行输出与失败用例，仅对 Python 执行只读 `ast.parse`（>50KB 跳过），**绝不执行学生代码**。
* **[prompts.py](./app/tutoring/prompts.py)**（`TutoringPromptBuilder`）：公平按文件分配源码字符预算、计算连续提交的行级 Diff（`build_submission_diff`）、显式注入 `hint_focus_options` 与 `knowledge_labels`。
* **[knowledge.py](./app/tutoring/knowledge.py)**（`TutoringRetriever`、`QuestionKnowledgeProvider`）：锁定 `adaptive` / `corrective` 快照版本；首检默认关闭 CPU 重排（`tutoring_initial_rerank=False`）走极速 RRF，仅在补检时按需放开。

#### 4. 混合 RAG 知识引擎：`app/knowledge/`
* **[service.py](./app/knowledge/service.py)**（`KnowledgeService`）：
  * **增量入库与原子发布**：按 `chunk_id` 复用未变更块向量，新向量写入 Chroma 临时 collection 并验证 BM25 可查后，才原子切换 JSON manifest 指针；写前记录 `.publication.json` 日志保证异常撤回。
  * **混合检索**：`BAAI/bge-small-zh-v1.5` 向量召回（`min_similarity >= 0.45`）+ `jieba/rank_bm25` 关键词召回 → RRF 融合 → `_should_rerank` 按需触发重排 → `_select_top_k` 按文档来源去重（`max_chunks_per_source=1`）并回填。
* **[registry.py](./app/knowledge/registry.py)**：管理四套独立知识库（`adaptive`、`corrective`、`self`、`resume`），提供 `pin_versions` 版本固定与 `validate_source` 快照正文一致性核验。
* **其余组件**：`chroma_store.py`（Chroma `PersistentClient` 封装）、`bm25.py`（内存级 BM25 缓存与分词）、`splitter.py`（Markdown 标题 + 重叠切分）、`loader.py`（文档加载）、`snapshots.py`（manifest 管理）、`assets.py`（图片资产管理）、`ingest.py` / `migrate.py` / `rollback.py`（命令行建库、旧 SQLite 迁移与快照回滚）。

#### 5. 文档预处理与异步入库：`app/documents/`
* **[preprocessing.py](./app/documents/preprocessing.py)** + **[factory.py](./app/documents/factory.py)**：按内容识别自动路由解析器（PDF/图片走 `mineru.py`，表格走 `spreadsheet.py`，纯文本走 `plain_text.py`，其余走 `unstructured.py`，失败有 `fallback.py`）。
* **[ingestion.py](./app/documents/ingestion.py)** + **[ingestion_store.py](./app/documents/ingestion_store.py)** + **[storage.py](./app/documents/storage.py)**：单进程持久化入库队列（SQLite 状态管理），支持重启断点续跑与原文件/解析产物原子存储。

#### 6. 模型适配、可观测性与评测：`app/model/`、`app/observability/`、`app/evaluation/`、`app/agent/`
* **`app/model/`**：`deepseek.py`（DeepSeek ChatOpenAI JSON Mode 封装与重试控制）、`embedding.py`（FastEmbed ONNX BGE）、`reranker.py`（Cross-Encoder `bge-reranker-base` 延迟加载）。
* **`app/observability/`**：`langsmith_tracing.py`（递归脱敏客户端）、`review_trace.py`（本地事件流 Trace 记录器）。
* **`app/evaluation/`**：离线代码审核评估工具链（`run.py`、`scoring.py`、`report.py`、`baseline.py`、`dataset.py`、`regrade.py`）。
* **`app/agent/`**：**历史三角色并行多 Agent 实验代码**（`graph.py`、`specialist.py`、`memory.py`），仅作旧回归参考，默认 API 不调用。

---

### 1.3 本地运行、建库与测试命令

```powershell
# 1. 进入目录并激活虚拟环境
cd background/backend/ai-analysis
.\.venv\Scripts\Activate.ps1

# 2. 构建/更新四套知识库本地 Chroma 索引（首次会下载 Embedding 模型）
.\.venv\Scripts\python.exe -m app.knowledge.ingest

# 3. 启动 FastAPI 服务（单实例单 worker）
uvicorn app.main:app --reload --port 8000

# 4. 运行核心单元、协议、知识库与链路追踪回归测试
.\.venv\Scripts\python.exe -m pytest tests/test_tutoring.py tests/test_tutoring_assistant.py tests/test_knowledge.py tests/test_model_protocol.py tests/test_schemas.py tests/test_langsmith_tracing.py -q
```

---

## 二、项目文件内容（完整目录与文件清单）

以下对应 `background/backend/ai-analysis/` 目录下的真实文件结构与用途说明：

```text
background/backend/ai-analysis/
├── README.md                          # 本文档：Agent 模块代码逻辑与文件结构总览
├── AGENTS.md                          # Python AI 服务开发红线与约束规范（Agent Harness）
├── EVALUATION_OPTIMIZATION_LOG.md     # ★ 评测问题排查、修复方案与 40/6 并发压测对比台账
├── RAG.md                             # 混合 RAG 架构设计、参数说明与接口示例
├── LANGSMITH.md                       # LangSmith 作用域追踪、脱敏与验收指南
├── LANGSMITH-验收.json                # LangSmith 验收样例记录
├── Dockerfile                         # AI 服务容器构建文件
├── requirements.txt                   # 生产运行依赖清单
├── requirements-dev.txt               # 开发与测试依赖清单
├── .env.example                       # 环境变量配置模板（含 DeepSeek/MinerU/LangSmith 等项）
├── .env                               # 本地私密配置（已被 .gitignore 忽略，绝不入库）
├── .gitignore                         # 忽略 .venv/、.env、chroma_db/、data/、*.sqlite3 等
│
├── app/                               # 核心业务源码包（详见第一部分）
│   ├── main.py                        # FastAPI 入口与 lifespan 生命周期
│   ├── settings.py                    # Pydantic 配置中心
│   ├── interfaces/                    # HTTP 路由与 DTO（routes.py, document_ingestion_routes.py, schemas.py）
│   ├── tutoring/                      # ★ 核心业务（workflow.py, assistant.py, policy.py, schemas.py, feedback.py, prompts.py, knowledge.py）
│   ├── knowledge/                     # 四库混合检索与原子快照（service.py, registry.py, chroma_store.py, bm25.py, splitter.py, ingest.py 等）
│   ├── documents/                     # 文档解析与异步入库（preprocessing.py, ingestion.py, mineru.py, unstructured.py 等）
│   ├── model/                         # 模型层（deepseek.py, embedding.py, reranker.py）
│   ├── observability/                 # 追踪与脱敏（langsmith_tracing.py, review_trace.py）
│   ├── evaluation/                    # 离线评估运行器与打分器（run.py, scoring.py, report.py 等）
│   └── agent/                         # 历史三角色实验图（默认不挂载）
│
├── knowledge_base/                    # 【知识库 1】adaptive 常规初检原始 Markdown 资料（含 documents/ 入库产物）
├── knowledge_base_corrective/         # 【知识库 2】corrective 按需补检索原始 Markdown 资料
├── knowledge_base_self/               # 【知识库 3】self 审核规则与自检资料
├── knowledge_base_resume/             # 【知识库 4】resume 隔离简历库（resume.md 已被 .gitignore 忽略）
│
├── resources/                         # 静态业务配置资源
│   └── tutoring_questions.json        # 演示/内置题目的考点与易错点配置目录
│
├── examples/                          # 接口调用示例数据
│   └── tutoring_request.json          # /api/v1/homework-reviews 请求体示例
│
├── evals/                             # 评测基准数据集与最新评测/压测归档结果
│   ├── retrieval.json                 # RAG 检索基准测试集
│   ├── review_knowledge_queries.json  # 审核知识查询测试样例
│   ├── review_knowledge_sources.json  # 审核知识来源标准样例
│   ├── code_review/                   # 代码审核评测数据集（dataset.jsonl, contracts.jsonl, manifest.json, README.md）
│   ├── module1_eval_report.json       # ★ 2026-12-17 17 题分层 Agent 评测原始报告（问答 99.0 / 诊断 90.91）
│   ├── load_test_report.json          # ★ 2026-12-17 40 并发服务压测 & 6 并发真实 LLM 压测原始报告
│   ├── assistant_v2_eval_report.json  # ★ 2026-12-17 主动问答 v2（两级路由/多轮记忆/考试全禁用）实测报告
│   ├── skill_eval_v2_report.json      # ★ 2026-12-17 基于 agent-evaluation-suite 的 14 题全量评测报告（99.57 分）
│   └── load_test_v2_report.json       # ★ 2026-12-17 v2 40 并发（52.58 QPS）+ 真实 LLM 6/8 并发压测报告
│
├── tests/                             # Pytest 自动化测试套件（17 个测试文件）
│   ├── test_tutoring.py               # 提交后诊断工作流、L1-L3、Code Diff、防泄题与校验截断单测
│   ├── test_tutoring_assistant.py     # 主动问答助手 5 意图、防套话拒答、考试拦截与鉴权单测
│   ├── test_knowledge.py              # 混合检索、来源去重、按需重排与增量更新单测
│   ├── test_chroma_hybrid.py          # 真实 Chroma PersistentClient 与 BM25 跨进程重启集成测试
│   ├── test_knowledge_api.py          # 知识检索/重载 HTTP 接口测试
│   ├── test_document_preprocessing.py # 文档解析（MinerU/Unstructured/格式探测）单测
│   ├── test_document_ingestion.py     # 异步入库队列与崩溃恢复测试
│   ├── test_model_protocol.py         # DeepSeek JSON Mode 与不可信输入隔离协议测试
│   ├── test_langsmith_tracing.py      # LangSmith 脱敏与作用域隔离测试
│   ├── test_schemas.py                # 对外请求契约测试
│   ├── test_rag_agent.py              # 历史三角色实验图回归测试
│   └── test_review_evaluation.py / test_evaluation_*.py  # 离线评估流水线、基线与审计测试
│
├── tools/                             # 运维与离线评估脚本工具
│   ├── import_review_knowledge.py     # 知识导入脚本
│   ├── verify_review_knowledge.py     # 知识库校验脚本
│   ├── evaluate.ps1                   # 自动化评估执行脚本
│   ├── audit_evaluation.py / capture_evaluation_baseline.py / export_evaluation_package.py / organize_evaluation.py / recover_evaluation.py / regrade_failed_evaluations.py
│
└── 【运行时本地数据目录（均已 .gitignore 忽略）】
    ├── .venv/                         # Python 虚拟环境
    ├── chroma_db/                     # 本地持久化 ChromaDB 向量集合
    ├── data/                          # SQLite 检查点 (checkpoints.sqlite3)、入库队列 (documents.sqlite3)、快照 manifest (knowledge_snapshots/)、原文件与图片资产
    ├── blobs/                         # 二进制临时对象存储
    ├── .qa/                           # 本地 QA 临时产物
    └── .pytest_cache/                 # Pytest 缓存
```

---

### 补充：仓库根目录相关配套文档（供跨模块参考）
* **简历与面试讲解**（仓库根目录 `../../`）：
  * [Anyview-Agent面试逐字稿与项目讲解.md](../../../Anyview-Agent面试逐字稿与项目讲解.md)
  * [Anyview-简历项目亮点-Agent模块.md](../../../Anyview-简历项目亮点-Agent模块.md)
  * [Anyview-Python-Agent与RAG设计及面试准备.md](../../../Anyview-Python-Agent与RAG设计及面试准备.md)
* **54 题独立 RAG 消融评测套件**（仓库根目录 `../../../rag_evaluation/`）：
  * [RAG_EVALUATION_REPORT.md](../../../rag_evaluation/RAG_EVALUATION_REPORT.md)（含 `Hit@3 = 97.8%`、`MRR = 0.946` 与重排耗时分析）
