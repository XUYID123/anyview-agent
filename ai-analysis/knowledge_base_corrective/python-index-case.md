---
title: Python 下标越界诊断与修复
language: python
category: corrective_case
tags: IndexError, list, index, 下标
---

# 下标越界

访问列表时，下标必须落在允许范围内。出现 `IndexError` 时，结合失败输入检查列表长度、循环终止条件和下标计算。若只看到代码而没有实际输出，应表述为可能发生越界的路径，不应声称已经复现。
