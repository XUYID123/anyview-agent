"""显式激活已发布历史版本；不改写 Chroma、Markdown、原文件或任务记录。"""
import argparse
import json
from app.knowledge.factory import create_knowledge_registry
from app.settings import get_settings


def activate_previous_snapshot(service, version: str) -> dict:
    """先验证历史索引与 BM25，再原子切换 current；调用时必须停写 API。"""
    metadata = service.store.metadata(version)
    if metadata.get("signature") != service.signature:
        raise ValueError("historical signature differs from current model/chunk/tokenizer configuration")
    service.validate_snapshot(metadata)
    result = service._status(metadata)
    service.store.registry.publish(service.knowledge_base, metadata)
    return result


def main() -> None:
    """不指定 version 时列出本库历史；指定时验证并激活，不手工修改 JSON。"""
    parser = argparse.ArgumentParser(description="列出/激活已发布 Chroma 历史版本，执行前停写 API")
    parser.add_argument("--knowledge-base", required=True, choices=["adaptive", "corrective", "self", "resume"])
    parser.add_argument("--version")
    args = parser.parse_args()
    service = create_knowledge_registry(get_settings())[args.knowledge_base]
    if args.version:
        service.recover()
        result = activate_previous_snapshot(service, args.version)
    else:
        manifest = service.store.registry.read(args.knowledge_base)
        result = {"current": manifest["current"], "versions": [
            {"snapshot_version": version, "chunk_count": metadata["chunk_count"], "indexed_at": metadata.get("indexed_at")}
            for version, metadata in manifest["versions"].items()]}
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
