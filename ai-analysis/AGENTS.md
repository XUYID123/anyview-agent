# AGENTS.md — Anyview Python AI Analysis (`background/backend/ai-analysis`)

> Scoped rules for the Python FastAPI AI Code Analysis, Teaching Workflow & Hybrid RAG service. Inherited together with root [AGENTS.md](../../../AGENTS.md).

## 1. Verified Architecture Ground Truth

- **Entrypoint**: [app/main.py](./app/main.py) (FastAPI + lifespan managing `DocumentPreprocessor`, `ImageAssetStore`, `knowledge_registry`, `DocumentIngestionService`, `LangSmithTracing`, `HomeworkReviewService`).
- **Active Production Workflow**: The API mounts **`HomeworkReviewService`** (`app/tutoring/workflow.py`) wrapped by `LegacyReviewAdapter`. The legacy 3-role graph in `app/agent/` is retained **only as a historical experiment** and is **not** mounted to API endpoints—do not edit it expecting production API changes.
- **Checkpointer**: `AsyncSqliteSaver` by default (`settings.checkpoint_path`); `InMemorySaver` when `checkpointer_backend == "memory"` (tests).
- **Hybrid RAG & Ingestion**: ChromaDB `1.5.9` (`PersistentClient`) + BM25 (`rank_bm25` + `jieba`) + FastEmbed across multi-mode `knowledge_registry`, plus SQLite-backed `DocumentIngestionService` (Unstructured / MinerU preprocessing). Note: `app.state.resume_upload_lock` is process-local (`asyncio.Lock`), not multi-instance distributed locking.

## 2. Mandatory Python AI Invariants

1. **Scoped LangSmith Tracing**: Keep HTTP middleware `tracing_context(enabled=False, parent=False)` intact so environment variables cannot leak unrelated requests to LangSmith. Only `HomeworkReviewService` opens root traces after validation and auth.
2. **Internal Auth & Eval Trace Security**: Never bypass `X-Internal-Token` checks in routes or `capture_evaluation_trace` middleware. Preserve `TraceRecorder` secret redaction (`deepseek_api_key`, `internal_token`, `langsmith_api_key`, `mineru_api_key`).
3. **Sync Disk I/O Off Event Loop**: Keep Chroma `PersistentClient` initialization and `recover()` wrapped in `asyncio.to_thread(...)`; do not block FastAPI's async event loop.
4. **Recovery Order**: Preserve startup order in `lifespan`: recover Chroma/knowledge stores **before** starting `DocumentIngestionService` task pickup.
5. **No Unverified AI/RAG Claims**: Prompt, workflow, retriever, or chunking changes require real `pytest` runs (and `rag_evaluation/` / `evals/` checks when retrieval or review quality is affected).

## 3. On-Demand Skills & Verification

- Load `anyview-hybrid-rag-ingestion` for ChromaDB, BM25/jieba, FastEmbed, `knowledge_registry`, or `DocumentIngestionService` / MinerU work.
- Load `anyview-agent-workflow-eval` for `HomeworkReviewService`, prompts, DeepSeek model protocol, LangSmith tracing, or evaluation regressions.
- **Verification** (run inside `background/backend/ai-analysis/`):
  - `pytest` (runs the 16 test suites under `tests/`)
  - Targeted regression: `pytest tests/test_tutoring.py tests/test_chroma_hybrid.py`
