# Anyview 编程知识库

将可复用的编程知识写成 Markdown 文件放在本目录。文件可以使用以下元数据：

```text
---
title: Java 除零异常
language: java
category: runtime_exception
tags: ArithmeticException, 除零, 输入校验
---
```

此目录属于 Adaptive-RAG，保存语言规则、异常原因、安全防御和性能/并发原则。
正式上传使用 `POST /api/v1/documents/ingest`，会保存原件、解析 Markdown 并发布新的不可变 Chroma 快照；BM25 由同版本正文构建。
手动修改目录后可调用 `POST /api/v1/knowledge/reload?knowledge_base=adaptive` 发布新快照；服务启动不会自动重建索引。

2026-10-10 补充了 Java SE 17、Python 3.13、C++ Core Guidelines 与 OWASP 的 15 份阅读资料，共 22 份文档、362 个切块。
来源下载与整理包位于 `data/source_imports/code-review-2026-10-10/`，正式文档在 `documents/<上传任务ID>.md`。
中文导读与官方原文明确区分，阅读资料保留来源、许可、整理日期和原件 SHA-256。
