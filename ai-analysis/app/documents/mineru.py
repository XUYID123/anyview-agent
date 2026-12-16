"""复杂版式策略：MinerU V1 上传、任务轮询和结果下载。"""
import asyncio
from hashlib import sha256
import time
from typing import Any
from urllib.parse import urljoin, urlsplit

import httpx

from app.documents.base import BaseDocumentParser
from app.documents.contracts import (
    DocumentParseFailed, DocumentParserUnavailable, DocumentPreprocessError,
    DocumentTooLarge, ParsedResult, UnsupportedDocumentType,
)
from app.settings import Settings


class PDFAndImageParser(BaseDocumentParser):
    """MinerU 网络策略；请求状态均为局部变量，可安全复用同一实例。"""

    name = "mineru"

    def __init__(self, settings: Settings):
        self.settings = settings

    async def parse(self, filename: str, content: bytes, media_type: str, **kwargs: Any) -> ParsedResult:
        # 已由统一入口计算的哈希复用于上传协议和标准结果。
        markdown, warnings = await self._parse_markdown(filename, content, media_type, kwargs.get("sha256"))
        return self.build_result(filename, content, media_type, markdown, warnings=warnings, **kwargs)

    # 保留原 V1 上传/完成/提交任务/轮询/下载顺序，不重试会创建新任务的 POST。
    async def _parse_markdown(self, filename: str, content: bytes, media_type: str, content_hash: str | None = None) -> tuple[str, list[str]]:
        base_url = self.settings.mineru_api_url.rstrip("/")
        if not base_url:
            raise DocumentParserUnavailable("MINERU_API_URL is not configured")
        parsed_base = urlsplit(base_url)
        if parsed_base.scheme not in {"http", "https"} or not parsed_base.netloc:
            raise DocumentParserUnavailable("MINERU_API_URL must be an HTTP(S) service URL")

        auth_headers = ({"Authorization": f"Bearer {self.settings.mineru_api_key}"}
                        if self.settings.mineru_api_key else {})
        timeout = httpx.Timeout(60.0, connect=10.0)
        async with httpx.AsyncClient(timeout=timeout, follow_redirects=False) as client:
            try:
                # 第一步申请上传：可能直接命中已有文件，也可能返回待上传地址。
                created = await _json_request(client, "POST", f"{base_url}/v1/uploads", auth_headers,
                    json_body={
                        "filename": filename,
                        "bytes": len(content),
                        "mime_type": media_type,
                        "purpose": "parse",
                        "sha256sum": content_hash or sha256(content).hexdigest(),
                    })
                upload_status = created.get("status")
                file_info = created.get("file") if upload_status == "completed" else None
                # 待上传时按服务指定地址 PUT 文件，再调用 complete 获得可供任务引用的 file_id。
                if upload_status == "pending":
                    upload_id = _required_string(created, "id", "MinerU upload response")
                    upload_url = _required_string(created, "upload_url", "MinerU upload response")
                    upload_method = created.get("upload_method", "PUT")
                    if upload_method != "PUT":
                        raise DocumentParseFailed("MinerU returned an unsupported upload method")
                    target_url = urljoin(f"{base_url}/", upload_url)
                    upload_headers = {
                        str(key): str(value)
                        for key, value in (created.get("upload_headers") or {}).items()
                    }
                    # 只有同源上传才自动追加鉴权，避免把 MinerU 密钥带到外部上传域名。
                    if _same_origin(base_url, target_url) and not any(
                        key.lower() == "authorization" for key in upload_headers
                    ):
                        upload_headers.update(auth_headers)
                    upload_response = await client.put(target_url, content=content, headers=upload_headers)
                    upload_response.raise_for_status()
                    completed = await _json_request(client, "POST",
                        f"{base_url}/v1/uploads/{upload_id}/complete", auth_headers)
                    file_info = completed.get("file")
                    if completed.get("status") != "completed":
                        raise DocumentParseFailed("MinerU did not complete the document upload")
                if not isinstance(file_info, dict):
                    raise DocumentParseFailed("MinerU upload response has no file metadata")
                file_id = _required_string(file_info, "id", "MinerU file response")
                # 第二步以 file_id 提交解析任务，明确要求 Markdown 输出。
                job = await _json_request(client, "POST", f"{base_url}/v1/parse/jobs", auth_headers,
                    json_body={
                        "files": [{"source": {"type": "file_id", "file_id": file_id}}],
                        "tier": self.settings.mineru_tier,
                        "output_formats": ["markdown"],
                    })
                job_id = _required_string(job, "job_id", "MinerU job response")
                deadline = time.monotonic() + self.settings.mineru_poll_timeout_seconds
                status = job.get("status")
                # 第三步异步轮询；超过配置截止时间报超时，终态失败或取消报解析失败。
                while status not in {"completed", "partial", "failed", "canceled"}:
                    if time.monotonic() >= deadline:
                        raise TimeoutError("MinerU parsing job exceeded the configured wait time")
                    await asyncio.sleep(self.settings.mineru_poll_interval_seconds)
                    job = await _json_request(client, "GET", f"{base_url}/v1/parse/jobs/{job_id}", auth_headers)
                    status = job.get("status")
                if status not in {"completed", "partial"}:
                    raise DocumentParseFailed(f"MinerU parsing job ended with status: {status}")
                file_result = next((item for item in job.get("files", [])
                                    if item.get("status") == "completed"), None)
                if file_result is None:
                    raise DocumentParseFailed("MinerU completed without a parsed file")
                output = (file_result.get("output_files") or {}).get("markdown") or {}
                # 第四步下载已完成文件的 Markdown，按 UTF-8 解码；不自动加入审核知识库。
                output_file_id = _required_string(output, "file_id", "MinerU markdown output")
                raw_markdown = await _download_mineru_file(client, base_url, output_file_id, auth_headers)
                try:
                    return raw_markdown.decode("utf-8-sig"), (["MinerU 任务部分完成，仅返回已完成文件的正文。"] if status == "partial" else [])
                except UnicodeDecodeError as exc:
                    raise DocumentParseFailed("MinerU markdown output is not UTF-8 text") from exc
            except TimeoutError:
                raise
            except DocumentPreprocessError:
                raise
            except (httpx.HTTPError, ValueError, KeyError, TypeError) as exc:
                raise DocumentParserUnavailable("MinerU service request failed") from exc

