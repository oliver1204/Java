# 第 12 章 异常

本章讲解 Java 的异常体系与处理机制，使程序在出错时能够被捕获和处理，而不是直接崩溃。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `exception_` | 异常概念与体系：`Throwable` → `Error` / `Exception`；运行时异常 vs 编译时异常；常见运行时异常：`NullPointerException`、`ArithmeticException`、`ArrayIndexOutOfBoundsException`、`ClassCastException`、`NumberFormatException` |
| `try_` | `try-catch-finally` 的用法与细节：多个 `catch` 子类在前、父类在后；`finally` 一定执行；`try`/`catch` 中有 `return` 时的执行顺序；用循环反复要求用户输入整数直到正确 |
| `throws_` | `throws` 声明异常交给调用者处理；子类重写方法抛出的异常不能比父类更大；`throw` 与 `throws` 的区别 |
| `customexception_` | 自定义异常：继承 `RuntimeException`（推荐）或 `Exception`，通过构造器传入错误信息 |

`Throwable.uml` 为异常体系类图。

## 课后作业（`homework`）

- 接收命令行参数计算两数相除，分别处理参数个数不对、格式不正确、除零等异常。
- 判断代码会发生哪种异常、分析 `try-catch-finally` 的输出结果。

## 小结

- 两种处理方式：`try-catch-finally` 自己处理，或 `throws` 抛给调用者；默认是 `throws`，最终交给 JVM 打印异常并退出。
- 编译异常必须处理；运行异常可以不显式处理。
- `throw` 用在方法体中，后面跟异常对象；`throws` 用在方法声明处，后面跟异常类型。
