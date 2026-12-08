# 第 11 章 枚举和注解

本章介绍 Java 中的枚举类型和三个基本注解，并通过本章作业综合复习面向对象的知识。

## 主要内容

### 枚举（`enum_`）

| 文件 | 知识点 |
| --- | --- |
| `Enumeration01` | 引出枚举：普通类表示季节存在的问题 |
| `Enumeration02` | 自定义类实现枚举：构造器私有化、`public static final` 对象、只提供 getter |
| `Enumeration03` | 使用 `enum` 关键字实现枚举，常量必须写在首行，多个常量用逗号分隔 |
| `EnumDetail` | `enum` 类隐式继承 `java.lang.Enum`，是 `final` 类，不能再继承其他类但可以实现接口 |
| `EnumMethod` | 常用方法：`name()`、`ordinal()`、`values()`、`valueOf()`、`compareTo()` |
| `EnumExercise01/02` | 枚举练习，配合增强 `for` 和 `switch` 使用 |

### 注解（`annotation_`）

- `@Override`：限定某个方法重写父类方法，编译器会做语法校验。
- `@Deprecated`：标记已过时的类或方法，可用于新旧版本过渡。
- `@SuppressWarnings`：抑制编译器警告，如 `{"all"}`、`{"unchecked"}`。
- 元注解简介：`@Retention`、`@Target`、`@Documented`、`@Inherited`。

## 课后作业（`homework`）

综合练习静态变量、内部类、匿名内部类、接口、枚举等，其中 `Vehicles` / `Horse` / `Boat` / `Plane` / `VehiclesFactory` 实现了一个“唐僧过河”的交通工具案例：用接口定义行为，用工厂类获取对象，并保证马始终是同一匹（单例思想）。

## 小结

- 当某个类的对象只有有限个且固定时（如季节、星期），应使用枚举。
- 注解不影响程序逻辑，但可以被编译器或框架读取，是后续学习框架的基础。
