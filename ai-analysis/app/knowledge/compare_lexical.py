"""可复现词法质量对照：同一切块、语言语料与问题，只改变分词及 BM25 算法。"""
from collections import Counter
import json
from pathlib import Path
from time import perf_counter
from langchain_community.retrievers import BM25Retriever
from langchain_core.documents import Document
from app.knowledge.bm25 import BM25Entry, tokenize, LEXICAL_VERSION
from app.knowledge.common import normalize_language
from app.knowledge.lexical import tokenize as old_tokenize, bm25_scores
from app.knowledge.loader import load_markdown_documents
from app.knowledge.splitter import split_documents
from app.settings import get_settings, SERVICE_ROOT


def compare(root: Path, cases: list[dict], chunk_size: int = 450, overlap: int = 60) -> dict:
    """这是 BM25 来源命中对照，不调用向量/重排模型，不代表完整 RAG 的质量或吞吐。"""
    chunks = split_documents(load_markdown_documents(root), chunk_size, overlap)
    details, cache = [], {}
    for case in cases:
        language = normalize_language(case["language"])
        if language not in cache:
            subset = tuple(chunk for chunk in chunks if normalize_language(chunk.language) in {"general", language})
            start = perf_counter()
            terms = tuple(frozenset(tokenize(chunk.embedding_text())) for chunk in subset)
            retriever = BM25Retriever.from_documents(
                [Document(page_content=chunk.embedding_text(), metadata={"chunk_id": chunk.chunk_id}) for chunk in subset],
                preprocess_func=tokenize, bm25_params={"k1": 1.5, "b": 0.75}) if subset and any(terms) else None
            entry = BM25Entry(retriever, subset, terms)
            build_ms = (perf_counter() - start) * 1000
            counts = [Counter(old_tokenize(chunk.embedding_text())) for chunk in subset]
            cache[language] = (entry, counts, build_ms)
        entry, counts, build_ms = cache[language]
        old_scores = bm25_scores(case["query"], counts, [sum(count.values()) for count in counts])
        old_rank = sorted([(chunk, score) for chunk, score in zip(entry.chunks, old_scores) if score > 0],
                          key=lambda item: (-item[1], item[0].chunk_id))
        start = perf_counter()
        new_rank = entry.candidates(case["query"], 3)
        scoring_ms = (perf_counter() - start) * 1000
        old_top = [(chunk.source, round(score, 6)) for chunk, score in old_rank[:3]]
        new_top = [(chunk.source, round(score, 6)) for chunk, score in new_rank]
        details.append({**case, "old_tokens": old_tokenize(case["query"]), "new_tokens": tokenize(case["query"]),
                        "old_top3": old_top, "new_top3": new_top,
                        "old_hit3": case["source"] in [source for source, _ in old_top],
                        "new_hit3": case["source"] in [source for source, _ in new_top],
                        "filtered_chunks": len(entry.chunks), "new_scoring_ms": round(scoring_ms, 3)})
    return {"scope": "词法检索小样本对照；未测向量、重排、生成或生产性能", "lexical_version": LEXICAL_VERSION,
            "case_count": len(cases), "chunk_count": len(chunks),
            "old_hits_at_3": sum(item["old_hit3"] for item in details),
            "new_hits_at_3": sum(item["new_hit3"] for item in details),
            "language_build_ms": {language: round(data[2], 3) for language, data in cache.items()}, "details": details}


def main() -> None:
    """使用项目既有七条样例；输出路径固定，不依赖命令运行目录。"""
    settings = get_settings()
    cases = json.loads((SERVICE_ROOT / "evals" / "retrieval.json").read_text(encoding="utf-8"))
    report = compare(Path(settings.knowledge_base_path), cases, settings.knowledge_chunk_size, settings.knowledge_chunk_overlap)
    output = SERVICE_ROOT / "data" / "lexical-comparison.json"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({key: value for key, value in report.items() if key != "details"}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
