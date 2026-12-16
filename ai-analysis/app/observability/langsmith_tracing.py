"""可选 LangSmith 追踪：审核根节点、工具子节点、脱敏及有界关闭。"""

import asyncio
from contextlib import contextmanager
from contextvars import ContextVar
import logging
import re
from uuid import UUID

from langsmith import Client, trace, tracing_context
from langsmith.run_helpers import get_current_run_tree
from pydantic import BaseModel

from app.settings import Settings


# 请求上下文也会传播到 asyncio.to_thread；不同审核不会共享工具父节点。
_ACTIVE = ContextVar("anyview_langsmith", default=None)
_LOGGER = logging.getLogger(__name__)
_PRIVATE_KEYS = {"reasoning_content", "chain_of_thought", "thinking_content"}
_IDENTITY_KEYS = {"student_id", "exercise_id", "question_id", "thread_id"}


class SanitizedClient(Client):
    """在SDK公开写入入口脱敏，随后仍使用原生后台批量上传和flush队列。"""

    def __init__(self, run_filter, **kwargs):
        # 不使用SDK额外的异步run_ops缓冲：该缓冲与flush存在提交时序窗口。
        self._run_filter = run_filter
        super().__init__(**kwargs)

    def create_run(self, name, inputs, run_type, **kwargs):
        """任何手动或LangChain POST都先经过同一过滤器，再进入SDK队列。"""
        record = self._run_filter([{**kwargs, "name": name, "inputs": inputs, "run_type": run_type}])[0]
        return super().create_run(record.pop("name"), record.pop("inputs"), record.pop("run_type"), **record)

    def update_run(self, run_id, **kwargs):
        """PATCH也过滤异常、事件和输出，防止只在开始时脱敏而结束时泄露。"""
        record = self._run_filter([{**kwargs, "id": run_id}])[0]
        record.pop("id")
        return super().update_run(run_id, **record)


