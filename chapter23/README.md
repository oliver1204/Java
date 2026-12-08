# 第 23 章 反射

本章讲解 Java 反射机制：在运行时获取类的信息并操作对象的属性、方法和构造器，这是学习框架的基础。

## 主要内容

| 包 / 文件 | 知识点 |
| --- | --- |
| `reflection/question` | 引出反射：根据 `re.properties` 配置文件创建对象并调用方法，满足开闭原则（不修改源码，只改配置） |
| `reflection/Reflection01/02` | 反射机制原理与 Java 程序的三个阶段；反射相关类 `Class`、`Method`、`Field`、`Constructor`；反射调用的性能问题与 `setAccessible(true)` 优化 |
| `reflection/class_` | `Class` 类：由系统创建、每个类只有一个 `Class` 对象；常用方法；**获取 `Class` 对象的六种方式**（`Class.forName`、`类名.class`、`对象.getClass()`、类加载器、基本类型、包装类 `TYPE`）；哪些类型有 `Class` 对象 |
| `reflection/classload_` | 静态加载与动态加载；类加载的三个阶段：加载、连接（验证、准备、解析）、初始化 |
| `reflection/ReflectionUtils` | 通过反射获取类的结构信息：属性、方法、构造器、父类、接口、注解及修饰符 |
| `reflection/ReflecCreateInstance` | 反射创建对象：调用无参/有参的 public 构造器，以及私有构造器（暴力破解） |
| `reflection/ReflecAccessProperty` | 反射操作属性，包括私有属性和静态属性 |
| `reflection/ReflecAccessMethod` | 反射调用方法，包括私有方法和静态方法，`invoke` 的返回值 |
| `javamysql` | 拓展：演示 Java 程序通过 JDBC 驱动连接并操作 MySQL |

## 课后作业（`reflection/homework`）

- 通过反射修改 `PrivateTest` 类的私有属性 `name`，并调用 `getName()` 输出。
- 通过 `Class.forName` 获取 `File` 类，打印其所有构造器，并通过反射创建文件。

## 小结

- 反射使程序可以在运行时动态创建对象、调用方法，是框架实现解耦的核心。
- 访问私有成员前需调用 `setAccessible(true)`，静态成员的 `set` / `invoke` 第一个参数可以传 `null`。
- 反射是解释执行，性能比直接调用低。
