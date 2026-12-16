---
title: C++ 无效指针与非法内存访问
language: cpp
category: runtime_exception
tags: segmentation fault, SIGSEGV, 指针, 越界, use after free
---

# C++ 无效指针与非法内存访问

## 段错误定位

空指针解引用、未初始化指针、数组越界和释放后继续访问内存，都可能引起段错误或其他未定义行为。出现 SIGSEGV 时，应先查看调用栈和崩溃行，再检查相关指针和下标。

## 修复与验证

确认内存对象的生命周期与边界，避免返回局部变量地址，使用合适的容器和所有权管理。可在受控测试环境中使用 AddressSanitizer 定位越界和释放后访问；AI 仅能给出排查建议，未实际执行工具不能声称已经验证修复。
