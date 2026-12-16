"""代码审核服务的 HTTP 接口层。"""
# HTTP 接口层：鉴权并分发审核、解析、入库、检索和资产请求，将部分业务异常转换为状态码。

import asyncio

from fastapi import APIRouter, File, Form, Header, HTTPException, Query, Request, UploadFile, status
from fastapi.responses import FileResponse, RedirectResponse, JSONResponse
from openai import APIError
from pydantic import ValidationError
from langchain_core.exceptions import OutputParserException
from pathlib import Path

from app.documents.detection import detect_document_type
from app.documents.preprocessing import (
    DocumentParseFailed,
    DocumentParserUnavailable,
    DocumentPreprocessResponse,
    DocumentTooLarge,
    ParserChoice,
    UnsupportedDocumentType,
)
from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse
from app.knowledge.assets import AssetStorageUnavailable, InvalidImageAsset
from app.knowledge.schemas import KnowledgeMode, KnowledgeSearchRequest, KnowledgeSearchResponse
from app.knowledge.service import KnowledgeNotReady
from app.model.deepseek import ModelNotConfiguredError
from app.settings import Settings
from app.tutoring.assistant import ChatIntent, StudentChatRequest, StudentChatResponse
from app.tutoring.policy import TeachingPolicy
from app.tutoring.schemas import ErrorType, TutoringResponse
from app.tutoring.workflow import TutoringServiceError

# 所有接口共用 /api/v1 前缀；tags 和 summary 只用于 OpenAPI 文档展示。
router = APIRouter(prefix="/api/v1", tags=["code-review"])

# 仅在配置内部 Token 时比较请求头；为空时不启用该项鉴权，失败抛 HTTP 401。
def _check_internal_token(
    configured_token: str,
    supplied_token: str | None,
) -> None:
    # 使用可选的内部 Token 保护 Java 服务到 Python 服务的调用。
    if configured_token and supplied_token != configured_token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="invalid internal token",
        )


# 读取限额内文件并调用统一解析器；将格式、大小、不可用、超时及解析错误映射成 HTTP 状态。
@router.post(
    "/documents/preprocess",
    response_model=DocumentPreprocessResponse,
    tags=["documents"],
    summary="Preprocess a document into Markdown and structured elements",
)
async def preprocess_document(
    request: Request,
    file: UploadFile = File(...),
    parser: ParserChoice = Form(default="auto"),
    language: str = Form(default="auto", max_length=32),
    complex_layout: bool = Form(default=False),
    x_internal_token: str | None = Header(default=None),
) -> DocumentPreprocessResponse:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    filename = file.filename or ""
    if not filename:
        raise HTTPException(status_code=400, detail="uploaded file must have a filename")
    try:
        # 最多读取上限加一个字节，以便解析器识别超限，不无限读取上传文件。
        content = await file.read(settings.document_max_bytes + 1)
        return await request.app.state.document_preprocessor.preprocess(
            filename=filename,
            content=content,
            media_type=file.content_type,
            parser=parser,
            language=language,
            complex_layout=complex_layout,
        )
    except UnsupportedDocumentType as exc:
        raise HTTPException(status_code=415, detail=str(exc)) from exc
    except DocumentTooLarge as exc:
        raise HTTPException(status_code=413, detail=str(exc)) from exc
    except DocumentParserUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except TimeoutError as exc:
        raise HTTPException(status_code=504, detail="document parser timed out") from exc
    except DocumentParseFailed as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    finally:
        # 无论解析成功还是失败都关闭上传文件，释放临时资源。
        await file.close()


