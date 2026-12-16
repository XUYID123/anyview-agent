"""运行 python -m app.knowledge.ingest 构建或增量更新知识索引。"""
# 知识入库入口：读取配置，依次增量更新已注册知识库，打印各库的新索引状态。

import json

from app.knowledge.factory import create_knowledge_registry
from app.settings import get_settings


# 读取环境配置并增量构建所有注册知识索引，以格式化 JSON 打印结果。
def main() -> None:
    registry = create_knowledge_registry(get_settings())
    # 命令行建库同样先恢复未提交正文，避免扫描到崩溃遗留的失败文档。
    for mode in registry.modes:
        registry[mode].recover()
    result = registry.reload_all()
    print(json.dumps(result, ensure_ascii=False, indent=2))


# 仅直接执行此模块时更新索引；API 启动不会自动下载模型和重建知识。
if __name__ == "__main__":
    main()
