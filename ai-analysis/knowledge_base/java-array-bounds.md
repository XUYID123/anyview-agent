---
title: Java 数组下标与循环边界
language: java
category: boundary
tags: ArrayIndexOutOfBoundsException, 越界, length, 数组
---

# Java 数组下标与循环边界

## 现象与原因

数组长度为 n 时，有效下标为 0 到 n-1。访问负数下标或下标等于数组长度会触发 ArrayIndexOutOfBoundsException。循环使用 i <= array.length 是常见错误，访问 array[i+1] 时还需检查下一元素是否存在。

## 修复与验证

根据访问表达式推导循环上界，访问 array[i] 应满足 0 <= i < array.length。不要机械修改所有小于等于符号，先确认算法区间是否闭合。测试空数组、单个元素、首尾元素，以及需要访问相邻元素的情况。
