# 第 15 章 泛型

本章介绍泛型的作用、语法和使用细节，以及自定义泛型和泛型通配符，最后引入 JUnit 单元测试。

## 主要内容

| 包 / 文件 | 知识点 |
| --- | --- |
| `generic` | 传统方法的问题（不能约束类型、需要向下转型）；使用泛型改进（`improve/Generic02`）；泛型在 `ArrayList`、`HashMap`、`HashSet` 中的使用；泛型细节：只能是引用类型、可以传入子类型、简写形式 `new ArrayList<>()`；练习：用 `Comparator` 按姓名和生日对员工排序（`Employee`、`MyDate`） |
| `customgeneric` | 自定义泛型类、泛型接口、泛型方法；静态成员不能使用类的泛型；泛型数组不能直接初始化 |
| `GenericExtends` | 泛型不具备继承性；通配符 `<?>`、`<? extends A>`（上限）、`<? super A>`（下限） |
| `junit_` | JUnit 5 单元测试：使用 `@Test` 单独运行某个方法（依赖放在 `lib` 目录） |

## 课后作业

- `homework`：定义泛型类 `DAO<T>`，内部用 `Map<String, T>` 保存数据，实现 `save`、`get`、`update`、`list`、`delete`，并用 JUnit 测试 `User` 对象的增删改查。
- `myhomework`：员工排序练习的自主实现。

## 小结

- 泛型在编译期检查元素类型，提高安全性，并减少类型转换。
- 泛型类的类型在创建对象时确定，泛型方法的类型在调用时确定。
- 通配符用于方法参数，使方法可以接收某一范围的泛型类型。
