"""知识层共用的语言标签和向量校验，不涉及存储。"""
import numpy as np


def normalize_language(language: str) -> str:
    """文档与查询使用相同标签，避免语言别名过滤遗漏。"""
    value = language.strip().lower()
    return {"c++": "cpp", "cxx": "cpp", "py": "python", "python3": "python", "java8": "java"}.get(value, value)


def normalize_vectors(vectors, dimension: int | None = None) -> np.ndarray:
    """校验数量之外的二维、等长、有限和非零约束，并单位化。"""
    matrix = np.asarray(vectors, dtype=np.float32)
    if matrix.ndim != 2 or not matrix.shape[1] or not np.isfinite(matrix).all():
        raise ValueError("invalid embedding matrix")
    if dimension is not None and matrix.shape[1] != dimension:
        raise ValueError("embedding dimension changed")
    norms = np.linalg.norm(matrix.astype(np.float64), axis=1, keepdims=True)
    if not np.isfinite(norms).all() or (norms <= 0).any():
        raise ValueError("invalid embedding norm")
    return (matrix / norms).astype(np.float32)
