"""Persist images extracted from parsed documents outside the text index."""
# 图像资产管理：从 Markdown 提取内嵌图片，独立保存图片及元数据，文本索引只引用资产编号。

import base64
import binascii
from contextlib import closing
from dataclasses import asdict, dataclass
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import sqlite3
from uuid import uuid4

from app.settings import Settings


# 匹配 Markdown 内嵌 data:image Base64 图片，与后续 asset:// 引用分开处理。
_DATA_IMAGE = re.compile(
    r"!\[(?P<alt>[^\]]*)\]\(data:(?P<mime>image/[a-z0-9.+-]+);base64,(?P<body>[^)]+)\)",
    re.IGNORECASE | re.DOTALL,
)
_ASSET_IMAGE = re.compile(r"!\[([^\]]*)\]\(asset://([0-9a-f]{32})\)")
# 只保存支持的四类图片格式，文件后缀由 MIME 映射生成而非使用用户输入路径。
_MIME_EXTENSIONS = {
    "image/png": "png", "image/jpeg": "jpg", "image/gif": "gif", "image/webp": "webp",
}


# 内嵌图片格式、Base64、大小或文件头无效时抛出。
class InvalidImageAsset(ValueError):
    """The parser supplied an unsupported or corrupt embedded image."""


# 图像文件或元数据存取失败时抛出，接口据此返回 503。
class AssetStorageUnavailable(RuntimeError):
    """The configured asset backend cannot store or retrieve an image."""


# 不可变图片元数据：所属文档、内容哈希、格式、大小和内部存储键。
@dataclass(frozen=True)
class ImageAsset:
    asset_id: str
    knowledge_base: str
    document_sha256: str
    sha256: str
    media_type: str
    size_bytes: int
    alt_text: str
    object_key: str

    # 将资产转换为对外字典，移除内部对象键，补上受接口保护的内容地址。
    def public_dict(self) -> dict:
        data = asdict(self)
        data.pop("object_key")
        data["content_url"] = f"/api/v1/knowledge/assets/{self.asset_id}"
        return data


# 提取 Markdown 中 asset:// 引用编号并保持出现顺序去重。
def asset_ids_in_text(content: str) -> list[str]:
    return list(dict.fromkeys(match.group(2) for match in _ASSET_IMAGE.finditer(content)))


# 将资产图片链接替换为图片说明；避免资产编号参与语义向量生成。
def text_without_asset_links(content: str) -> str:
    return _ASSET_IMAGE.sub(lambda match: f"图片：{match.group(1) or 'image'}", content)