# 只接受 PDF；解析和提取图像后写简历 Markdown、更新独立索引，失败时恢复原文件。
@router.post(
    "/knowledge/resume/upload",
    tags=["knowledge"],
    summary="Preprocess a resume PDF and add it to the isolated resume knowledge base",
)
async def upload_resume_to_knowledge(
    request: Request,
    file: UploadFile = File(...),
    parser: ParserChoice = Form(default="auto"),
    language: str = Form(default="zh", max_length=32),
    complex_layout: bool = Form(default=False),
    x_internal_token: str | None = Header(default=None),
) -> dict:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    filename = file.filename or ""
    if not filename:
        raise HTTPException(status_code=400, detail="uploaded file must have a filename")
    try:
        # 最多读取上限加一个字节，以便解析器识别超限，不无限读取上传文件。
        content = await file.read(settings.document_max_bytes + 1)
        if len(content) > settings.document_max_bytes:
            raise DocumentTooLarge("document exceeds the configured upload limit")
        # 简历业务只接受 PDF，但允许用户文件名错写后缀；内容识别优先于后缀。
        detected = detect_document_type(content)
        if (detected is not None and detected.extension != ".pdf") or (
            detected is None and Path(filename).suffix.lower() != ".pdf"
        ):
            raise UnsupportedDocumentType("resume upload requires a PDF file")
        parsed = await request.app.state.document_preprocessor.preprocess(
            filename=filename,
            content=content,
            media_type=file.content_type,
            parser=parser,
            language=language,
            complex_layout=complex_layout,
        )
        # 将 Base64 图片独立保存并替换为资产链接，防止大段图片编码进入文本索引。
        searchable_markdown, assets = await asyncio.to_thread(
            request.app.state.image_assets.extract_and_store, parsed.markdown, parsed.sha256,
        )
        service = request.app.state.knowledge_registry["resume"]
        markdown = (
            "---\ntitle: 个人简历\nlanguage: zh\ncategory: resume\n"
            "tags: 后端, Agent, 项目经历\n---\n\n" + searchable_markdown.strip() + "\n"
        )
        # 串行执行简历替换和索引更新；先留旧文件备份，失败时恢复旧正文。
        async with request.app.state.resume_upload_lock:
            # 与正式入库共享知识服务的发布锁，防止两个入口修改目录时彼此覆盖。
            index_result = await asyncio.to_thread(service.publish_markdown, "resume.md", markdown)
        response = parsed.model_dump()
        response["markdown"] = searchable_markdown
        return {
            "knowledge_base": "resume",
            **response,
            "embedded_images_extracted": searchable_markdown.count("asset://"),
            "image_assets": [asset.public_dict() for asset in assets],
            "stored_markdown": "resume.md",
            "index": index_result,
        }
    except InvalidImageAsset as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except AssetStorageUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except UnsupportedDocumentType as exc:
        raise HTTPException(status_code=415, detail=str(exc)) from exc
    except DocumentTooLarge as exc:
        raise HTTPException(status_code=413, detail=str(exc)) from exc
    except DocumentParserUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except TimeoutError as exc:
        raise HTTPException(status_code=504, detail="document parser timed out") from exc
    except DocumentParseFailed as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    finally:
        # 无论解析成功还是失败都关闭上传文件，释放临时资源。
        await file.close()


# 鉴权后在线程中查询图像元数据，隐藏存储 object_key；不存在返回 404。
@router.get("/knowledge/assets/{asset_id}/metadata", tags=["knowledge"])
async def get_knowledge_asset_metadata(
    asset_id: str, request: Request, x_internal_token: str | None = Header(default=None),
) -> dict:
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    try:
        asset = await asyncio.to_thread(request.app.state.image_assets.get, asset_id)
    except AssetStorageUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    if asset is None:
        raise HTTPException(status_code=404, detail="image asset not found")
    return asset.public_dict()


# 查找资产；本地返回文件，S3 返回短期签名 URL 的重定向；响应禁止缓存。
@router.get("/knowledge/assets/{asset_id}", tags=["knowledge"])
async def get_knowledge_asset(
    asset_id: str, request: Request, x_internal_token: str | None = Header(default=None),
):
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    store = request.app.state.image_assets
    try:
        asset = await asyncio.to_thread(store.get, asset_id)
    except AssetStorageUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    if asset is None:
        raise HTTPException(status_code=404, detail="image asset not found")
    # S3 不经 API 转发图像字节，而是给出短期签名地址；本地后端直接返回文件。
    if store.backend == "s3":
        try:
            url = await asyncio.to_thread(store.signed_url, asset)
        except AssetStorageUnavailable as exc:
            raise HTTPException(status_code=503, detail=str(exc)) from exc
        return RedirectResponse(url, status_code=307, headers={"Cache-Control": "private, no-store"})
    path = store.local_path(asset)
    if not path.is_file():
        raise HTTPException(status_code=404, detail="image asset file not found")
    return FileResponse(
        path, media_type=asset.media_type, filename=None,
        headers={"Cache-Control": "private, no-store", "X-Content-Type-Options": "nosniff"},
    )


# 检查内部身份和模型配置，异步运行审核 Agent；知识/配置不可用返回 503，超时返回 504。
@router.post(
    "/code-reviews",
    response_model=CodeReviewResponse,
    summary="Analyze a student's code and runtime failure",
)
async def create_code_review(
    payload: CodeReviewRequest,
    request: Request,
    x_internal_token: str | None = Header(default=None),
) -> CodeReviewResponse:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    # 配置错误统一返回 503，便于调用方识别 AI 服务不可用。
    # 未配置模型也允许服务启动，但审核入口在这里明确返回 503。
    agent = getattr(request.app.state, "review_agent", None)
    if agent is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="DEEPSEEK_API_KEY is not configured",
        )
    try:
        return await agent.review(payload)
    except TutoringServiceError as exc:
        # 老调用方保留 detail 故障外壳；正文不暴露供应商错误消息、密钥或生成答案。
        raise HTTPException(status_code=exc.outcome.http_status, detail=str(exc)) from exc
    except (ModelNotConfiguredError, KnowledgeNotReady) as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        ) from exc
    except TimeoutError as exc:
        raise HTTPException(
            status_code=status.HTTP_504_GATEWAY_TIMEOUT,
            detail="AI model request timed out",
        ) from exc
    except (APIError, ValidationError, OutputParserException) as exc:
        # 模型上游失败与结构不合格不是用户请求校验失败；日志保留类型，接口不输出供应商敏感信息。
        raise HTTPException(status_code=502, detail=f"AI provider failure: {type(exc).__name__}") from exc


