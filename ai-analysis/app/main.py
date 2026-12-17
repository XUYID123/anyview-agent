"""FastAPI 应用入口和依赖生命周期管理。"""
# 应用入口：启动时组装解析器、知识库、模型和审核图，关闭时释放 Checkpointer 连接。

import asyncio
import json
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from fastapi.responses import JSONResponse
from langsmith import tracing_context
from app.observability.langsmith_tracing import LangSmithTracing
from app.observability.review_trace import TraceRecorder, span, trace_session
from langgraph.checkpoint.sqlite.aio import AsyncSqliteSaver
from langgraph.checkpoint.memory import InMemorySaver

from app.documents.preprocessing import DocumentPreprocessor
from app.documents.ingestion import DocumentIngestionService
from app.interfaces.routes import router
from app.interfaces.document_ingestion_routes import router as ingestion_router
from app.knowledge.assets import ImageAssetStore
from app.knowledge.factory import create_knowledge_registry, create_knowledge_service
from app.model.deepseek import DeepSeekModel
from app.settings import get_settings
from app.tutoring.assistant import StudentAssistantService
from app.tutoring.workflow import HomeworkReviewService, LegacyReviewAdapter


# 进入上下文时初始化服务依赖；yield 期间提供 API，退出时由异步上下文关闭 SQLite 连接。
@asynccontextmanager
async def lifespan(app: FastAPI):
    # 在应用整个生命周期内保持 SQLite Checkpoint 连接，供请求复用持久化会话。
    settings = get_settings()
    checkpoint_path = Path(settings.checkpoint_path)
    checkpoint_path.parent.mkdir(parents=True, exist_ok=True)

    # 将服务依赖挂到 app.state，路由通过当前 Request 复用它们，不在每次请求重新创建模型。
    app.state.settings = settings
    app.state.document_preprocessor = DocumentPreprocessor(settings)
    app.state.image_assets = ImageAssetStore(settings)
    # 同进程内串行简历写入和索引更新；该锁不提供多进程/多实例互斥。
    app.state.resume_upload_lock = asyncio.Lock()
    # PersistentClient 初始化也是同步磁盘操作，连同组装过程放在线程中。
    app.state.knowledge = await asyncio.to_thread(create_knowledge_service, settings)
    app.state.knowledge_registry = await asyncio.to_thread(create_knowledge_registry, settings, app.state.knowledge)
    # 同步 Chroma 恢复在工作线程执行，先恢复正文/索引提交，再领取入库任务。
    for mode in app.state.knowledge_registry.modes:
        await asyncio.to_thread(app.state.knowledge_registry[mode].recover)
    app.state.document_ingestion = DocumentIngestionService(
        settings, app.state.document_preprocessor, app.state.knowledge_registry, app.state.image_assets,
    )
    # 启动时恢复 SQLite 中断任务；生命周期退出时先等当前入库任务结束。
    await app.state.document_ingestion.start()
    # LangSmith 与本地评估日志独立；只配置一个客户端，不启动额外追踪服务器。
    app.state.langsmith = LangSmithTracing(settings)
    try:
        if settings.deepseek_api_key:
            # 默认使用单一教学 Workflow；旧三角色图只留作历史实验，不再挂到 API。
            model = DeepSeekModel(settings)
            if settings.checkpointer_backend == "memory":
                # 测试模式：仅内存状态，重启会丢失；与 BM25 检索缓存互不关联。
                mem_saver = InMemorySaver()
                app.state.homework_review = HomeworkReviewService(
                    model=model, knowledge=app.state.knowledge_registry, checkpointer=mem_saver, settings=settings,
                    tracing=app.state.langsmith)
                app.state.review_agent = LegacyReviewAdapter(app.state.homework_review)
                app.state.student_assistant = StudentAssistantService(
                    model=model, knowledge=app.state.knowledge_registry, settings=settings, checkpointer=mem_saver,
                )
                yield
            else:
                async with AsyncSqliteSaver.from_conn_string(settings.checkpoint_path) as checkpointer:
                    await checkpointer.setup()
                    app.state.homework_review = HomeworkReviewService(
                        model=model, knowledge=app.state.knowledge_registry, checkpointer=checkpointer, settings=settings,
                        tracing=app.state.langsmith)
                    app.state.review_agent = LegacyReviewAdapter(app.state.homework_review)
                    app.state.student_assistant = StudentAssistantService(
                        model=model, knowledge=app.state.knowledge_registry, settings=settings, checkpointer=checkpointer,
                    )
                    yield
        else:
            app.state.review_agent = None
            app.state.homework_review = None
            app.state.student_assistant = None
            yield
    finally:
        try:
            await app.state.document_ingestion.stop()
        finally:
            await app.state.langsmith.close()


# 创建应用并绑定生命周期，随后挂载统一 /api/v1 路由。
app = FastAPI(
    title="Anyview AI Code Analysis Service",
    version="0.1.0",
    lifespan=lifespan,
)
app.include_router(router)
app.include_router(ingestion_router)


@app.middleware("http")
async def scope_langsmith_tracing(request, call_next):
    """禁止环境开关扩大上传范围；校验和鉴权完成后，审核服务自行开启根追踪。"""
    with tracing_context(enabled=False, parent=False):
        return await call_next(request)


@app.middleware("http")
async def capture_evaluation_trace(request, call_next):
    """仅评估请求开启日志；覆盖请求校验失败，让 422 场景也有真实请求/状态记录。"""
    trace_id = request.headers.get("X-Evaluation-Trace-Id")
    settings = get_settings()
    if request.url.path not in {"/api/v1/code-reviews", "/api/v1/homework-reviews"} or not trace_id:
        return await call_next(request)
    if not settings.evaluation_trace_enabled:
        return JSONResponse(status_code=409, content={"detail": "evaluation trace is disabled"})
    # 与审核路由采用同一身份约束，在读取正文和保存日志前就检查内部 Token。
    if settings.internal_token and request.headers.get("X-Internal-Token") != settings.internal_token:
        return JSONResponse(status_code=401, content={"detail": "invalid internal token"})
    try:
        recorder = TraceRecorder(Path(settings.evaluation_trace_path), trace_id,
                                 secrets=(settings.deepseek_api_key, settings.internal_token,
                                          settings.langsmith_api_key, settings.mineru_api_key))
    except (ValueError, FileExistsError):
        return JSONResponse(status_code=409, content={"detail": "invalid or reused evaluation trace id"})
    raw = await request.body()
    try:
        payload = json.loads(raw)
    except (ValueError, UnicodeDecodeError):
        payload = {"invalid_json": raw.decode("utf-8", errors="replace")}
    with trace_session(recorder), span("request", "POST " + request.url.path, payload) as complete:
        response = await call_next(request)
        complete({"status_code": response.status_code})
        response.headers["X-Evaluation-Trace-Id"] = trace_id
        return response

