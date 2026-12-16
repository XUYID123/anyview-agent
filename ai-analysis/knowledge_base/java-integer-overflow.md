---
title: Java 整数溢出与运算类型提升
language: java
category: correctness
tags: overflow, int, long, 整数溢出, 类型提升
---

# Java 整数溢出与运算类型提升

## 大数相乘得到负数

Java int 的取值范围有限，整数加法或乘法超出范围可能回绕，通常不会像整数除零一样直接抛出异常。将 int 乘法结果赋给 long 也不能挽救已经发生的溢出，因为运算在赋值前完成。

## 修复与验证

根据输入规模估算中间值，必要时在运算前将一个操作数转换为 long，例如 (long) a * b。更大范围可考虑 BigInteger；要求检测溢出时可考虑 Math.addExact 或 Math.multiplyExact。测试最大值附近、零和负数，不要只看小样例。
