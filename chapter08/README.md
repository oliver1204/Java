# 第 8 章 面向对象编程（中级）

本章是面向对象的核心章节，围绕 **封装、继承、多态** 三大特性展开，并介绍包、访问修饰符、`Object` 类常用方法与 IDEA 断点调试，最后用两个小项目串联所学内容。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `pkg` | 包的作用、命名规范、`import` 导入与细节 |
| `xiaoming` / `xiaoqiang` / `use` | 不同包下同名类的区分与使用 |
| `modifier` | 四种访问修饰符：`public` / `protected` / 默认 / `private` 的访问范围 |
| `encap` | 封装：私有属性 + getter/setter，在 setter 中做数据校验（`Account` 示例） |
| `extend_` | 继承：解决代码复用、`extends` 语法、继承细节（构造器调用顺序、`super()`）、继承的内存本质（`ExtendsTheory`） |
| `super_` | `super` 访问父类属性、方法、构造器；`super` 与 `this` 的区别 |
| `override_` | 方法重写的规则（返回类型、访问权限），重写与重载的区别 |
| `poly_` | 多态：方法多态、对象多态（编译类型 vs 运行类型）、向上/向下转型、`instanceof`、属性没有多态、**动态绑定机制**、多态数组、多态参数 |
| `object_` | `==` 与 `equals`、`hashCode`、`toString`、`finalize` |
| `debug_` | 断点调试：步入/步过/跳出，追踪对象创建与动态绑定过程 |

## 项目实践

- **零钱通**（`smallchange`）：先用面向过程实现（`SmallChangeSys`），再重构为 OOP 版本（`oop/SmallChangeSysOOP` + `SmallChangeSysApp`），体会封装带来的好处。
- **房屋出租系统**（`houserent`）：按 `view` / `service` / `domain` / `utils` 分层，实现房屋的增删改查。

## 课后作业

`homework` 包：员工/教师工资计算、银行账户（`BankAccount`、`CheckingAccount`、`SavingsAccount`）、`Point` / `LabeledPoint`、`Doctor` 的 `equals` 重写等，综合练习继承、重写与多态。

## 小结

- 封装隐藏实现细节，继承提高复用性，多态提高扩展性。
- 多态的前提是继承 + 重写；**方法看运行类型，属性看编译类型**。
- 调用对象方法时，方法与运行类型动态绑定；属性则没有动态绑定，哪里声明哪里使用。