class LangSmithTracing:
    """复用单个 SDK 客户端；追踪故障不改变审核结果或触发额外模型调用。"""

    def __init__(self, settings: Settings, client: Client | None = None) -> None:
        self.settings = settings
        self.client = None
        self.secrets = tuple(value for value in (
            settings.langsmith_api_key, settings.deepseek_api_key,
            settings.internal_token, settings.mineru_api_key,
        ) if value)
        if not settings.langsmith_tracing:
            return
        if not settings.langsmith_api_key:
            _LOGGER.warning("LangSmith tracing disabled: LANGSMITH_API_KEY is not configured")
            return
        try:
            self.client = client or SanitizedClient(
                run_filter=self.process_runs,
                api_key=settings.langsmith_api_key,
                api_url=settings.langsmith_endpoint,
                workspace_id=settings.langsmith_workspace_id or None,
                auto_batch_tracing=True,
                timeout_ms=3000,
                hide_inputs=True if settings.langsmith_hide_inputs else self.redact,
                hide_outputs=True if settings.langsmith_hide_outputs else self.redact,
                hide_metadata=self.redact,
                # 客户端公开POST/PATCH入口处理整个run，覆盖异常、事件和模型配置。
                omit_traced_runtime_info=True,
                tracing_error_callback=self._report_error,
            )
        except Exception as error:
            self._report_error(error)

    @staticmethod
    def _report_error(error: Exception) -> None:
        """只记录异常类型；不把供应商响应、学生代码或配置密钥复制到应用日志。"""
        _LOGGER.warning("LangSmith tracing failure: %s", type(error).__name__)

    @property
    def enabled(self) -> bool:
        """表示本地追踪已配置，不代表已通过云端鉴权或所有数据均成功送达。"""
        return self.client is not None

    def redact(self, value):
        """复制并递归脱敏；保留 UUID、日期等 SDK 数据类型，不修改业务对象。"""
        if isinstance(value, BaseModel):
            value = value.model_dump(mode="python")
        if isinstance(value, dict):
            result = {}
            for key, item in value.items():
                normalized = str(key).lower().replace("-", "_")
                if normalized in _PRIVATE_KEYS:
                    result[key] = "[PRIVATE_REASONING_NOT_RECORDED]"
                elif (normalized in _IDENTITY_KEYS or normalized.endswith("api_key")
                      or normalized in {"authorization", "x_internal_token", "internal_token",
                                        "password", "secret", "access_token"}):
                    result[key] = "[REDACTED]"
                else:
                    result[key] = self.redact(item)
            return result
        if isinstance(value, (list, tuple)):
            return [self.redact(item) for item in value]
        if isinstance(value, str):
            for secret in self.secrets:
                value = value.replace(secret, "[REDACTED]")
            return value
        return value

    def process_runs(self, runs):
        """隐藏正文不等于隐藏异常和事件；发送前统一限制这些旁路载荷。"""
        result = []
        for original in runs:
            # 先复制顶层并清空隐藏正文，避免为大源码/历史上下文做无用的递归处理。
            prepared = dict(original)
            if self.settings.langsmith_hide_inputs and "inputs" in prepared:
                prepared["inputs"] = {}
            if self.settings.langsmith_hide_outputs and "outputs" in prepared:
                prepared["outputs"] = {}
            # 模型usage已由LangChain写入extra.metadata；清空正文不会清除该指标。
            run = self.redact(prepared)
            if run.get("error"):
                # 原始 traceback 可能包含源码或用户文本，只保留可识别的错误类型。
                matches = re.findall(r"\b(?:[A-Za-z_][\w.]*Error|[A-Za-z_][\w.]*Exception)\b",
                                     str(run["error"]))
                safe_types = {"ModelTimeout", "ServiceUnavailable", "ModelOutputError", "CancelledError"}
                run["error"] = run["error"] if run["error"] in safe_types else (
                    matches[-1] if matches else "Error (details omitted)")
            if self.settings.langsmith_hide_inputs or self.settings.langsmith_hide_outputs:
                # SDK 或回调可能把载荷放在事件 kwargs；隐藏模式只发送事件名称和时间。
                run["events"] = [{key: event[key] for key in ("name", "time") if key in event}
                                 for event in (run.get("events") or []) if isinstance(event, dict)]
            result.append(run)
        return result

    @contextmanager
    def _run(self, name, run_type="chain", inputs=None, metadata=None, run_id=None):
        """显式管理 SDK 上下文：开始/完成追踪失败时继续业务，业务异常原样传播。"""
        try:
            manager = trace(name, run_type=run_type, inputs=inputs or {},
                            metadata=metadata, run_id=run_id, client=self.client,
                            project_name=self.settings.langsmith_project)
            run = manager.__enter__()
        except Exception as error:
            self._report_error(error)
            # 根追踪失败时禁用子回调，避免产生失去根节点的云端追踪。
            with tracing_context(enabled=False):
                yield None
            return
        try:
            yield run
        except BaseException as error:
            # 包括异步取消：只记录类型，不让 SDK 自动记录含正文的完整 traceback。
            self.finish(run, error=type(error).__name__)
            raise
        finally:
            try:
                manager.__exit__(None, None, None)
            except Exception as error:
                self._report_error(error)

    def finish(self, run, outputs=None, metadata=None, error=None) -> None:
        """把结果写给 SDK；最终是否送达由后台上传决定，HTTP 响应不等待云端。"""
        if run is not None:
            try:
                run.end(outputs=outputs, metadata=metadata, error=error)
            except Exception as failure:
                self._report_error(failure)

    @contextmanager
    def review(self, request, review_id: str, session_key: str):
        """一次审核一个根追踪；会话仅上传哈希键，单次根 ID 与 review_id 对应。"""
        # 显式覆盖环境中的自动追踪开关，避免项目关闭后仍因外部配置上传审核状态。
        with tracing_context(enabled=self.enabled, client=self.client, parent=False,
                             project_name=self.settings.langsmith_project):
            if not self.enabled:
                yield None
                return
            metadata = {"review_id": review_id, "session_id": session_key,
                        "architecture": "tutoring-v1", "language": request.language,
                        "rag_top_k": self.settings.tutoring_rag_top_k,
                        "react_steps": self.settings.tutoring_react_steps,
                        "max_output_tokens": self.settings.tutoring_max_output_tokens,
                        "timeout_seconds": self.settings.tutoring_timeout_seconds}
            inputs = {} if self.settings.langsmith_hide_inputs else {"request": request.model_dump(mode="json")}
            with self._run("anyview.homework_review", inputs=inputs, metadata=metadata,
                           run_id=UUID(review_id)) as run:
                token = _ACTIVE.set(self if run is not None else None)
                try:
                    yield run
                finally:
                    _ACTIVE.reset(token)

    async def close(self) -> None:
        """关闭时在线程中有界等待 SDK 队列；不在每个审核请求中同步 flush。"""
        if self.client is not None:
            try:
                await asyncio.to_thread(self.client.flush,
                                        timeout=self.settings.langsmith_flush_timeout_seconds)
            except Exception as error:
                self._report_error(error)


@contextmanager
def cloud_span(kind, name, inputs=None):
    """复用现有工具埋点；图节点由 LangGraph 自动追踪，模型包装只作为 chain。"""
    tracing = _ACTIVE.get()
    if tracing is None or kind in {"node", "request"}:
        yield lambda result: None
        return
    # ChatOpenAI 自身生成唯一 llm 子运行；包装层不再记为 llm，避免重复计数 Token。
    run_type = "tool" if kind == "tool" else "chain"
    with tracing._run(name, run_type=run_type, inputs={"input": inputs}) as run:
        def complete(result):
            """结果的隐藏/脱敏交给共享客户端；原业务返回对象保持原样。"""
            tracing.finish(run, outputs={"result": result})
        yield complete


def cloud_event(kind, name, phase, payload=None) -> None:
    """把公开动作、重试和降级标在当前节点；不新增模型调用或请求隐藏思维链。"""
    tracing = _ACTIVE.get()
    if tracing is None:
        return
    try:
        run = get_current_run_tree()
        if run is not None:
            # 隐藏模式只保留事件名；完整模式仍应用身份、密钥和私有推理字段脱敏。
            data = {} if (tracing.settings.langsmith_hide_inputs or tracing.settings.langsmith_hide_outputs) else tracing.redact(payload)
            run.add_event({"name": f"{kind}:{name}:{phase}", "kwargs": {"data": data}})
    except Exception as error:
        tracing._report_error(error)
