---
title: Java 除零异常
language: java
category: runtime_exception
tags: ArithmeticException, 除零, 整数除法, 输入校验
---

# Java 除零异常

## 典型现象

程序运行时出现 `ArithmeticException: / by zero`。

## 常见原因

整数除法的除数为 0，常见于没有校验用户输入、循环边界错误或中间计算结果为 0。

## 排查方式

1. 检查除数的来源和所有赋值路径。
2. 检查循环边界和数组长度计算。
3. 使用失败用例复现除数为 0 的输入。

## 修复方向

在执行除法前校验除数，并根据题目要求处理非法输入或边界情况。

不要只捕获异常而忽略产生 0 除数的业务原因。
