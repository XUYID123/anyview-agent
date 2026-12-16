"""Internal model decisions for retrieval and review arbitration."""
# 内部决策契约：规定检索评分、自检和仲裁模型必须返回的字段。

from typing import Literal

from pydantic import BaseModel, Field


# 相关性评分结果：relevant 决定是否进入纠错分支，reason 用于解释与轨迹。
class RetrievalGrade(BaseModel):
    relevant: bool
    reason: str = ""


# 单项自检结果：kind/index 定位候选，supported 判断支持性，needs_knowledge 决定是否补查。
class CritiqueItem(BaseModel):
    kind: Literal["diagnosis", "suggestion"]
    index: int = Field(ge=0)
    supported: bool
    needs_knowledge: bool = False
    reason: str = ""


# 一组逐项自检结果；缺失的诊断条目不会被默认当作已支持。
class CritiqueResult(BaseModel):
    items: list[CritiqueItem] = Field(default_factory=list)


# 仲裁选择：保留候选 ID 和待验证候选 ID；模型无权通过该结构新增诊断。
class ArbitrationPlan(BaseModel):
    summary: str = ""
    keep_ids: list[str] = Field(default_factory=list)
    uncertain_ids: list[str] = Field(default_factory=list)