# 图像文件与元数据的独立存储；不为图片生成向量，也不做图像语义检索。
class ImageAssetStore:
    # 配置本地/S3 存储；S3 要求桶及内部鉴权，本地初始化图片元数据表与文档索引。
    def __init__(self, settings: Settings) -> None:
        self.backend = settings.knowledge_asset_backend
        self.root = Path(settings.knowledge_asset_path)
        self.index_path = Path(settings.knowledge_asset_index_path)
        self.max_image_bytes = settings.knowledge_asset_max_image_bytes
        self.bucket = settings.knowledge_asset_s3_bucket
        self.prefix = settings.knowledge_asset_s3_prefix.strip("/")
        self.endpoint_url = settings.knowledge_asset_s3_endpoint_url or None
        self.region = settings.knowledge_asset_s3_region or None
        self.presign_seconds = settings.knowledge_asset_presign_seconds
        if self.backend == "s3" and not self.bucket:
            raise ValueError("KNOWLEDGE_ASSET_S3_BUCKET is required for S3 asset storage")
        if self.backend == "s3" and not settings.internal_token:
            raise ValueError("INTERNAL_TOKEN is required for S3 asset storage")
        if self.backend == "local":
            self.index_path.parent.mkdir(parents=True, exist_ok=True)
            with closing(sqlite3.connect(self.index_path)) as db, db:
                db.execute("""
                    CREATE TABLE IF NOT EXISTS knowledge_image_assets (
                        asset_id TEXT PRIMARY KEY,
                        knowledge_base TEXT NOT NULL,
                        document_sha256 TEXT NOT NULL,
                        sha256 TEXT NOT NULL,
                        media_type TEXT NOT NULL,
                        size_bytes INTEGER NOT NULL,
                        alt_text TEXT NOT NULL,
                        object_key TEXT NOT NULL
                    )
                """)
                db.execute("CREATE INDEX IF NOT EXISTS knowledge_image_document ON knowledge_image_assets(document_sha256)")

    # 扫描内嵌 Base64 图片，验证类型/大小/头部，按哈希保存并换成 asset:// 链接；返回正文与资产。
    def extract_and_store(self, markdown: str, document_sha256: str,
                          knowledge_base: str = "resume") -> tuple[str, list[ImageAsset]]:
        assets: list[ImageAsset] = []
        pieces: list[str] = []
        cursor = 0
        # 逐个替换图片片段，同时通过 cursor 保留图片前后原始文本。
        for match in _DATA_IMAGE.finditer(markdown):
            pieces.append(markdown[cursor:match.start()])
            mime = match.group("mime").lower().replace("image/jpg", "image/jpeg")
            if mime not in _MIME_EXTENSIONS:
                raise InvalidImageAsset(f"unsupported embedded image type: {mime}")
            try:
                # 移除编码内空白后严格解码，再检查大小和文件头，拒绝异常资产。
                raw = base64.b64decode(re.sub(r"\s+", "", match.group("body")), validate=True)
            except (binascii.Error, ValueError) as exc:
                raise InvalidImageAsset("embedded image has invalid Base64 data") from exc
            if not raw or len(raw) > self.max_image_bytes or not _matches_image_type(raw, mime):
                raise InvalidImageAsset("embedded image is empty, too large, or does not match its media type")
            image_hash = sha256(raw).hexdigest()
            # 资产编号由库、文档和图片哈希决定；对象键按图片内容哈希复用同一二进制内容。
            asset_id = sha256(f"{knowledge_base}:{document_sha256}:{image_hash}".encode()).hexdigest()[:32]
            object_key = f"{knowledge_base}/images/{image_hash[:2]}/{image_hash}.{_MIME_EXTENSIONS[mime]}"
            alt = re.sub(r"[\[\]\r\n]", " ", match.group("alt")).strip()[:200] or "image"
            asset = ImageAsset(asset_id, knowledge_base, document_sha256, image_hash,
                               mime, len(raw), alt, object_key)
            self._put(object_key, raw, mime)
            self._record(asset)
            assets.append(asset)
            pieces.append(f"\n\n![{alt}](asset://{asset_id})\n\n")
            cursor = match.end()
        pieces.append(markdown[cursor:])
        cleaned = "".join(pieces)
        # 若仍残留未被识别的内嵌图片，返回失败，避免静默把编码写入知识正文。
        if "data:image/" in cleaned.lower():
            raise InvalidImageAsset("an embedded image could not be extracted from Markdown")
        return cleaned, list({asset.asset_id: asset for asset in assets}.values())

    # 仅接受合法资产 ID；从 S3 JSON 或本地 SQLite 读取元数据，不存在返回 None。
    def get(self, asset_id: str) -> ImageAsset | None:
        if not re.fullmatch(r"[0-9a-f]{32}", asset_id):
            return None
        if self.backend == "s3":
            try:
                response = self._s3_client().get_object(
                    Bucket=self.bucket, Key=self._s3_key(f"metadata/{asset_id}.json"),
                )
                try:
                    return ImageAsset(**json.loads(response["Body"].read()))
                finally:
                    response["Body"].close()
            except Exception as exc:
                # 对象不存在属于正常查无结果；其他 S3 错误统一转换为存储不可用。
                error_response = getattr(exc, "response", {})
                if isinstance(error_response, dict) and error_response.get("Error", {}).get("Code") in {"404", "NoSuchKey"}:
                    return None
                raise AssetStorageUnavailable("could not read image asset metadata from S3") from exc
        try:
            with closing(sqlite3.connect(self.index_path)) as db:
                row = db.execute(
                    "SELECT asset_id, knowledge_base, document_sha256, sha256, media_type, "
                    "size_bytes, alt_text, object_key FROM knowledge_image_assets WHERE asset_id = ?",
                    (asset_id,),
                ).fetchone()
        except sqlite3.Error as exc:
            raise AssetStorageUnavailable("could not read image asset metadata") from exc
        return ImageAsset(*row) if row else None

    # 仅本地后端可将资产 object_key 拼接到根目录，得到实际图片路径。
    def local_path(self, asset: ImageAsset) -> Path:
        if self.backend != "local":
            raise AssetStorageUnavailable("local path is unavailable for S3 assets")
        return self.root / asset.object_key

    # 仅 S3 后端生成受有效期限制的下载地址；签名失败转换为存储不可用错误。
    def signed_url(self, asset: ImageAsset) -> str:
        if self.backend != "s3":
            raise AssetStorageUnavailable("signed URL is unavailable for local assets")
        try:
            return self._s3_client().generate_presigned_url(
                "get_object", Params={"Bucket": self.bucket, "Key": self._s3_key(asset.object_key)},
                ExpiresIn=self.presign_seconds,
            )
        except Exception as exc:
            raise AssetStorageUnavailable("could not sign image asset URL") from exc

    # S3 保存独立 JSON 元数据，本地事务内插入资产记录；相同资产 ID 不重复插入。
    def _record(self, asset: ImageAsset) -> None:
        if self.backend == "s3":
            try:
                self._s3_client().put_object(
                    Bucket=self.bucket, Key=self._s3_key(f"metadata/{asset.asset_id}.json"),
                    Body=json.dumps(asdict(asset), ensure_ascii=False).encode("utf-8"),
                    ContentType="application/json",
                )
            except Exception as exc:
                raise AssetStorageUnavailable("could not store image asset metadata in S3") from exc
            return
        try:
            with closing(sqlite3.connect(self.index_path, timeout=30)) as db, db:
                db.execute(
                    "INSERT OR IGNORE INTO knowledge_image_assets VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    tuple(asdict(asset).values()),
                )
        except sqlite3.Error as exc:
            raise AssetStorageUnavailable("could not store image asset metadata") from exc

    # 保存图片字节；S3 直接写对象，本地按哈希复用已有文件并以临时文件原子替换。
    def _put(self, key: str, content: bytes, media_type: str) -> None:
        if self.backend == "s3":
            try:
                self._s3_client().put_object(
                    Bucket=self.bucket, Key=self._s3_key(key), Body=content, ContentType=media_type,
                )
            except Exception as exc:
                raise AssetStorageUnavailable("could not store image asset in S3") from exc
            return
        try:
            path = self.root / key
            path.parent.mkdir(parents=True, exist_ok=True)
            if path.exists():
                return
            # 写入唯一临时文件后原子替换，最后清理临时文件；避免读到半写入的图片。
            temporary = path.with_name(path.name + f".{uuid4().hex}.tmp")
            try:
                temporary.write_bytes(content)
                os.replace(temporary, path)
            finally:
                temporary.unlink(missing_ok=True)
        except OSError as exc:
            raise AssetStorageUnavailable("could not store image asset on local disk") from exc

    # 将对象键加上可选配置前缀，使图片和元数据落在同一业务命名空间。
    def _s3_key(self, key: str) -> str:
        return f"{self.prefix}/{key}" if self.prefix else key

    # 按需导入 boto3，根据配置创建 S3 客户端；凭据由 SDK 的凭据链提供。
    def _s3_client(self):
        try:
            import boto3
        except ImportError as exc:
            raise AssetStorageUnavailable("boto3 is required for S3 asset storage") from exc
        return boto3.client("s3", endpoint_url=self.endpoint_url, region_name=self.region)


# 检查 PNG/JPEG/GIF/WebP 文件头与声明格式一致；这是头部检查，不是完整图像解码。
def _matches_image_type(content: bytes, mime: str) -> bool:
    if mime == "image/png":
        return content.startswith(b"\x89PNG\r\n\x1a\n")
    if mime == "image/jpeg":
        return content.startswith(b"\xff\xd8\xff")
    if mime == "image/gif":
        return content.startswith((b"GIF87a", b"GIF89a"))
    if mime == "image/webp":
        return content.startswith(b"RIFF") and content[8:12] == b"WEBP"
    return False