async def _json_request(
    client: httpx.AsyncClient,
    method: str,
    url: str,
    headers: dict[str, str],
    json_body: dict[str, Any] | None = None,
) -> dict[str, Any]:
    # 只重试幂等 GET；POST 可能已创建任务，重发会导致重复解析和费用。
    response = await _request_with_retry(client, method, url, headers, json_body)
    try:
        payload = response.json()
    except ValueError as exc:
        raise DocumentParseFailed("MinerU returned invalid JSON") from exc
    if not isinstance(payload, dict):
        raise DocumentParseFailed("MinerU returned an unexpected response")
    return payload

async def _download_mineru_file(
    client: httpx.AsyncClient,
    base_url: str,
    file_id: str,
    auth_headers: dict[str, str],
) -> bytes:
    url = f"{base_url}/v1/files/{file_id}/content"
    # 限制重定向次数，逐跳检查同源性，跨域时不发送服务鉴权头。
    for _ in range(4):
        headers = auth_headers if _same_origin(base_url, url) else {}
        response = await _request_with_retry(client, "GET", url, headers)
        if response.status_code in {301, 302, 303, 307, 308}:
            location = response.headers.get("location")
            if not location:
                raise DocumentParseFailed("MinerU returned a redirect without a target")
            url = urljoin(url, location)
            continue
        response.raise_for_status()
        return response.content
    raise DocumentParseFailed("MinerU returned too many redirects for the output file")

def _same_origin(left: str, right: str) -> bool:
    a, b = urlsplit(left), urlsplit(right)
    if a.scheme not in {"http", "https"} or b.scheme not in {"http", "https"}:
        return False
    left_port = a.port or (443 if a.scheme == "https" else 80)
    right_port = b.port or (443 if b.scheme == "https" else 80)
    return (a.scheme.lower(), a.hostname and a.hostname.lower(), left_port) == (
        b.scheme.lower(), b.hostname and b.hostname.lower(), right_port,
    )

def _required_string(payload: dict[str, Any], key: str, label: str) -> str:
    value = payload.get(key)
    if not isinstance(value, str) or not value:
        raise DocumentParseFailed(f"{label} is missing {key}")
    return value


async def _request_with_retry(
    client: httpx.AsyncClient, method: str, url: str, headers: dict[str, str],
    json_body: dict[str, Any] | None = None,
) -> httpx.Response:
    """短暂网络错误和 429/502/503/504 仅在 GET 上有界退避，不重建整个任务。"""
    attempts = 3 if method.upper() == "GET" else 1
    for attempt in range(attempts):
        try:
            response = await client.request(method, url, headers=headers, json=json_body)
            if response.status_code in {429, 502, 503, 504} and attempt < attempts - 1:
                await asyncio.sleep(0.25 * (2 ** attempt))
                continue
            # 明确的输入错误不是服务不可用，不应被降级掩盖。
            if response.status_code == 413:
                raise DocumentTooLarge("MinerU rejected the document size")
            if response.status_code == 415:
                raise UnsupportedDocumentType("MinerU does not support this document type")
            if response.status_code in {400, 422}:
                raise DocumentParseFailed("MinerU rejected the document or parse request")
            # 3xx 留给下载方法手动检查目标域名；其他错误状态正常抛异常。
            if response.status_code >= 400:
                response.raise_for_status()
            return response
        except httpx.TransportError:
            if attempt >= attempts - 1:
                raise
            await asyncio.sleep(0.25 * (2 ** attempt))
    raise DocumentParserUnavailable("MinerU request retry budget exhausted")

