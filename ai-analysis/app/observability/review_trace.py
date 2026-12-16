"""记录可观测审核步骤、参数、上下文、公开决策和结果；不获取内部思维链。"""
from contextlib import contextmanager
from contextvars import ContextVar
from datetime import datetime, timezone
from functools import wraps
from hashlib import sha256
import inspect
import json
import os
from pathlib import Path
import re
from threading import RLock
from time import perf_counter
from uuid import uuid4

from pydantic import BaseModel

from app.observability.langsmith_tracing import cloud_event, cloud_span

# ContextVar 隔离并发请求，asyncio.to_thread 会传播上下文；每个 span 单独维护父编号。
_CURRENT = ContextVar("review_trace", default=None)
_PARENT = ContextVar("review_trace_parent", default=None)
_SECRET_KEYS = {"api_key", "authorization", "x-internal-token", "internal_token", "password", "secret"}
_PRIVATE_REASONING = {"reasoning_content", "chain_of_thought"}


def filesystem_path(path):
    """Windows 深层评估目录使用扩展路径，避免完整blob文件名超过传统260字符限制。"""
    resolved=Path(path).resolve()
    value=str(resolved)
    if os.name=="nt" and not value.startswith("\\\\?\\"):
        value="\\\\?\\UNC\\"+value[2:] if value.startswith("\\\\") else "\\\\?\\"+value
    return Path(value)


def safe_value(value, secrets=()):
    """完整保留业务数据，脱敏密钥；公开 reason/evidence 保留，内部思维链不进入日志。"""
    if isinstance(value, BaseModel):
        value = value.model_dump(mode="json")
    if isinstance(value, dict):
        return {str(k): "[REDACTED]" if str(k).lower() in _SECRET_KEYS else
                "[PRIVATE_REASONING_NOT_RECORDED]" if str(k).lower() in _PRIVATE_REASONING else
                safe_value(v, secrets) for k, v in value.items()}
    if isinstance(value, (list, tuple, set)):
        return [safe_value(v, secrets) for v in value]
    if isinstance(value, str):
        for secret in secrets:
            if secret:
                value = value.replace(secret, "[REDACTED]")
        return value
    if value is None or isinstance(value, (int, float, bool)):
        return value
    if hasattr(value, "tolist"):
        return safe_value(value.tolist(), secrets)
    # 不展开服务/客户端对象，避免对象属性或 repr 泄露配置、密钥。
    return {"object_type": type(value).__name__}


class TraceRecorder:
    """一条请求一个目录；事件逐行落盘，大载荷按哈希去重保存，禁止截断上下文。"""
    def __init__(self, root: Path, trace_id: str, secrets=()):
        if not re.fullmatch(r"[a-zA-Z0-9_-]{1,120}", trace_id):
            raise ValueError("invalid evaluation trace id")
        self.path = filesystem_path(Path(root).resolve() / trace_id)
        self.path.mkdir(parents=True, exist_ok=False)
        self.events_path = self.path / "events.jsonl"
        self.lock, self.sequence, self.secrets = RLock(), 0, tuple(secrets)

    def emit(self, kind: str, name: str, phase: str, payload=None, **fields):
        """写入完整事件；大参数通过 blob 引用读取，不用字符截断伪装完整日志。"""
        with self.lock:
            data = safe_value(payload, self.secrets)
            raw = json.dumps(data, ensure_ascii=False, allow_nan=False).encode("utf-8")
            if len(raw) > 16_000:
                digest = sha256(raw).hexdigest()
                blob = self.path / "blobs" / f"{digest}.json"
                blob.parent.mkdir(exist_ok=True)
                if not blob.exists():
                    blob.write_bytes(raw)
                data = {"blob": f"blobs/{digest}.json", "sha256": digest, "bytes": len(raw)}
            self.sequence += 1
            event = {"sequence": self.sequence, "time": datetime.now(timezone.utc).isoformat(),
                     "kind": kind, "name": name, "phase": phase, "payload": data,
                     **safe_value(fields, self.secrets)}
            with self.events_path.open("a", encoding="utf-8") as handle:
                handle.write(json.dumps(event, ensure_ascii=False, allow_nan=False) + "\n")
                handle.flush()


