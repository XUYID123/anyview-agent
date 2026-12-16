---
title: Java 整数除零诊断与修复
language: java
category: corrective_case
tags: ArithmeticException, division, zero, 除零
---

# 整数除零

Java 整数除法或取余运算的除数为零时会抛出 `ArithmeticException`。先根据编译或运行输出定位运算表达式，再检查除数的来源、输入边界和分支条件。修复建议应说明如何在运算前验证除数；不能仅依据异常名断言某一行已经执行。