# 专用教学接口严格返回五个字段；审核服务失败保持同一 JSON 结构，同时使用真实错误状态码。
@router.post("/homework-reviews", response_model=TutoringResponse,
             summary="Diagnose homework with Socratic hints and a bounded retrieval workflow",
             responses={503: {"model": TutoringResponse}, 504: {"model": TutoringResponse}, 502: {"model": TutoringResponse}})
async def create_homework_review(
    payload: CodeReviewRequest, request: Request, x_internal_token: str | None = Header(default=None),
):
    """HTTP 层只负责鉴权、调用业务服务和传达状态；所有教学规则由 TeachingPolicy 执行。"""
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    service = getattr(request.app.state, "homework_review", None)
    if service is None:
        return JSONResponse(status_code=503, content=TeachingPolicy.unavailable(ErrorType.SERVICE).model_dump(mode="json"))
    outcome = await service.review_detailed(payload)
    # 云端追踪编号走响应头，保持学生正文严格只有原来的五个字段。
    headers = {"X-Review-Id": outcome.review_id}
    if outcome.langsmith_run_id:
        headers["X-LangSmith-Run-Id"] = outcome.langsmith_run_id
    return JSONResponse(status_code=outcome.http_status, content=outcome.response.model_dump(mode="json"),
                        headers=headers)


# 学生主动问答多意图助手：支持审题、概念答疑、报错翻译、局部追问及防套话/考试模式拦截。
@router.post("/tutoring/chat", response_model=StudentChatResponse,
             summary="Interactive student assistant with intent routing and anti-leak guardrails",
             responses={502: {"model": StudentChatResponse}, 503: {"model": StudentChatResponse}, 504: {"model": StudentChatResponse}})
async def tutoring_chat(
    payload: StudentChatRequest, request: Request, x_internal_token: str | None = Header(default=None),
):
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    assistant = getattr(request.app.state, "student_assistant", None)
    if assistant is None:
        return JSONResponse(
            status_code=503,
            content=StudentChatResponse(
                status="error",
                intent=ChatIntent.CONCEPT_QA,
                reply_points=["AI 学习助手未配置模型密钥，暂不可用。"],
                guiding_question="请先参考课程资料或题目约束继续排查？",
            ).model_dump(mode="json"),
        )
    response, http_status = await assistant.chat(payload)
    return JSONResponse(status_code=http_status, content=response.model_dump(mode="json"))


# 按请求选择知识库和可选快照，检索 Top-K 并返回来源列表；索引不可用返回 503。
@router.post(
    "/knowledge/search",
    response_model=KnowledgeSearchResponse,
    summary="Search programming knowledge",
)
async def search_knowledge(
    payload: KnowledgeSearchRequest,
    request: Request,
    x_internal_token: str | None = Header(default=None),
) -> KnowledgeSearchResponse:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    try:
        items = await request.app.state.knowledge_registry[payload.knowledge_base].search(
            query=payload.query, language=payload.language, top_k=payload.top_k,
            snapshot_version=payload.snapshot_version,
        )
    except KnowledgeNotReady as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    return KnowledgeSearchResponse(items=items)


# 在线程中重建 Chroma/BM25，避免同步向量化和本地索引操作阻塞事件循环。
@router.post("/knowledge/reload", summary="Rebuild the persistent RAG index")
async def reload_knowledge(
    request: Request,
    x_internal_token: str | None = Header(default=None),
    knowledge_base: KnowledgeMode = Query(default="adaptive"),
) -> dict:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    return await asyncio.to_thread(request.app.state.knowledge_registry[knowledge_base].reload)


# 返回指定知识库的索引就绪状态、版本、片段数和模型信息。
@router.get("/knowledge/status")
async def knowledge_status(request: Request, x_internal_token: str | None = Header(default=None),
                           knowledge_base: KnowledgeMode = Query(default="adaptive")) -> dict:
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    return await asyncio.to_thread(request.app.state.knowledge_registry[knowledge_base].status)


# 查询注册表中所有知识库状态，便于检查四套索引是否准备好。
@router.get("/knowledge/status/all")
async def all_knowledge_status(request: Request, x_internal_token: str | None = Header(default=None)) -> dict:
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)
    return await asyncio.to_thread(request.app.state.knowledge_registry.status)


# 只表示接口能响应及密钥是否存在；不验证模型连通性、知识就绪或端到端审核。
@router.get("/health", include_in_schema=False)
async def health(request: Request) -> dict[str, bool | str]:
    settings: Settings = request.app.state.settings
    return {
        "ok": True,
        "model_configured": bool(settings.deepseek_api_key),
        "evaluation_trace_enabled": settings.evaluation_trace_enabled,
        "review_architecture": "tutoring-workflow-v1",
    }