@contextmanager
def trace_session(recorder):
    """请求结束总是清理上下文，防止后续普通请求被误写入同一日志。"""
    token = _CURRENT.set(recorder)
    parent = _PARENT.set(None)
    try:
        yield
    finally:
        _PARENT.reset(parent)
        _CURRENT.reset(token)


def event(kind, name, phase, payload=None, **fields):
    """本地评估与云端追踪分别启用；本地日志写入失败仍明确暴露。"""
    cloud_event(kind, name, phase, payload)
    recorder = _CURRENT.get()
    if recorder:
        recorder.emit(kind, name, phase, payload, parent_span_id=_PARENT.get(), **fields)


@contextmanager
def span(kind, name, inputs=None):
    """记录父子关联、耗时与异常；异常原样向上传播，不改变审核业务行为。"""
    # 云端工具埋点不依赖 X-Evaluation-Trace-Id，本地完整评估日志仍保持原契约。
    with cloud_span(kind, name, inputs) as cloud_complete:
        recorder = _CURRENT.get()
        if not recorder:
            yield cloud_complete
            return
        span_id, parent, start = uuid4().hex, _PARENT.get(), perf_counter()
        recorder.emit(kind, name, "start", inputs, span_id=span_id, parent_span_id=parent)
        token = _PARENT.set(span_id)
        result = None
        def complete(value):
            """先保留业务结果，退出时分别完成本地事件和可选的云端子追踪。"""
            nonlocal result
            result = value
        try:
            yield complete
        except BaseException as error:
            recorder.emit(kind, name, "error", {"type": type(error).__name__, "message": str(error)},
                          span_id=span_id, parent_span_id=parent, duration_ms=(perf_counter()-start)*1000)
            raise
        else:
            cloud_complete(result)
            recorder.emit(kind, name, "end", result, span_id=span_id, parent_span_id=parent,
                          duration_ms=(perf_counter()-start)*1000)
        finally:
            _PARENT.reset(token)


def traced(kind, name):
    """统一包装同步/异步节点或工具，按函数签名保存命名参数。"""
    def decorate(func):
        signature = inspect.signature(func)
        def inputs(args, kwargs):
            bound = signature.bind_partial(*args, **kwargs)
            values = {k: v for k, v in bound.arguments.items() if k not in {"self", "cls"}}
            owner = bound.arguments.get("self")
            if owner is not None:
                # 仅记录组件身份，不展开对象内部配置；空结果时仍可知道查询的是哪个库/模型。
                values["component"] = {"type": type(owner).__name__}
                for field in ["knowledge_base", "model_name"]:
                    if hasattr(owner, field):
                        values["component"][field] = getattr(owner, field)
            return values
        if inspect.iscoroutinefunction(func):
            @wraps(func)
            async def asynchronous(*args, **kwargs):
                with span(kind, name, inputs(args, kwargs)) as complete:
                    result = await func(*args, **kwargs)
                    complete(result)
                    return result
            return asynchronous
        @wraps(func)
        def synchronous(*args, **kwargs):
            with span(kind, name, inputs(args, kwargs)) as complete:
                result = func(*args, **kwargs)
                complete(result)
                return result
        return synchronous
    return decorate


def read_events(path: Path, resolve_blobs=False):
    """验收与评估工具读取事件；需要完整上下文时校验 blob 哈希再解析正文。"""
    events = []
    path = filesystem_path(path)
    file = path / "events.jsonl"
    if not file.exists():
        return events
    for line in file.read_text(encoding="utf-8").splitlines():
        item = json.loads(line)
        payload = item.get("payload")
        if resolve_blobs and isinstance(payload, dict) and "blob" in payload:
            blob = (Path(path) / payload["blob"]).resolve()
            if not blob.is_relative_to(Path(path).resolve()):
                raise ValueError("trace blob escaped directory")
            raw = blob.read_bytes()
            if sha256(raw).hexdigest() != payload["sha256"]:
                raise ValueError("trace blob hash mismatch")
            item["payload"] = json.loads(raw)
        events.append(item)
    return events
