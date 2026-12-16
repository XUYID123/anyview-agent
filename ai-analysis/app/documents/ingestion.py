"""正式文档入库：持久化原文件 → 解析 → 保存 Markdown → 发布知识索引。"""

import asyncio
from hashlib import sha256
import logging
from pathlib import Path
from uuid import uuid4

from app.documents.common import _safe_filename, normalize_media_type
from app.documents.contracts import DocumentParseFailed, DocumentTooLarge, ParsedResult, ParserChoice
from app.documents.ingestion_store import DocumentIngestionResponse, IngestionStore, IngestionTask, utc_now
from app.documents.preprocessing import DocumentPreprocessor
from app.documents.storage import DocumentFileStore
from app.knowledge.assets import ImageAssetStore
from app.knowledge.registry import KnowledgeRegistry
from app.knowledge.schemas import KnowledgeMode
from app.settings import Settings


logger = logging.getLogger(__name__)


def _metadata_value(value: str, default: str = "") -> str:
    """目录加载器使用单行元数据；移除换行，阻止表单内容改变元数据边界。"""
    return " ".join(value.split()).strip()[:500] or default


class DocumentIngestionService:
    """单进程持久化队列；任务跨重启保留，文件与索引职责由独立组件承担。"""

    def __init__(
        self, settings: Settings, preprocessor: DocumentPreprocessor,
        knowledge: KnowledgeRegistry, assets: ImageAssetStore,
    ):
        self.settings, self.preprocessor = settings, preprocessor
        self.knowledge, self.assets = knowledge, assets
        # 防止解析产物目录被知识扫描器当作已正式发布的资料。
        storage_root = Path(settings.document_storage_path).resolve()
        for mode in knowledge.modes:
            root = knowledge[mode].root.resolve()
            if storage_root.is_relative_to(root) or root.is_relative_to(storage_root):
                raise ValueError("document storage and knowledge directories must be separate")
        self.files = DocumentFileStore(storage_root)
        self.store = IngestionStore(Path(settings.document_ingestion_index_path))
        self._wake = asyncio.Event()
        self._stopping = False
        self._worker: asyncio.Task | None = None
        # 即使测试或内部调用主动驱动队列，同一服务也只有一条发布链。
        self._process_lock = asyncio.Lock()

    async def start(self) -> None:
        """应用启动时恢复中断任务，再创建一个后台处理协程。"""
        if self._worker is not None:
            return
        await asyncio.to_thread(self.store.recover)
        self._stopping = False
        self._worker = asyncio.create_task(self._run(), name="document-ingestion")

    async def stop(self) -> None:
        """正常关闭时等待当前任务完成；强制进程退出由下次启动恢复。"""
        self._stopping = True
        self._wake.set()
        if self._worker is not None:
            await self._worker
            self._worker = None

    async def ingest(
        self, filename: str, content: bytes, media_type: str | None = None,
        knowledge_base: KnowledgeMode = "adaptive", parser: ParserChoice = "auto",
        language: str = "auto", complex_layout: bool = False,
        title: str = "", knowledge_language: str = "general",
        category: str = "general", tags: str = "",
    ) -> DocumentIngestionResponse:
        """先可靠保存输入并登记任务，HTTP 可立即返回 202 和文档 ID。"""
        if not content:
            raise DocumentParseFailed("uploaded document is empty")
        if len(content) > self.settings.document_max_bytes:
            raise DocumentTooLarge("document exceeds the configured upload limit")
        self.knowledge[knowledge_base]
        safe_name = _safe_filename(filename)
        now, document_id = utc_now(), uuid4().hex
        task = IngestionTask(
            document_id=document_id, knowledge_base=knowledge_base,
            filename=safe_name, original_filename=safe_name,
            sha256=sha256(content).hexdigest(), media_type=normalize_media_type(media_type),
            source=f"documents/{document_id}.md", created_at=now, updated_at=now,
            requested_parser=parser, language=language, complex_layout=complex_layout,
            title=_metadata_value(title, Path(safe_name).stem),
            knowledge_language=_metadata_value(knowledge_language, "general").lower(),
            category=_metadata_value(category, "general"), tags=_metadata_value(tags),
        )
        # 原文件先于 SQLite 队列提交；登记失败不会产生可领取的半份输入任务。
        await asyncio.to_thread(self.files.write, document_id, "original.bin", content)
        await asyncio.to_thread(self.store.create, task)
        self._wake.set()
        return task.public()

    async def get(self, document_id: str) -> DocumentIngestionResponse:
        """状态查询在文件内容之外进行，客户端不必重复上传。"""
        task = await asyncio.to_thread(self.store.get, document_id)
        if task is None:
            raise KeyError(document_id)
        return task.public()

    async def retry(self, document_id: str) -> DocumentIngestionResponse:
        """重新排队失败任务；索引失败时复用已保存的 Markdown，避免再次 OCR。"""
        task = await asyncio.to_thread(self.store.retry, document_id)
        self._wake.set()
        return task.public()

    async def artifact(self, document_id: str, artifact: str) -> tuple[Path, str]:
        """查过数据库才开放文件读取，不接受客户端指定文件路径。"""
        task = await asyncio.to_thread(self.store.get, document_id)
        if task is None:
            raise KeyError(document_id)
        path = self.files.path(document_id, artifact)
        if not path.is_file():
            raise FileNotFoundError(artifact)
        name = task.original_filename if artifact == "original.bin" else f"{document_id}.md"
        return path, name

    async def process_pending_once(self) -> bool:
        """领取并完成一个任务，供后台循环及不依赖真实网络的测试使用。"""
        async with self._process_lock:
            task = await asyncio.to_thread(self.store.claim)
            if task is None:
                return False
            await self._process(task)
            return True

    async def _run(self) -> None:
        """SQLite 是任务来源；内存事件只负责唤醒，丢失事件也不会丢任务。"""
        while not self._stopping:
            try:
                self._wake.clear()
                if await self.process_pending_once():
                    continue
                try:
                    await asyncio.wait_for(self._wake.wait(), timeout=1.0)
                except asyncio.TimeoutError:
                    pass
            except Exception as exc:
                # 仓库暂时故障不会永久终止 worker；日志不记录上传正文或密钥。
                logger.error("document worker unavailable: %s", type(exc).__name__)
                await asyncio.sleep(1.0)

    async def _process(self, task: IngestionTask) -> None:
        """按阶段写状态；失败保留原文件和已完成产物供后续重试。"""
        stage = "PARSING"
        try:
            # manifest 可能已提交，而上次进程来不及写 READY；先核对已保存产物哈希。
            artifact = self.files.path(task.document_id, "document.md")
            if artifact.is_file():
                saved = await asyncio.to_thread(artifact.read_bytes)
                committed = await asyncio.to_thread(
                    self.knowledge[task.knowledge_base].published_document, task.source, sha256(saved).hexdigest())
                if committed is not None:
                    task.index, task.status = committed, "READY"
                    task.failed_stage = task.error_type = task.error = None
                    await asyncio.to_thread(self.store.save, task)
                    return
            raw = await asyncio.to_thread(self.files.path(task.document_id, "original.bin").read_bytes)
            if sha256(raw).hexdigest() != task.sha256:
                raise DocumentParseFailed("stored original document failed integrity check")
            cached = self.files.path(task.document_id, "parsed.json")
            if cached.is_file():
                # 缓存按不可变原文件 ID 隔离；格式校验和哈希检查后方可复用。
                parsed = ParsedResult.model_validate_json(await asyncio.to_thread(cached.read_bytes))
                if parsed.sha256 != task.sha256:
                    raise DocumentParseFailed("stored parsed result does not match original document")
            else:
                parsed = await self.preprocessor.preprocess(
                    task.original_filename, raw, task.media_type,
                    parser=task.requested_parser, language=task.language,
                    complex_layout=task.complex_layout,
                )
                markdown, _ = await asyncio.to_thread(
                    self.assets.extract_and_store, parsed.markdown, task.sha256, task.knowledge_base,
                )
                parsed = parsed.model_copy(update={"markdown": markdown})
                await asyncio.to_thread(self.files.write, task.document_id, "parsed.json", parsed.model_dump_json().encode("utf-8"))
            # 元数据随 Markdown 保存，目录加载器和引用仍沿用既有实现。
            markdown = (
                f"---\ntitle: {task.title}\nlanguage: {task.knowledge_language}\n"
                f"category: {task.category}\ntags: {task.tags}\n---\n\n"
                + parsed.markdown.strip() + "\n"
            )
            await asyncio.to_thread(self.files.write, task.document_id, "document.md", markdown.encode("utf-8"))
            task.filename, task.media_type, task.parser = parsed.filename, parsed.media_type, parsed.parser
            task.warnings, task.status = parsed.warnings, "PARSED"
            await asyncio.to_thread(self.store.save, task)
            stage, task.status = "INDEXING", "INDEXING"
            await asyncio.to_thread(self.store.save, task)
            # 发布方法协调目录与索引；索引失败时撤回知识目录中的新文件。
            task.index = await asyncio.to_thread(
                self.knowledge[task.knowledge_base].publish_markdown, task.source, markdown,
            )
            task.status = "READY"
            await asyncio.to_thread(self.store.save, task)
        except Exception as exc:
            # 已拿到发布结果却写 READY 失败时，重新排队补状态，不能撤回已提交正文。
            # 如果任务库仍不可写，上次持久化的 INDEXING 会在重启时自动重排。
            task.status = "UPLOADED" if stage == "INDEXING" and task.index is not None else "FAILED"
            task.failed_stage = stage
            task.error_type = type(exc).__name__
            task.error = f"document ingestion failed during {stage.lower()}; retry after resolving {task.error_type}"
            await asyncio.to_thread(self.store.save, task)
            logger.warning("document %s failed during %s: %s", task.document_id, stage, task.error_type)
