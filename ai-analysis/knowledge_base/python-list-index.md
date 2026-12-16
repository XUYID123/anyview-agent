---
title: Python 列表下标越界
language: python
category: runtime_exception
tags: IndexError, list index out of range, 列表, 越界
---

# Python 列表下标越界

## 现象与原因

访问列表不存在的位置会产生 IndexError: list index out of range。常见原因包括对空列表取第一个元素、循环范围超过 len(items)，或遍历时删除元素造成长度变化。负数下标也有范围限制。

## 修复与验证

优先直接遍历元素，确实需要下标时检查索引与列表长度。对空输入定义业务行为，不要用宽泛的异常捕获掩盖错误。验证空列表、一个元素及删除首尾元素的情况。
