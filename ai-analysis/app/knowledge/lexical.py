"""旧分词/评分基线，仅供质量对照；在线检索不再调用此模块。"""
# 关键词召回：使用英文标识符和中文双字切分构建词项，再计算 BM25 分数。

from collections import Counter
import math
import re


LEXICAL_VERSION = "bm25-v1"


# 提取小写英文标识符并去掉少量通用词；中文连续文本用相邻双字切分，便于轻量关键词匹配。
def tokenize(text: str) -> list[str]:
    tokens = re.findall(r"[a-z_][a-z0-9_]*", text.lower())
    tokens = [item for item in tokens if item not in {"java", "python", "cpp", "the", "and", "error"}]
    # 中文按相邻两字生成词项，例如“数组越界”得到“数组”“组越”“越界”。
    for part in re.findall(r"[\u4e00-\u9fff]+", text):
        tokens.extend(part[index:index + 2] for index in range(len(part) - 1))
    return tokens


# 按查询词计算逆文档频率，结合词频及文档长度归一化累加分数，结果顺序与 documents 对齐。
def bm25_scores(query: str, documents: list[Counter[str]], lengths: list[int]) -> list[float]:
    # 平均文档长度用于 BM25 长度归一化；空库/零长度采用兜底值避免除零。
    average = sum(lengths) / max(len(documents), 1) or 1
    scores = [0.0] * len(documents)
    for token in set(tokenize(query)):
        frequency = sum(token in doc for doc in documents)
        # 出现于越少文档的词权重越高；公式使用 k1=1.5、b=0.75。
        idf = math.log(1 + (len(documents) - frequency + 0.5) / (frequency + 0.5))
        for index, doc in enumerate(documents):
            tf = doc[token]
            if tf:
                scores[index] += idf * tf * 2.5 / (tf + 1.5 * (0.25 + 0.75 * lengths[index] / average))
    return scores
