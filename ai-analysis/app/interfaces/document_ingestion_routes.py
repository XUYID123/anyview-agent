"""正式文档入库 HTTP 接口：提交持久化任务、查询状态和取回产物。"""

import asyncio
from pathlib import Path
import sqlite3

from fastapi import APIRouter, Depends, File, Form, Header, HTTPException, Request, UploadFile
from fastapi.responses import FileResponse

from app.documents.contracts import DocumentParseFailed, DocumentTooLarge, ParsedResult, ParserChoice
from app.documents.ingestion_store import DocumentIngestionResponse
from app.interfaces.routes import _check_internal_token
from app.knowledge.schemas import KnowledgeMode


def require_internal_token(request: Request, x_internal_token: str | None = Header(default=None)) -> None:
    """沿用项目现有的内部 Token 鉴权，不将文件下载单独开放。"""
    _check_internal_token(request.app.state.settings.internal_token, x_internal_token)


router = APIRouter(prefix="/api/v1/documents", tags=["document-ingestion"], dependencies=[Depends(require_internal_token)])


@router.post("/ingest", response_model=DocumentIngestionResponse, status_code=202)
async def ingest_document(
    request: Request, file: UploadFile = File(...),
    knowledge_base: KnowledgeMode = Form(default="adaptive"),
    parser: ParserChoice = Form(default="auto"), language: str = Form(default="auto", max_length=32),
    complex_layout: bool = Form(default=False), title: str = Form(default="", max_length=500),
    knowledge_language: str = Form(default="general", max_length=32),
    category: str = Form(default="general", max_length=100), tags: str = Form(default="", max_length=500),
) -> DocumentIngestionResponse:
    """202 仅表示输入已保存并排队；客户端查询 READY 后才可认为索引完成。"""
    try:
        if not file.filename:
            raise HTTPException(status_code=400, detail="uploaded file must have a filename")
        content = await file.read(request.app.state.settings.document_max_bytes + 1)
        return await request.app.state.document_ingestion.ingest(
            filename=file.filename, content=content, media_type=file.content_type,
            knowledge_base=knowledge_base, parser=parser, language=language,
            complex_layout=complex_layout, title=title, knowledge_language=knowledge_language,
            category=category, tags=tags,
        )
    except DocumentTooLarge as exc:
        raise HTTPException(status_code=413, detail=str(exc)) from exc
    except DocumentParseFailed as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except KeyError as exc:
        raise HTTPException(status_code=422, detail="requested knowledge base is not configured") from exc
    except (OSError, sqlite3.Error) as exc:
        raise HTTPException(status_code=503, detail="document storage is unavailable") from exc
    finally:
        await file.close()


@router.get("/{document_id}", response_model=DocumentIngestionResponse)
async def document_status(document_id: str, request: Request) -> DocumentIngestionResponse:
    """返回持久化阶段和失败类型，查询不会触发重复解析。"""
    try:
        return await request.app.state.document_ingestion.get(document_id)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail="document not found") from exc
    except sqlite3.Error as exc:
        raise HTTPException(status_code=503, detail="document task storage is unavailable") from exc


@router.post("/{document_id}/retry", response_model=DocumentIngestionResponse, status_code=202)
async def retry_document(document_id: str, request: Request) -> DocumentIngestionResponse:
    """重新处理同一份已保存的原文件，无需客户端再次上传。"""
    try:
        return await request.app.state.document_ingestion.retry(document_id)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail="document not found") from exc
    except ValueError as exc:
        raise HTTPException(status_code=409, detail=str(exc)) from exc
    except sqlite3.Error as exc:
        raise HTTPException(status_code=503, detail="document task storage is unavailable") from exc


async def _artifact(request: Request, document_id: str, name: str) -> tuple[Path, str]:
    """统一区分不存在的文档和尚未产生的解析产物。"""
    try:
        return await request.app.state.document_ingestion.artifact(document_id, name)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail="document not found") from exc
    except FileNotFoundError as exc:
        raise HTTPException(status_code=409, detail="document artifact is not available yet") from exc
    except sqlite3.Error as exc:
        raise HTTPException(status_code=503, detail="document task storage is unavailable") from exc


@router.get("/{document_id}/original")
async def download_original(document_id: str, request: Request) -> FileResponse:
    """原文件以附件形式返回，文件名只取任务记录，不接受下载路径参数。"""
    path, filename = await _artifact(request, document_id, "original.bin")
    return FileResponse(path, filename=filename, media_type="application/octet-stream")


@router.get("/{document_id}/markdown")
async def download_markdown(document_id: str, request: Request) -> FileResponse:
    """即使索引失败，已经完成的 Markdown 仍可下载检查。"""
    path, filename = await _artifact(request, document_id, "document.md")
    return FileResponse(path, filename=filename, media_type="text/markdown")


@router.get("/{document_id}/result", response_model=ParsedResult)
async def parsed_result(document_id: str, request: Request) -> ParsedResult:
    """返回已持久化的结构化解析结果，字段与预览接口保持一致。"""
    path, _ = await _artifact(request, document_id, "parsed.json")
    # 结果文件不超过已处理的文档规模；同步读操作交给工作线程。
    raw = await asyncio.to_thread(path.read_bytes)
    return ParsedResult.model_validate_json(raw)
