# Anyview AI Agent 评测问题定位、优化与多并发压测记录

## 1. 评测暴露的核心问题与根因

基于 `agent-evaluation-suite` 对 **提交后诊断分析模块（`HomeworkReviewService`）** 与 **主动问答助手模块（`StudentAssistantService`）** 的首次实测，暴露出以下两类真实问题：

1. **偶发 `502 Model Output Error`（稳定性缺陷）**
   - **现象**：首次评测 `DIAG-CORE-05` 及首轮 6 并发压测中 `tle_while`、`missing_loop` 返回 `502 Model Output Error`。
   - **根因排查**（通过探针抓取 DeepSeek 原始 JSON）：
     1. 模型偶发把 `KnowledgePoint` 枚举中的 `loop_invariant` 误填入 `HintFocus` 字段（该字段仅接受 `trace_state`），触发 Pydantic `enum` 校验异常（`ValidationError`）；
     2. `TutoringPromptBuilder.messages` 仅注入了 `knowledge_labels`，未在 `HumanMessage` 中显式列出 `hint_focus_options`；
     3. 模型偶发超出 `error_analysis`（260）/ `root_cause`（300）/ `public_reason`（180）的字符上限，且 `tutoring_model_max_retries=0` 导致单次超长即整单降级失败。

2. **含 RAG 请求的 P50 延迟偏高（8.0–9.8s）**
   - **现象**：优化前 `HomeworkReviewService` 端到端 P50 = `9621.2 ms`，`StudentAssistantService` P50 = `4776.8 ms`。
   - **根因排查**：在 `rerank_mode="auto"` 下，遇到长报错/口语查询导致向量路与 BM25 路 Top-1 不完全一致时，常规首检（`adaptive`）仍触发了本地 CPU `BAAI/bge-reranker-base` Cross-Encoder（耗时约 7 秒）。

---

## 2. 优化方案与代码改动

1. **契约防呆与枚举对齐（零额外 LLM 调用）**
   - [app/tutoring/schemas.py](./app/tutoring/schemas.py)：为 `DiagnosisDecision` 增加 `clamp_model_fields`（`mode="before"`），对超长字符串与列表截断，并将常见近义枚举（如 `loop_invariant` → `trace_state`）映射归一化，过滤不可识别的非关键标签（仍保持 `extra="forbid"` 拦截非法字段）。
   - [app/tutoring/assistant.py](./app/tutoring/assistant.py)：为 `AssistantDecision` 增加 `clamp_fields` 截断与 `knowledge_points` 过滤。
   - [app/tutoring/prompts.py](./app/tutoring/prompts.py)：在 `HumanMessage` 中显式传递 `hint_focus_options`，消除枚举混淆。

2. **首次检索默认旁路高耗时 CPU 重排**
   - [app/settings.py](./app/settings.py)：新增 `tutoring_initial_rerank: bool = False`。
   - [app/knowledge/service.py](./app/knowledge/service.py)：`KnowledgeService.search` / `_search` 增加可选 `rerank: bool | None` 覆盖开关。
   - [app/tutoring/knowledge.py](./app/tutoring/knowledge.py)、[workflow.py](./app/tutoring/workflow.py)、[assistant.py](./app/tutoring/assistant.py)：`adaptive` 首次检索默认传 `rerank=False`（走约 20ms 的 BGE + BM25 + RRF + 来源去重），仅在 `corrective` 按需补检索时保留按需重排。

---

## 3. 优化前后多并发压测对比

### 3.1 单元测试回归
- 命令：`pytest tests/test_tutoring.py tests/test_tutoring_assistant.py tests/test_knowledge.py tests/test_model_protocol.py tests/test_schemas.py tests/test_langsmith_tracing.py -q`
- 结果：**`64 passed, 0 failed`**（退出码 `0`，18.69s）。

### 3.2 服务层 40 路混合并发压测（FastAPI + LangGraph + 真实 Chroma/BM25，协议替身隔离上游网络）
- 场景：20 路跨会话诊断 + 20 路主动问答同时并发（总并发 `40`），外加同 `thread_id` 5 路并发锁竞争校验。
- 实测结果：
  - **成功率**：`40 / 40`（**0.0% 错误率**）
  - **总耗时 / 吞吐量**：`0.929 s`，**`43.04 QPS`**
  - **延迟分布**：`P50 = 706.7 ms` | `P90 = 846.7 ms` | `P99 = 874.3 ms`
  - **同会话并发串行锁**：`5 / 5` 全部成功（总耗时 `228.9 ms`），无状态写冲突。

### 3.3 真实 DeepSeek + 本地 RAG 端到端 6 路并发压测对比

| 模块（6 路并发） | 指标 | 优化前（基线评测 / 修复前） | 优化后（本次实测） | 变化 |
| :--- | :--- | :---: | :---: | :--- |
| **提交后诊断分析** (`HomeworkReviewService`) | **成功率** | 10/11 (单并发) → 4/6 (6并发) | **6 / 6 (100%)** | 消除 `502` 偶发失败 |
| | **P50 延迟** | 9621.2 ms | **3233.7 ms** | **提速 2.98x（-66.4%）** |
| | **P90 / Max** | 10254.0 / 18076.7 ms | **4262.8 / 4463.7 ms** | 显著收敛 |
| | **6并发吞吐** | — | **1.34 QPS** | 上游受限于 LLM API |
| **主动问答助手** (`StudentAssistantService`) | **成功率** | 6 / 6 (100%) | **6 / 6 (100%)** | 保持 100% |
| | **P50 延迟** | 4776.8 ms | **1989.1 ms** | **提速 2.40x（-58.4%）** |
| | **P90 / Max** | 8285.3 / 9770.9 ms | **2398.7 / 2587.0 ms** | 显著收敛 |
| | **6并发吞吐** | — | **2.32 QPS** | 拒答短路 `0.1 ms` |
