# 第 8 章 面向对象编程（中级）学习笔记

本章是 Java 面向对象的核心章节：先介绍组织代码的 **包** 与控制可见性的 **访问修饰符**，然后依次讲解面向对象三大特征 **封装、继承、多态**（含 `super`、方法重写、动态绑定），再学习所有类的祖宗 `Object` 的常用方法和 IDEA **断点调试**，最后用 **零钱通**、**房屋出租系统** 两个项目和一组课后作业把知识串起来。

> 源码位于 `src/com/hspedu/` 下，下文用“示例代码：`包/文件名`”指向对应源码（`out/` 是编译输出，忽略）。

---

## 目录

1. [包 package](#1-包-package)
2. [访问修饰符](#2-访问修饰符)
3. [封装 encapsulation](#3-封装-encapsulation)
4. [继承 extends](#4-继承-extends)
5. [super 关键字](#5-super-关键字)
6. [方法重写 override](#6-方法重写-override)
7. [多态 polymorphism](#7-多态-polymorphism)
8. [动态绑定机制（重难点）](#8-动态绑定机制重难点)
9. [多态的应用：多态数组与多态参数](#9-多态的应用多态数组与多态参数)
10. [Object 类详解](#10-object-类详解)
11. [断点调试 Debug](#11-断点调试-debug)
12. [项目一：零钱通](#12-项目一零钱通)
13. [项目二：房屋出租系统](#13-项目二房屋出租系统)
14. [课后作业](#14-课后作业)
15. [本章重点回顾](#15-本章重点回顾)

---

## 1. 包 package

### 1.1 概念与作用

包的本质就是**创建不同的文件夹/目录来保存类文件**。它有三大作用：

1. **区分相同名字的类**：例如 `com.xiaoming.Dog` 和 `com.xiaoqiang.Dog` 可以同时存在。
2. **当类很多时，可以很好地管理类**（类似 Java API 文档按包组织）。
3. **控制访问范围**（配合访问修饰符，见第 2 节）。

### 1.2 语法与规则

```java
package com.hspedu;   // 声明当前类所在的包
```

- **命名规则**：只能包含数字、字母、下划线、小圆点 `.`；不能以数字开头；不能是关键字或保留字。
- **命名规范**：一般是小写字母 + 小圆点，形如 `com.公司名.项目名.业务模块名`，例如 `com.hspedu.oa.model`、`com.sina.crm.user`。

### 1.3 常用的包

| 包 | 说明 |
| --- | --- |
| `java.lang.*` | 基本包，**默认引入**，不需要 import（如 `Math`、`String`） |
| `java.util.*` | 系统提供的工具包，如 `Scanner`、`Arrays`、`Date` |
| `java.net.*` | 网络包，做网络开发 |
| `java.awt.*` | 做 Java 界面开发（GUI） |

### 1.4 引入包 import

```java
import java.util.Scanner; // 只引入 java.util 包下的 Scanner 类
import java.util.*;       // 引入 java.util 包下的所有类
```

老韩建议：**用到哪个类就导入哪个类，不建议使用 `*` 导入**。

### 1.5 使用细节

1. `package` 语句的作用是声明当前类所在的包，**必须放在文件的最上面**（注释除外），一个类中**最多只有一句** `package`。
2. `import` 指令放在 `package` 下面、类定义前面，**可以有多句且没有顺序要求**。
3. 同一个类中用到两个包下的同名类时，只能 import 其中一个，另一个必须使用**全类名**（包名 + 类名）：

```java
import com.xiaoqiang.Dog;

Dog dog = new Dog();                              // com.xiaoqiang.Dog
com.xiaoming.Dog dog1 = new com.xiaoming.Dog();   // 用全类名区分
System.out.println(dog);   // com.xiaoqiang.Dog@1540e19d
System.out.println(dog1);  // com.xiaoming.Dog@677327b6
```

4. 系统已经提供了大量实用类，例如用 `Arrays.sort(arr)` 就能完成数组排序，不必自己写冒泡。

示例代码：`pkg/Import01.java`、`pkg/PkgDetail.java`、`com/use/Test.java`、`com/xiaoming/Dog.java`、`com/xiaoqiang/Dog.java`

---

## 2. 访问修饰符

### 2.1 概念

Java 提供四种访问控制修饰符，用于控制**方法和属性（成员变量）**的访问权限（范围）：

1. `public`：对外公开。
2. `protected`：对子类和同一个包中的类公开。
3. 默认（不写任何修饰符）：对同一个包的类公开。
4. `private`：只有类本身可以访问，不对外公开。

### 2.2 访问范围表（必背）

| 访问级别 | 修饰符 | 同类 | 同包 | 子类（不同包） | 不同包 |
| --- | --- | :---: | :---: | :---: | :---: |
| 公开 | `public` | ✓ | ✓ | ✓ | ✓ |
| 受保护 | `protected` | ✓ | ✓ | ✓ | ✗ |
| 默认 | 无修饰符 | ✓ | ✓ | ✗ | ✗ |
| 私有 | `private` | ✓ | ✗ | ✗ | ✗ |

### 2.3 使用细节

1. 修饰符可以用来修饰类中的**属性、成员方法以及类**。
2. **只有默认和 `public` 才能修饰类**（外部类），并遵循上表的访问特点。例如 `class Tiger {}` 就是默认访问级别的类。
3. 成员方法的访问规则和属性完全一样。
4. 子类继承相关的访问规则在学完继承后再体会：子类可以直接使用父类的 `public`、`protected`（以及同包时的默认）成员，`private` 成员不能直接访问。

### 2.4 代码验证

```java
package com.hspedu.modifier;
public class A {
    public int n1 = 100;
    protected int n2 = 200;
    int n3 = 300;
    private int n4 = 400;
    public void m1() { System.out.println(n1 + n2 + n3 + n4); } // 同类：4 个都能访问
}

// 同包的 B：能访问 n1 n2 n3，不能访问 n4（a.m4() 报错）
// 不同包 com.hspedu.pkg.Test：只能访问 public 的 n1 和 m1()
```

示例代码：`modifier/A.java`、`modifier/B.java`、`modifier/Test.java`、`pkg/Test.java`

---

## 3. 封装 encapsulation

### 3.1 概念与好处

封装就是把抽象出的**数据（属性）**和**对数据的操作（方法）**封装在一起，数据被保护在内部，程序的其它部分只能通过**被授权的操作（方法）**才能对数据进行操作。

好处：

1. **隐藏实现细节**：调用者只管调用方法、传参即可。
2. **可以对数据进行验证**，保证安全合理（例如年龄必须在 1~120）。

### 3.2 实现三步

1. 将属性私有化 `private`（外部不能直接修改属性）。
2. 提供一个公共的 `set` 方法，用于对属性判断并赋值：
   ```java
   public void setXxx(类型 参数名) {
       // 加入数据验证的业务逻辑
       属性 = 参数名;
   }
   ```
3. 提供一个公共的 `get` 方法，用于获取属性的值：
   ```java
   public 类型 getXxx() {
       // 可以加入权限判断
       return xx;
   }
   ```

### 3.3 使用细节

1. setter/getter 可以用 IDEA 快捷键 `alt + insert` 生成，再按需求补充校验逻辑。
2. **封装与构造器结合**：如果构造器里直接 `this.age = age`，就会绕过 setter 的校验。解决办法是**在构造器中调用 set 方法**，这样通过构造器创建对象时同样会做验证。
3. 不想公开的数据（如工资）可以只在 getter 中加入权限判断，或干脆不提供 getter。
4. 不满足条件时，可以打印提示并给一个默认值（由程序员自己定）。

### 3.4 示例：Person 的校验

需求：不能随便查看人的年龄、工资等隐私，并对设置的年龄做合理验证；年龄必须在 1~120，否则给默认 18；名字长度在 2~6 个字符。

```java
class Person {
    public String name;
    private int age;
    private double salary;

    public Person(String name, int age, double salary) {
        // 将 set 方法写在构造器中，仍然可以验证
        setName(name);
        setAge(age);
        setSalary(salary);
    }
    public void setAge(int age) {
        if (age >= 1 && age <= 120) {
            this.age = age;
        } else {
            System.out.println("你设置年龄不对，需要在 (1-120), 给默认年龄18 ");
            this.age = 18;
        }
    }
    // ... setName 校验长度 2~6，不合法给默认名 "无名人"
}
```

### 3.5 练习：Account 账户

要求：姓名长度为 2/3/4 位，余额必须 > 20，密码必须是 6 位；不满足时给出提示并赋默认值；通过 setXxx 给属性赋值。

设计要点：3 个属性全部 `private`；有参构造器内部调用 `setName / setBalance / setPwd`；`setName` 不合法时默认“无名”，`setPwd` 不合法时默认 `"000000"`，`setBalance` 不合法时余额保持默认 0；`showInfo()` 中可以增加权限校验。

示例代码：`encap/Encapsulation01.java`、`encap/Account.java`、`encap/TestAccount.java`

---

## 4. 继承 extends

### 4.1 为什么需要继承

`extend_/Pupil.java`（小学生）和 `extend_/Graduate.java`（大学生）两个类的属性 `name / age / score` 和方法 `setScore / showInfo` 几乎完全一样，只有 `testing()` 不同，代码冗余。继承就是为了**解决代码复用**。

当多个类存在相同的属性和方法时，可以从这些类中**抽象出父类**，在父类中定义这些相同的属性和方法，所有子类不需要重新定义，只需通过 `extends` 声明继承父类即可。

### 4.2 语法

```java
class 子类 extends 父类 {
}
```

- 子类会自动拥有父类定义的属性和方法。
- 父类又叫**超类、基类**；子类又叫**派生类**。

改进后（`extend_/improve_`）：`Student` 中放共有的 `name / age / score / setScore() / showInfo()`，`Pupil` 和 `Graduate` 只需 `extends Student` 并写自己的 `testing()`。

继承的好处：**代码复用性提高了；代码的扩展性和维护性提高了**。

### 4.3 继承的十条细节（重点）

1. **子类继承了所有的属性和方法**，非私有的属性和方法可以在子类中直接访问；但**私有属性和方法不能在子类直接访问**，要通过父类提供的公共方法去访问（如 `getN4()`、`callTest400()`）。
2. **子类必须调用父类的构造器，完成父类的初始化**。
3. 创建子类对象时，**不管使用子类的哪个构造器，默认情况下总会去调用父类的无参构造器**（编译器在子类构造器第一行隐式加了 `super();`）。如果父类没有提供无参构造器，则必须在子类的构造器中用 `super(参数)` 去指定使用父类的哪个构造器，否则**编译不通过**。
4. 如果希望指定去调用父类的某个构造器，则显式调用一下：`super(参数列表)`。
5. `super(...)` 在使用时，**必须放在构造器的第一行**（`super(...)` 只能在构造器中使用）。
6. `super()` 和 `this()` 都只能放在构造器第一行，因此**这两个调用不能共存在同一个构造器中**。
7. Java 所有类都是 `Object` 类的子类，`Object` 是所有类的基类（IDEA 中 `ctrl + H` 可查看类的继承关系）。
8. 父类构造器的调用不限于直接父类，**会一直往上追溯直到 `Object` 类（顶级父类）**，所以构造器的执行顺序是从顶级父类往下依次执行。
9. 子类最多只能继承一个父类（指直接继承），即 Java 是**单继承机制**。思考：如何让 A 类继承 B 类和 C 类？答：A 继承 B，B 继承 C。
10. **不能滥用继承**，子类和父类之间必须满足 **is-a** 的逻辑关系。例如 `Cat extends Animal`（猫是一种动物）合理；`Person extends Music` 就不合理。

### 4.4 构造器调用顺序演示

继承链：`Object <- TopBase <- Base <- Sub`

```java
Sub sub3 = new Sub("king", 10);   // Sub(String,int) 中写了 super("king", 20)
sub3.sayOk();
```

输出：

```
构造器TopBase() 被调用...                    // Base(String,int) 第一行隐含 super()
父类Base(String name, int age)构造器被调用....
子类Sub(String name, int age)构造器被调用....
100 200 300                                 // 子类可直接访问 n1 n2 n3
test100
test200
test300
n4=400                                      // 私有属性通过父类公共方法 getN4() 访问
test400                                     // 私有方法通过父类公共方法 callTest400() 访问
```

示例代码：`extend_/TopBase.java`、`extend_/Base.java`、`extend_/Sub.java`、`extend_/ExtendsDetail.java`

### 4.5 继承的本质：内存布局与属性查找（重点）

```java
class GrandPa { String name = "大头爷爷"; String hobby = "旅游"; }
class Father extends GrandPa { String name = "大头爸爸"; private int age = 39; public int getAge() { return age; } }
class Son extends Father { String name = "大头儿子"; }

Son son = new Son();
```

**内存分析**：

1. 首先在方法区**加载类信息**，顺序是 `Object → GrandPa → Father → Son`（先加载父类）。
2. 在堆中为 `Son` 对象分配一块空间，这块空间里**同时存放了三个类各自定义的属性**，即使同名也互不覆盖：
   ```
   堆中 Son 对象
   ┌───────────────────────────────────┐
   │ GrandPa: name="大头爷爷" hobby="旅游"│
   │ Father : name="大头爸爸" age=39     │
   │ Son    : name="大头儿子"            │
   └───────────────────────────────────┘
   栈 main: son ──→ 指向上面这个对象
   ```
3. 字符串常量如 `"大头儿子"` 放在常量池中，对象里存的是引用。

**访问属性时的查找规则**（如 `son.name`）：

1. 首先看子类是否有该属性；
2. 如果子类有这个属性，**并且可以访问**，则返回信息；
3. 如果子类没有这个属性，就看父类有没有（有且可访问就返回）；
4. 父类没有就按照 (3) 的规则继续找上级父类，直到 `Object`。

```java
son.name      // "大头儿子"
son.hobby     // "旅游"（Son、Father 都没有，找到 GrandPa）
son.getAge()  // 39（通过 Father 的公共方法访问私有属性）
son.age       // 编译错误！Father 中找到了 age 但它是 private，不能访问就报错，不会再去找 GrandPa
```

> 关键点：查找过程中**找到了但不能访问，直接报错**（cannot access），不会跳过它继续往上找。

示例代码：`extend_/ExtendsTheory.java`

### 4.6 继承练习

**练习 1**：`main` 中执行 `B b = new B();` 输出什么？

```java
class A { A() { System.out.println("a"); }  A(String name) { System.out.println("a name"); } }
class B extends A {
    B() { this("abc"); System.out.println("b"); }
    B(String name) { /* 默认有 super(); */ System.out.println("b name"); }
}
```

答案：`a` → `b name` → `b`。`B()` 第一行是 `this("abc")`，所以它自己不再有 `super()`；而 `B(String)` 里隐含 `super()`。

**练习 2**：`C c = new C();` 输出什么？（`C extends B extends A`，`C()` 中 `this("hello")`，`C(String)` 中 `super("hahah")`）

```
我是A类
hahah我是B类的有参构造
我是c类的有参构造
我是c类的无参构造
```

**练习 3**：编写 `Computer`（cpu、memory、disk，`getDetails()` 返回详细信息），子类 `PC` 增加 `brand`，`NotePad` 增加 `color`。设计要点体现了**继承设计的基本思想：父类的构造器完成父类属性初始化，子类的构造器完成子类属性初始化**：

```java
public PC(String cpu, int memory, int disk, String brand) {
    super(cpu, memory, disk);   // 父类属性交给父类构造器
    this.brand = brand;         // 子类属性自己初始化
}
public void printInfo() {
    System.out.println(getDetails() + " brand=" + brand);  // 复用父类方法
}
```

示例代码：`extend_/exercise/ExtendsExercise01.java`、`ExtendsExercise02.java`、`ExtendsExercise03.java`、`Computer.java`、`PC.java`

---

## 5. super 关键字

### 5.1 概念与语法

`super` 代表**父类的引用**，用于访问父类的属性、方法、构造器。

| 用法 | 语法 | 限制 |
| --- | --- | --- |
| 访问父类属性 | `super.属性名` | 不能访问父类 `private` 属性 |
| 访问父类方法 | `super.方法名(参数列表)` | 不能访问父类 `private` 方法 |
| 访问父类构造器 | `super(参数列表)` | 只能放在构造器第一句，只能出现一句 |

### 5.2 super 带来的便利

1. 调用父类构造器的好处：**分工明确**，父类属性由父类初始化，子类属性由子类初始化。
2. 当子类中有和父类**成员（属性和方法）重名**时，为了访问父类的成员，**必须通过 `super`**。如果没有重名，使用 `super`、`this`、直接访问效果是一样的。
3. `super` 的访问**不限于直接父类**，如果爷爷类和本类中有同名成员，也可以用 `super` 去访问爷爷类的成员；如果多个上级类中都有同名成员，使用 `super` 访问**遵循就近原则**（A → B → C）。

### 5.3 查找规则对比（重点）

**调用方法** `cal()` / `this.cal()` 的查找顺序：

1. 先找本类，如果有，则调用；
2. 如果没有，则找父类（如果有并且可以调用，则调用）；
3. 如果父类没有，则继续找父类的父类，直到 `Object` 类。
   - 找到了但不能访问 → 报错 cannot access；
   - 一直没找到 → 提示方法不存在。

**`super.cal()`**：**跳过本类，直接从父类开始查找**，其余规则一样。

**访问属性** `n1` / `this.n1` 与 `super.n1` 的规则和方法完全相同。

```java
class Base { public int n1 = 999; public void cal() { System.out.println("Base类的cal() 方法..."); } }
class A extends Base { /* 没有 n1，也没有 cal() */ }
class B extends A {
    public int n1 = 888;
    public void test() {
        System.out.println("super.n1=" + super.n1); // 999：A 没有，继续找到 Base
        super.cal();                                 // Base类的cal() 方法...
    }
}
```

### 5.4 super 和 this 的比较

| 区别点 | `this` | `super` |
| --- | --- | --- |
| 访问属性 | 访问本类中的属性，如果本类没有此属性则从父类中继续查找 | 从父类开始查找属性 |
| 调用方法 | 访问本类中的方法，如果本类没有此方法则从父类继续查找 | 直接从父类开始查找方法 |
| 调用构造器 | 调用本类构造器，必须放在构造器的首行 | 调用父类构造器，必须放在子类构造器的首行 |
| 特殊 | 表示当前对象 | 子类中访问父类对象 |

示例代码：`super_/Base.java`、`super_/A.java`、`super_/B.java`、`super_/Super01.java`

---

## 6. 方法重写 override

### 6.1 概念

方法重写（覆盖）就是：子类有一个方法，和父类的某个方法的**名称、返回类型、参数一样**，那么就说子类的这个方法覆盖了父类的方法。

```java
class Animal { public void cry() { System.out.println("动物叫唤.."); } }
class Dog extends Animal {
    public void cry() { System.out.println("小狗汪汪叫.."); }  // 重写了 Animal 的 cry
}
new Dog().cry();  // 小狗汪汪叫..
```

### 6.2 重写需要满足的条件

1. 子类方法的**形参列表、方法名称**要和父类方法的形参列表、方法名称**完全一样**。
2. 子类方法的**返回类型和父类方法返回类型一样，或者是父类返回类型的子类**。比如父类返回 `Object`，子类返回 `String` 可以；反过来父类返回 `String`、子类返回 `Object` 编译错误；父类返回 `AAA`，子类可以返回其子类 `BBB`。
3. **子类方法不能缩小父类方法的访问权限**（`public > protected > 默认 > private`）。如父类 `protected void eat()`，子类可以写成 `public void eat()`，反之不行。

### 6.3 使用细节

1. 重写方法上可以加 `@Override` 注解，编译器会检查它是否真的构成重写，写错方法名或参数时能及时报错。
2. 重写时经常用 `super.方法()` 复用父类的实现，再追加子类特有的部分（体现 super 的好处——代码复用）。
3. 父类的 `private` 方法子类看不到，不存在重写一说。

### 6.4 重载 vs 重写（高频面试题）

| 名称 | 发生范围 | 方法名 | 形参列表 | 返回类型 | 修饰符 |
| --- | --- | --- | --- | --- | --- |
| 重载 overload | 本类 | 必须一样 | 类型、个数或顺序至少有一个不同 | 无要求 | 无要求 |
| 重写 override | 父子类 | 必须一样 | 相同 | 子类重写的方法返回类型和父类一样，或者是其子类 | 子类方法不能缩小父类方法的访问范围 |

### 6.5 练习

编写 `Person`（private name、age，构造器，`say()` 返回自我介绍），`Student extends Person` 增加 private `id`、`score`，重写 `say()`：

```java
public Student(String name, int age, int id, double score) {
    super(name, age);   // 调用父类构造器
    this.id = id;
    this.score = score;
}
public String say() {
    return super.say() + " id=" + id + " score=" + score;  // 复用父类 say
}
```

示例代码：`override_/Animal.java`、`override_/Dog.java`、`override_/Override01.java`、`override_/Person.java`、`override_/Student.java`、`override_/OverrideExercise.java`

---

## 7. 多态 polymorphism

### 7.1 为什么需要多态

主人喂食问题：主人给小狗喂骨头、给小猫喂鱼……如果为每种组合写一个 `feed(Dog, Bone)`、`feed(Cat, Fish)` 方法，动物和食物一多，`feed` 方法就非常多，不利于管理和维护。

使用多态后，只需一个方法：

```java
// animal 编译类型是 Animal，可以指向（接收）Animal 子类的对象
// food   编译类型是 Food，  可以指向（接收）Food 子类的对象
public void feed(Animal animal, Food food) {
    System.out.println("主人 " + name + " 给 " + animal.getName() + " 吃 " + food.getName());
}
tom.feed(new Dog("大黄~"), new Bone("大棒骨~"));
tom.feed(new Pig("小花猪"), new Rice("米饭"));   // 新增动物/食物，feed 无需修改
```

多态：**方法或对象具有多种形态**，是面向对象的第三大特征，**建立在封装和继承基础之上**。

示例代码：`poly_/Master.java`、`poly_/Poly01.java`、`poly_/Animal.java`、`poly_/Food.java` 等

### 7.2 多态的具体体现

**（1）方法的多态**：重载和重写都体现多态。

```java
a.sum(10, 20);       // 传入不同参数调用不同 sum —— 重载体现多态
a.sum(10, 20, 30);
a.say(); b.say();    // 父子类同名方法表现不同 —— 重写体现多态
```

**（2）对象的多态（核心、难点、重点）**，四句话必须背下来：

1. 一个对象的**编译类型和运行类型可以不一致**；
2. **编译类型在定义对象时就确定了，不能改变**；
3. **运行类型是可以变化的**；
4. 编译类型看定义时 `=` 号的**左边**，运行类型看 `=` 号的**右边**。

```java
Animal animal = new Dog();   // 编译类型 Animal，运行类型 Dog
animal.cry();                // 小狗汪汪叫（运行时看运行类型）
animal = new Cat();          // 编译类型仍是 Animal，运行类型变成 Cat
animal.cry();                // 小猫喵喵叫
```

示例代码：`poly_/PloyMethod.java`、`poly_/objectpoly_/PolyObject.java`

### 7.3 多态的前提

两个对象（类）**存在继承关系**。

### 7.4 向上转型

1. **本质**：父类的引用指向了子类的对象。
2. **语法**：`父类类型 引用名 = new 子类类型();`（`Object obj = new Cat();` 也可以，`Object` 也是 `Cat` 的父类）
3. **特点**：编译类型看左边，运行类型看右边。
   - 可以调用父类中的所有成员（需遵守访问权限）；
   - **不能调用子类中特有的成员**——因为在编译阶段，能调用哪些成员是由**编译类型**决定的；
   - **最终运行效果看子类（运行类型）的具体实现**，即调用方法时从子类（运行类型）开始查找方法，然后调用，规则与前面讲的方法调用规则一致。

```java
Animal animal = new Cat();
animal.eat();          // 猫吃鱼（Cat 重写了 eat）
animal.run();          // 跑（Cat 没有，找到父类 Animal）
// animal.catchMouse(); // 编译错误，catchMouse 是 Cat 特有方法
```

### 7.5 向下转型

1. **语法**：`子类类型 引用名 = (子类类型) 父类引用;`
2. **只能强转父类的引用，不能强转父类的对象**（对象本身不会变）。
3. **要求父类的引用必须指向的是当前目标类型的对象**。
4. 向下转型后，就**可以调用子类类型中的所有成员**。

```java
Animal animal = new Cat();
Cat cat = (Cat) animal;   // cat 的编译类型 Cat，运行类型 Cat
cat.catchMouse();         // 猫抓老鼠
Dog dog = (Dog) animal;   // 编译通过，但运行时抛出 ClassCastException（animal 实际指向 Cat）
```

示例代码：`poly_/detail_/PolyDetail.java`、`detail_/Animal.java`、`detail_/Cat.java`

### 7.6 属性没有多态（属性没有重写之说）

**属性的值看编译类型**。

```java
class Base { int count = 10; }
class Sub extends Base { int count = 20; }

Base base = new Sub();
System.out.println(base.count);  // 10（看编译类型 Base）
Sub sub = new Sub();
System.out.println(sub.count);   // 20
```

示例代码：`poly_/detail_/PolyDetail02.java`

### 7.7 instanceof 比较操作符

`对象 instanceof 类型`：判断**对象的运行类型**是否为 XX 类型或 XX 类型的子类型，返回 boolean。

```java
class AA {}  class BB extends AA {}

BB bb = new BB();
bb instanceof BB;        // true
bb instanceof AA;        // true
AA aa = new BB();        // 编译类型 AA，运行类型 BB
aa instanceof AA;        // true
aa instanceof BB;        // true —— 看的是运行类型
new Object() instanceof AA;  // false
"hello" instanceof Object;   // true
// "hello" instanceof AA;    // 编译错误：String 与 AA 没有继承关系，不可能成立
```

> `instanceof` 通常和向下转型配合使用：先判断，再转型，避免 `ClassCastException`。

示例代码：`poly_/detail_/PolyDetail03.java`

### 7.8 多态练习（属性看编译类型、方法看运行类型）

```java
class Base { int count = 10; public void display() { System.out.println(this.count); } }
class Sub extends Base { int count = 20; public void display() { System.out.println(this.count); } }

Sub s = new Sub();
System.out.println(s.count);  // 20
s.display();                  // 20
Base b = s;
System.out.println(b == s);   // true，指向同一个对象
System.out.println(b.count);  // 10，属性看编译类型
b.display();                  // 20，方法看运行类型（Sub 的 display，其中 this.count 是 Sub 的 count）
```

示例代码：`poly_/PolyExercise02.java`

---

## 8. 动态绑定机制（重难点）

### 8.1 两条规则

1. **当调用对象方法的时候，该方法会和该对象的内存地址 / 运行类型绑定**。
2. **当调用对象属性时，没有动态绑定机制，哪里声明，哪里使用**。

### 8.2 经典案例

```java
class A {
    public int i = 10;
    public int sum()  { return getI() + 10; }
    public int sum1() { return i + 10; }
    public int getI() { return i; }
}
class B extends A {
    public int i = 20;
//  public int sum()  { return i + 20; }
    public int getI() { return i; }
//  public int sum1() { return i + 10; }
}

A a = new B();               // 编译类型 A，运行类型 B
System.out.println(a.sum());  // ?
System.out.println(a.sum1()); // ?
```

**情况一：B 中的 `sum()`、`sum1()` 没有注释掉** → 直接调用 B 的方法：`a.sum()` = 20 + 20 = **40**，`a.sum1()` = 20 + 10 = **30**。

**情况二：注释掉 B 的 `sum()`、`sum1()`（即源码中的状态）**：

- `a.sum()`：运行类型是 B，B 没有 `sum()`，于是调用父类 A 的 `sum()`；`sum()` 中调用 `getI()` 是**方法**，触发动态绑定，和运行类型 B 绑定 → 调用 B 的 `getI()` 返回 B 的 `i = 20`；结果 20 + 10 = **30**。
- `a.sum1()`：B 没有，调用 A 的 `sum1()`；其中 `i` 是**属性**，没有动态绑定，在 A 中声明就用 A 的 `i = 10`；结果 10 + 10 = **20**。

> 记忆口诀：**方法看运行类型（动态绑定），属性看声明位置（编译类型）**。即使代码执行到了父类方法内部，再调用的方法依然从运行类型开始找。

示例代码：`poly_/dynamic_/DynamicBinding.java`

---

## 9. 多态的应用：多态数组与多态参数

### 9.1 多态数组

**概念**：数组的定义类型为父类类型，里面保存的实际元素类型为子类类型。

需求：创建 1 个 `Person`、2 个 `Student`、2 个 `Teacher`，统一放在数组中，调用每个对象的 `say()`；如果是学生调用 `study()`，是老师调用 `teach()`。

```java
Person[] persons = new Person[5];
persons[0] = new Person("jack", 20);
persons[1] = new Student("mary", 18, 100);
persons[3] = new Teacher("scott", 30, 20000);
// ...
for (Person person : persons) {
    // 编译类型是 Person，运行类型由 JVM 根据实际情况判断
    System.out.println(person.say());          // 动态绑定，调用各自重写的 say
    if (person instanceof Student) {           // 类型判断 + 向下转型
        ((Student) person).study();
    } else if (person instanceof Teacher) {
        ((Teacher) person).teach();
    }
}
```

细节：

1. `say()` 是父类和子类共有的（子类重写），直接调用即可，动态绑定会自动选择正确版本。
2. `study()`、`teach()` 是子类**特有方法**，编译类型 `Person` 看不到，必须先 `instanceof` 判断再向下转型。
3. 判断顺序要先子类后父类：如果先写 `person instanceof Person`，所有对象都会进入这个分支。

示例代码：`poly_/polyarr_/PloyArray.java`、`Person.java`、`Student.java`、`Teacher.java`

### 9.2 多态参数

**概念**：方法定义的形参类型为父类类型，实参类型允许为子类类型。

需求：`Employee`（name、salary，`getAnnual()` 返回年工资），`Worker`（`work()`）、`Manager`（bonus，`manage()`，年薪 = 父类年薪 + bonus）。

```java
public void showEmpAnnual(Employee e) {
    System.out.println(e.getAnnual());   // 动态绑定
}
public void testWork(Employee e) {
    if (e instanceof Worker) {
        ((Worker) e).work();             // 向下转型
    } else if (e instanceof Manager) {
        ((Manager) e).manage();
    } else {
        System.out.println("不做处理...");
    }
}
```

`Manager` 中重写 `getAnnual()`：`return super.getAnnual() + bonus;`。

示例代码：`poly_/polyparameter_/PloyParameter.java`、`Employee.java`、`Worker.java`、`Manager.java`

---

## 10. Object 类详解

`Object` 是类层次结构的根类，每个类都使用 `Object` 作为超类，所有对象（包括数组）都实现这个类的方法。

### 10.1 == 和 equals 的对比（高频面试题）

**`==` 是一个比较运算符**：

1. 既可以判断基本类型，又可以判断引用类型；
2. 判断**基本类型**时，判断的是**值是否相等**，如 `int 10 == double 10.0` 为 `true`；
3. 判断**引用类型**时，判断的是**地址是否相等，即是不是同一个对象**。

**`equals` 是 `Object` 类中的方法**：

1. **只能判断引用类型**；
2. `Object` 中默认判断的是**地址是否相等**（源码就是 `return (this == obj);`）；
3. 子类中往往重写该方法，用于判断**内容是否相等**，比如 `String`、`Integer`。

| 对比项 | `==` | `equals` |
| --- | --- | --- |
| 本质 | 比较运算符 | `Object` 的方法 |
| 基本类型 | 可以，比较值 | 不可以 |
| 引用类型 | 比较地址（是否同一对象） | 默认比较地址；`String`、`Integer` 等重写后比较内容 |

**源码分析**：

```java
// Object.equals：比较地址
public boolean equals(Object obj) { return (this == obj); }

// String.equals：重写后比较字符串内容
public boolean equals(Object anObject) {
    if (this == anObject) return true;               // 同一个对象
    if (anObject instanceof String) {                // 类型判断
        String anotherString = (String) anObject;    // 向下转型
        // 长度相同则逐个比较字符，全部相同返回 true
    }
    return false;                                    // 不是字符串直接 false
}

// Integer.equals：重写后比较值
public boolean equals(Object obj) {
    if (obj instanceof Integer) return value == ((Integer) obj).intValue();
    return false;
}
```

```java
Integer integer1 = new Integer(1000);
Integer integer2 = new Integer(1000);
integer1 == integer2;        // false，两个不同对象
integer1.equals(integer2);   // true，值相同

String str1 = new String("hspedu");
String str2 = new String("hspedu");
str1 == str2;                // false
str1.equals(str2);           // true
```

> IDEA 中光标放在方法上按 `ctrl + b` 可以查看 JDK 源码。

示例代码：`object_/Equals01.java`

### 10.2 如何重写 equals

需求：判断两个 `Person` 对象内容是否相等，如果各个属性值都一样则返回 `true`。

```java
public boolean equals(Object obj) {
    if (this == obj) {                 // 1. 同一个对象直接返回 true
        return true;
    }
    if (obj instanceof Person) {       // 2. 类型判断，是 Person 才比较
        Person p = (Person) obj;       // 3. 向下转型，才能拿到 obj 的各个属性
        return this.name.equals(p.name) && this.age == p.age && this.gender == p.gender;
    }
    return false;                      // 4. 不是 Person 直接 false
}
```

细节：

1. 形参必须是 `Object obj`，否则就成了重载而不是重写。
2. 字符串属性用 `equals` 比较，基本类型属性用 `==` 比较。
3. 也可以写成“过关斩将”的形式：`if (!(obj instanceof Doctor)) return false;` 先排除不合法情况（见作业 `Doctor`）。

**练习**（`EqualsExercise02`）：

```java
Person_ p1 = new Person_(); p1.name = "hspedu";
Person_ p2 = new Person_(); p2.name = "hspedu";
p1 == p2;                 // false
p1.name.equals(p2.name);  // true，String 的 equals 比较内容
p1.equals(p2);            // false，Person_ 没有重写 equals，用的是 Object 的（比地址）
s1.equals(s2);            // true（两个 new String("asdf")）
s1 == s2;                 // false
```

示例代码：`object_/EqualsExercise01.java`、`object_/EqualsExercise02.java`

### 10.3 hashCode 方法

返回该对象的哈希码值，支持此方法是为了提高哈希表（如 `HashMap`）的性能。要点：

1. 提高具有哈希结构的容器的效率；
2. 两个引用，如果**指向的是同一个对象，则哈希值肯定是一样的**；
3. 两个引用，如果**指向的是不同对象，则哈希值一般是不一样的**；
4. 哈希值主要根据地址号来的，**但不能完全将哈希值等价于地址**；
5. 后面在集合中，`hashCode` 如果需要的话也会重写。

```java
AA aa = new AA();
AA aa2 = new AA();
AA aa3 = aa;
// aa.hashCode() == aa3.hashCode()，与 aa2.hashCode() 一般不同
```

示例代码：`object_/HashCode_.java`

### 10.4 toString 方法

1. **默认返回**：`全类名 + @ + 哈希值的十六进制`：
   ```java
   public String toString() {
       return getClass().getName() + "@" + Integer.toHexString(hashCode());
   }
   ```
2. 子类往往重写 `toString`，用于返回对象的属性信息（IDEA：`alt + insert` → `toString`）。
3. **当直接输出一个对象时，`toString` 方法会被默认调用**：`System.out.println(monster);` 等价于 `System.out.println(monster.toString());`。

```java
@Override
public String toString() {
    return "Monster{" + "name='" + name + '\'' + ", job='" + job + '\'' + ", sal=" + sal + '}';
}
// 输出：Monster{name='小妖怪', job='巡山的', sal=1000.0}
```

示例代码：`object_/ToString_.java`

### 10.5 finalize 方法

1. 当对象被回收时，系统自动调用该对象的 `finalize` 方法。子类可以重写该方法，做一些**释放资源**的操作（如数据库连接、打开的文件）。
2. **什么时候被回收**：当某个对象没有任何引用时，JVM 就认为这个对象是一个垃圾对象，就会使用垃圾回收机制来销毁该对象，在销毁该对象前，会先调用 `finalize` 方法。
3. 垃圾回收机制的调用由系统决定（有自己的 GC 算法），也可以通过 `System.gc()` **主动触发**垃圾回收，但不保证一定立即执行。
4. 如果程序员不重写 `finalize`，就调用 `Object` 的 `finalize`（默认处理）。
5. 实际开发中几乎不会运用 `finalize`，更多是为了应付面试（该方法在 JDK 9 之后已被标记为过时 `@Deprecated`）。

```java
Car bmw = new Car("宝马");
bmw = null;     // 宝马对象没有引用了，成为垃圾
System.gc();    // 主动调用垃圾回收器
System.out.println("程序退出了....");
// 可能输出：程序退出了.... / 我们销毁 汽车宝马 / 释放了某些资源...（顺序不保证，gc 不一定立即执行）
```

示例代码：`object_/Finalize_.java`

---

## 11. 断点调试 Debug

### 11.1 为什么需要断点调试

1. 在开发中查找错误时，可以用断点调试**一步一步地看源码执行的过程**，从而发现错误所在。
2. **重要提示：在断点调试过程中，是运行状态，是以对象的运行类型来执行的**（可以借此观察动态绑定）。

### 11.2 基本概念

断点调试是指在程序的某一行设置一个断点，调试时程序运行到这一行就会停住，然后可以一步一步往下调试，调试过程中可以看各个变量当前的值；出错的话，调试到出错的代码行即显示错误，停下。断点调试也能帮助我们最终理解和阅读 Java 源码（如 `Arrays.sort`）。

### 11.3 常用快捷键（IDEA）

| 快捷键 | 作用 |
| --- | --- |
| `F7` | 跳入（Step Into）：进入方法内部 |
| `F8` | 跳过（Step Over）：逐行执行，不进入方法 |
| `shift + F8` | 跳出（Step Out）：跳出当前方法 |
| `F9` | resume，执行到下一个断点 |

> 如果 `F7` 无法进入 JDK 源码方法，可以用 `alt + shift + F7` 强制进入，或在 IDEA 的 Debugger 设置中取消对 `java.*` 等包的“不进入”配置。

### 11.4 课堂演示

1. **逐行执行**（`Debug01`）：观察 `for` 循环中 `i`、`sum` 的变化（顺便可以发现源码里第二行打印的是 `"sum=" + i`，这类笔误正是调试能发现的问题）。
2. **数组越界**（`Debug02`）：`for (int i = 0; i <= arr.length; i++)` 循环到 `i == 3` 时抛出 `ArrayIndexOutOfBoundsException`，调试时会停在出错行。
3. **追踪源码**（`Debug03`）：在 `Arrays.sort(arr)` 处 `F7` 跳入，查看 JDK 排序的底层实现，`shift + F8` 跳出。
4. **执行到下一个断点**（`Debug04`）：`F9` 直接跳到下一个断点；调试过程中还可以**动态地添加断点**。
5. **调试对象创建过程**（`DebugExercise`），对象创建流程：
   1. 加载 `Person` 类信息（只加载一次）；
   2. 初始化：① 默认初始化 → ② 显式初始化 → ③ 构造器初始化；
   3. 返回对象的地址给引用 `jack`。

调试 `new Person("jack", 20)` 时 `F7` 可以看到进入构造器；`System.out.println(jack)` 跳入后可以看到最终调用了重写的 `toString()`（动态绑定）。

示例代码：`debug_/Debug01.java` ~ `Debug04.java`、`debug_/DebugExercise.java`

---

## 12. 项目一：零钱通

### 12.1 需求

基于文本界面的“零钱通”，实现：

1. 显示菜单并可以选择（1 零钱通明细 / 2 收益入账 / 3 消费 / 4 退出）；
2. 零钱通明细：显示所有收入、消费记录；
3. 收益入账：输入金额，余额增加，记录时间；
4. 消费：输入金额和消费说明，余额减少，记录时间；
5. 退出时提示“你确定要退出吗? y/n”，**必须输入 y 或 n**，否则循环输入；
6. 收益入账和消费时判断金额是否合理并给出提示。

### 12.2 设计思路（面向过程版 `SmallChangeSys`）

**化繁为简**：先完成菜单，再一个功能一个功能地加，“完成功能驱动程序员增加新的变化和代码”。

1. **菜单**：`do-while` + `boolean loop` 控制循环，`switch (key)` 处理选择（`key` 为 `String`，用 `scanner.next()` 读取）。
2. **明细的保存**：老韩给出三种方案——(1) 保存到数组，(2) 使用对象，(3) 简单的用 **String 拼接**。项目采用字符串拼接：
   ```java
   String details = "-----------------零钱通明细------------------";
   details += "\n收益入账\t+" + money + "\t" + sdf.format(date) + "\t" + balance;
   ```
3. **日期处理**：
   ```java
   Date date = new Date();  // java.util.Date，当前日期
   SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm"); // 格式化
   sdf.format(date);        // 如 2021-08-01 10:20
   ```
4. **金额校验——“过关斩将”的编程思想**：**先找出不正确的金额条件，给出提示后直接 `break`（OOP 版用 `return`）**，剩下的就是正确情况，避免层层嵌套的 if：
   ```java
   if (money <= 0 || money > balance) {
       System.out.println("你的消费金额 应该在 0-" + balance);
       break;
   }
   balance -= money;   // 正确情况
   ```
5. **退出确认**：
   1. 定义变量 `choice` 接收用户输入；
   2. 使用 `while (true) + break` 处理，只有输入 `y` 或 `n` 才跳出；
   3. 退出 `while` 后再判断 `choice` 是 `y` 还是 `n`，决定是否把 `loop` 置为 `false`；
   4. 建议**一段代码完成一个小功能，尽量不要混在一起**。
   ```java
   String choice = "";
   while (true) {
       System.out.println("你确定要退出吗? y/n");
       choice = scanner.next();
       if ("y".equals(choice) || "n".equals(choice)) break;
   }
   if (choice.equals("y")) loop = false;
   ```
   > 小技巧：`"y".equals(choice)` 把常量写在前面，可以避免 `choice` 为 `null` 时的空指针。

### 12.3 OOP 重构版

- `SmallChangeSysOOP`：把原来 `main` 中的局部变量变成**类的属性**，每个功能对应一个方法：`mainMenu()`、`detail()`、`income()`、`pay()`、`exit()`；方法中校验失败用 `return` 退出方法。
- `SmallChangeSysApp`：程序入口，只需 `new SmallChangeSysOOP().mainMenu();`。
- 好处：功能拆分清晰、便于维护扩展，也体现了**封装**思想。

示例代码：`smallchange/SmallChangeSys.java`、`smallchange/oop/SmallChangeSysOOP.java`、`smallchange/oop/SmallChangeSysApp.java`

---

## 13. 项目二：房屋出租系统

基于文本界面的房屋出租软件，实现房屋信息的**新增、查找、删除、修改、列表、退出**。采用分层设计：

| 层 | 类 | 职责 |
| --- | --- | --- |
| 入口 | `HouseRentApp` | `new HouseView().mainMenu()` |
| 界面层 | `view/HouseView` | 显示菜单、接收输入、调用 service |
| 业务层 | `service/HouseService` | 用 `House[]` 保存数据，完成增删改查 |
| 数据层 | `domain/House` | 一个 `House` 对象表示一条房屋信息 |
| 工具类 | `utils/Utility` | 封装各种键盘输入与校验（静态方法） |

本项目代码与 `chapter09/houserent` 完全相同，**各功能的详细实现思路（编号自增、删除时元素前移、修改时回车不改、确认退出、Utility 要点等）见 [第 9 章笔记](../chapter09/README.md)**。

示例代码：`houserent/` 目录

---

## 14. 课后作业

| 作业 | 题目要求 | 关键实现思路 / 考点 |
| --- | --- | --- |
| Homework01 | 定义 `Person{name, age, job}`，初始化 3 个对象的数组，按 age 从大到小排序（冒泡） | 对象数组 + 冒泡排序，交换的是**对象引用**（`Person tmp`）；重写 `toString` 方便输出。注意：源码条件 `persons[j].getAge() > persons[j+1].getAge()` 实际是**从小到大**，要从大到小应改为 `<`；按名字长度排序只需改比较条件 |
| Homework03 | 教师类 `Teacher`（name、age、post 职称、salary、grade 工资级别），`introduce()` 输出信息；子类 `Professor` | `Professor` 构造器 `super(...)` 全部交给父类；重写 `introduce()` 先打印“这是教授的信息”再 `super.introduce()` |
| Homework04 | `Employee`（name、daySal 日工资、workDays、grade 等级），`printSal()`；经理 `Manager` 有奖金 bonus，普通员工 `Worker` | 经理工资 = bonus + 日工资 × 天数 × 等级；**奖金创建时不确定，不放进构造器，通过 `setBonus` 设置**；`Worker` 重写时先打印“普通员工 ”再 `super.printSal()` 复用 |
| Homework05 | `Employee`（name、sal、salMonth 带薪月份默认 12）打印全年工资；子类工人、农民、教师（课时费 classDays × classSal）、科学家（年终奖 bonus） | 带薪月份做成属性可 `setSalMonth(15)` 灵活修改；工人/农民直接 `super.printSal()`；教师、科学家的计算方式不同，**不能用 `super.printSal()`**，而是用 getter 重新计算 |
| Homework07 | 阅读程序写输出（`Test`/`Demo` 父子类同名属性 `name`） | 见下方分析 |
| Homework08 | `BankAccount`（存款 `deposit`、取款 `withdraw`）；`CheckingAccount` 每次存取收 1 元手续费；`SavingsAccount` 每月有利息（`earnMonthlyInterest`），每月 3 次免手续费，调用利息方法时重置计数 | `CheckingAccount`：`super.deposit(amount - 1)`、`super.withdraw(amount + 1)`，**巧用父类方法**；`SavingsAccount`：属性 `count = 3`、`rate = 0.01`，存取时 `count > 0` 免费否则多扣 1 元，每次 `count--`；`earnMonthlyInterest()` 中 `count = 3` 并 `super.deposit(getBalance() * rate)`（用 super 调用，利息不计入次数也不扣手续费） |
| Homework09 | `Point`（x、y）与子类 `LabeledPoint`（label），`new LabeledPoint("Black", 1929, 230.07)` | 子类构造器 `super(x, y)` 再初始化 label |
| Homework10 | `Doctor`（name、age、job、gender、sal），重写 `equals` 判断属性是否全部相同 | `this == obj` → `!(obj instanceof Doctor)` 返回 false（过关斩将）→ 向下转型逐个比较。注意：测试中两个对象 age 分别为 20、21，实际输出为 **false**（源码注释写的 T 不对） |
| Homework13 | 抽取父类 `Person`（name、gender、age，`play()`、`basicInfo()`），`Student`（stu_id，`study()`，爱玩足球）、`Teacher`（work_age，`teach()`，爱玩象棋）；多态数组存 2 学生 2 老师按年龄从高到低排序；定义 `test(Person p)` 调用 study/teach | 父类 `play()` 返回 `name + "爱玩"`，子类重写为 `super.play() + "足球"`；`printInfo()` 组合 `super.basicInfo()` + 特有信息 + `study()` + `play()`；`bubbleSort(Person[])` 条件 `getAge() < 下一个` 实现降序；`test` 中 `instanceof` + 向下转型 |
| Homework15 | `AAA obj = new BBB(); ... obj = new CCC(); obj = b1;` 输出运行类型 | `obj.getClass()` 返回**运行类型**：依次为 `BBB`、`CCC`、`BBB`，说明运行类型可变而编译类型 `AAA` 不变 |

**Homework07 分析**：

```java
class Test { String name = "Rose";
    Test() { System.out.println("Test"); }
    Test(String name) { this.name = name; }        // 修改的是 Test 自己的 name
}
class Demo extends Test { String name = "Jack";
    Demo() { super(); System.out.println("Demo"); }
    Demo(String s) { super(s); }
    public void test() { System.out.println(super.name); System.out.println(this.name); }
}
new Demo().test();        // Test → Demo → Rose → Jack
new Demo("john").test();  // john → Jack
```

`new Demo("john")` 调用 `super("john")`，在 `Test` 构造器中 `this.name = name` 改的是 **Test 类中声明的 name**（属性无多态，哪里声明哪里使用），所以 `super.name` 变成 john，而 `Demo` 的 name 仍是 Jack。

**Homework08 余额推演**（`SavingsAccount(1000)`）：存 100 ×3 → 1300（免费，count 变为 0）；再存 100 → 1399（扣 1 元）；`earnMonthlyInterest()` → count 重置为 3，余额 1399 + 13.99 = 1412.99；取 100 ×3 免费 → 1112.99；再存 100 → 1211.99。

示例代码：`homework/` 目录（`homework5/`、`homework13/` 为子包）

---

## 15. 本章重点回顾

- [ ] 包的三大作用、命名规则与规范；`package` 只能一句且在最上面，`import` 可多句；同名类用全类名区分；`java.lang` 默认引入。
- [ ] 四种访问修饰符的访问范围表；只有 `public` 和默认可以修饰类。
- [ ] 封装三步：属性 `private` + 公共 setter（校验）+ 公共 getter（权限）；构造器中调用 setter 保证校验不被绕过。
- [ ] 继承解决代码复用，满足 is-a；子类继承所有成员，但私有成员需通过父类公共方法访问。
- [ ] 子类构造器默认第一行隐含 `super()`；父类无无参构造器时必须显式 `super(参数)`；`super()` 与 `this()` 都必须在第一行，不能共存；构造器调用一直追溯到 `Object`；Java 单继承。
- [ ] 继承的内存本质：子类对象中保存了各级父类的属性；属性/方法查找从本类逐级向上，**找到但不能访问就报错**。
- [ ] `super` 访问父类属性/方法/构造器，`super.xxx` 直接从父类开始找，多级同名就近原则；`this` 与 `super` 对比表。
- [ ] 方法重写三条件：方法名和形参相同、返回类型相同或为子类、不能缩小访问权限；重载 vs 重写对比表。
- [ ] 多态前提是继承；对象多态四句话（编译类型看左边、运行类型看右边，运行类型可变）。
- [ ] 向上转型：能调用哪些成员由编译类型决定，运行效果看运行类型；向下转型：只能强转引用，引用必须指向目标类型对象，否则 `ClassCastException`。
- [ ] 属性没有多态，属性值看编译类型；`instanceof` 判断的是运行类型。
- [ ] **动态绑定**：调用方法与运行类型绑定；访问属性没有动态绑定，哪里声明哪里使用（`DynamicBinding` 的 30 / 20）。
- [ ] 多态数组、多态参数：共有方法直接调用（动态绑定），特有方法用 `instanceof` + 向下转型。
- [ ] `==` vs `equals`；`Object.equals` 比地址，`String`/`Integer` 重写后比内容；手写 `equals` 的四步模板。
- [ ] `hashCode` 五点结论；`toString` 默认“全类名@十六进制哈希值”，直接输出对象会调用 `toString`；`finalize` 在对象被回收前调用，`System.gc()` 主动触发。
- [ ] Debug 快捷键 F7 / F8 / shift+F8 / F9；调试时按运行类型执行；对象创建流程：加载类 → 默认初始化 → 显式初始化 → 构造器初始化 → 返回地址。
- [ ] 零钱通：化繁为简、字符串拼接明细、`Date` + `SimpleDateFormat`、“过关斩将”式校验、`while(true)+break` 确认退出、OOP 重构。
- [ ] 房屋出租系统：view / service / domain / utils 分层（详见第 9 章笔记）。
