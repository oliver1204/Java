# 第 10 章 面向对象编程（高级）学习笔记

本章是面向对象的高级部分，前面学过的封装、继承、多态是基础，本章接着讲：

1. 类变量和类方法（`static`）
2. 理解 `main` 方法
3. 代码块，以及类加载和对象创建时的执行顺序
4. 单例设计模式（饿汉式 / 懒汉式）
5. `final` 关键字
6. 抽象类与模板设计模式
7. 接口
8. 内部类（局部内部类、匿名内部类、成员内部类、静态内部类）

---

## 一、类变量（静态变量）

### 1.1 为什么需要类变量

问题：统计一共有多少小孩加入了游戏。

- 在 `main` 里定义局部变量 `int count` 来统计：`count` 和对象没有关系，访问也麻烦，不符合 OOP。
- 给 `Child` 加一个普通属性 `count`：每个对象各有一份，没法统计总数。
- **解决办法**：把 `count` 定义成**类变量**，它被这个类的**所有对象共享**。

```java
class Child {
    private String name;
    // 类变量（静态变量），被 Child 类的所有对象共享
    public static int count = 0;
    public Child(String name) { this.name = name; }
    public void join() { System.out.println(name + " 加入了游戏.."); }
}

Child child1 = new Child("白骨精"); child1.join(); child1.count++;
Child child2 = new Child("狐狸精"); child2.join(); child2.count++;
Child child3 = new Child("老鼠精"); child3.join(); child3.count++;

System.out.println("共有" + Child.count + " 小孩加入了游戏...");   // 3
System.out.println("child1.count=" + child1.count);              // 3
System.out.println("child2.count=" + child2.count);              // 3
System.out.println("child3.count=" + child3.count);              // 3
```

三个对象访问到的是**同一个** `count`，所以都输出 3。

示例代码：`static_/ChildGame.java`

### 1.2 什么是类变量

类变量也叫**静态变量 / 静态属性**，是这个类的所有对象共享的变量。任何一个对象去访问它，拿到的都是同一个值；任何一个对象去修改它，改的也是同一个变量。

### 1.3 定义和访问语法

```java
// 定义（推荐写法：访问修饰符在前）
访问修饰符 static 数据类型 变量名;
static 访问修饰符 数据类型 变量名;   // 也可以

// 访问
类名.类变量名        // 推荐
对象名.类变量名      // 也可以，但不推荐
```

```java
class A {
    public static String name = "韩顺平教育";  // 类变量
    private int num = 10;                     // 普通属性/实例变量
}

System.out.println(A.name);     // 不创建对象也能访问
A a = new A();
System.out.println(a.name);     // 通过对象也能访问
```

示例代码：`static_/VisitStatic.java`

### 1.4 类变量的内存布局

- 类变量**随着类的加载而创建**，所以没有创建对象也能通过 `类名.类变量名` 访问。
- 不同 JDK 版本类变量存放位置不同（以 HotSpot 为例）：JDK 6 及以前放在方法区（永久代）；**JDK 7 起**存放在**堆**中这个类对应的 `Class` 对象里（课程中常说“JDK 8 以后在堆中”，JDK 8 的变化是用元空间取代了永久代）。详见文末面试重点 Q3。
- 无论放在哪里，结论都一样：**① 被同一个类的所有对象共享；② 在类加载时就生成了。**

### 1.5 使用细节

1. **什么时候用类变量**：需要让某个类的所有对象共享一个变量时。例如统计学生共交了多少学费 `Student.fee`。
2. **类变量和实例变量的区别**：类变量被所有对象共享；实例变量是每个对象独享的。
3. 加了 `static` 的叫类变量或静态变量，没加的叫实例变量 / 普通变量 / 非静态变量。
4. 推荐用 `类名.类变量名` 访问（也可以用 `对象名.类变量名`），但必须满足**访问修饰符的权限**，比如 `private static` 的变量在类外面就访问不到。
5. 实例变量**不能**通过 `类名.变量名` 访问。
6. 类变量在类加载时就初始化了，即使没有创建对象，只要类加载了就能使用。
7. 类变量的生命周期随类的加载开始，随类的消亡而销毁。

```java
class B {
    public int n1 = 100;
    public static int n2 = 200;
}
// System.out.println(B.n1);  // 错误：实例变量不能用类名访问
System.out.println(B.n2);     // 200
```

示例代码：`static_/StaticDetail.java`

### 1.6 练习题

```java
class Test {
    static int count = 9;
    public void count() {
        System.out.println("count=" + (count++));
    }
    public static void main(String args[]) {
        new Test().count();              // count=9   （先输出再自增，count 变成 10）
        new Test().count();              // count=10  （count 变成 11）
        System.out.println(Test.count);  // 11
    }
}
```

两个不同的 `Test` 对象操作的是同一个 `count`。

示例代码：`static_/StaticExercise01.java`

---

## 二、类方法（静态方法）

### 2.1 语法

```java
访问修饰符 static 返回类型 方法名() { }   // 推荐
static 访问修饰符 返回类型 方法名() { }

// 调用（满足访问修饰符权限）
类名.类方法名();     // 推荐
对象名.类方法名();
```

```java
class Stu {
    private String name;
    private static double fee = 0;   // 静态变量，累计学费
    public static void payFee(double fee) {
        Stu.fee += fee;              // 形参和静态变量重名，用 类名.变量 区分
    }
    public static void showFee() {
        System.out.println("总学费有:" + Stu.fee);
    }
}

Stu.payFee(100);
Stu.payFee(200);
Stu.showFee();   // 总学费有:300.0
```

示例代码：`static_/StaticMethod.java`

### 2.2 使用场景

当方法**不涉及任何和对象相关的成员**时，可以设计成静态方法，这样不创建对象就能调用，提高开发效率。典型的就是**工具类**：

```java
Math.sqrt(9);   // JDK 的 Math 类方法都是 static 的
// Arrays.sort()、Collections 中的方法也都是 static 的

class MyTools {
    public static double calSum(double n1, double n2) {
        return n1 + n2;
    }
}
MyTools.calSum(10, 30);
```

### 2.3 使用细节（重点）

1. 类方法和普通方法都随类的加载而加载，方法的结构信息存放在方法区。类方法中**没有 `this` 参数**；普通方法中隐含 `this` 参数。
2. 类方法可以通过类名调用，也可以通过对象名调用。
3. 普通方法和对象有关，必须通过对象名调用，**不能**通过类名调用，例如 `D.say()` 是错误的，要写 `new D().say()`。
4. 类方法中**不允许使用和对象有关的关键字**，比如 `this` 和 `super`。普通方法可以使用。
5. **类方法只能访问静态成员**（静态变量和静态方法）。
6. **普通方法既可以访问静态成员，也可以访问非静态成员。**

口诀：**静态方法只能访问静态成员；非静态方法可以访问所有成员。**（前提都是遵守访问权限）

```java
class D {
    private int n1 = 100;
    private static int n2 = 200;
    public void say() { }

    public static void hi() {
        // System.out.println(this.n1);  // 错误：静态方法不能用 this
    }
    public static void hello() {
        System.out.println(n2);          // OK
        System.out.println(D.n2);        // OK
        hi();                            // OK，调用静态方法
        // say();                        // 错误：不能直接访问非静态方法
    }
    public void ok() {
        System.out.println(n1);          // 非静态成员 OK
        say();
        System.out.println(n2);          // 静态成员也 OK
        hello();
    }
}
```

示例代码：`static_/StaticMethodDetail.java`

### 2.4 练习题

**题 1**：下面的代码有什么问题？

```java
class Person {
    private int id;
    private static int total = 0;
    public static int getTotalPerson() {
        // id++;   // 错误：静态方法不能访问非静态属性 id
        return total;
    }
    public Person() {
        total++;
        id = total;
    }
}
// 去掉 id++ 后：
System.out.println("Number of total is " + Person.getTotalPerson()); // 0
Person p1 = new Person();
System.out.println("Number of total is " + Person.getTotalPerson()); // 1
```

示例代码：`static_/StaticExercise02.java`

**题 2**：

```java
class Person {
    private int id;
    private static int total = 0;
    public static void setTotalPerson(int total) {
        // this.total = total;   // 错误：static 方法中不能使用 this
        Person.total = total;    // 正确写法
    }
    public Person() {
        total++;
        id = total;
    }
}
Person.setTotalPerson(3);
new Person();   // total 变成 4
```

示例代码：`static_/StaticExercise03.java`

### 2.5 类变量/类方法 vs 实例变量/实例方法

| 对比项 | 类变量 / 类方法（static） | 实例变量 / 实例方法 |
| --- | --- | --- |
| 归属 | 属于类，所有对象共享 | 属于对象，每个对象一份 |
| 创建时机 | 类加载时 | 创建对象时 |
| 访问方式 | `类名.xxx`（推荐）或 `对象名.xxx` | 只能 `对象名.xxx` |
| 能否使用 `this` / `super` | 不能 | 能 |
| 能访问的成员 | 只能访问静态成员 | 静态、非静态都能访问 |

---

## 三、理解 main 方法

### 3.1 `public static void main(String[] args)` 逐个解读

1. `main` 方法是由 **Java 虚拟机调用**的。
2. JVM 需要调用类的 `main` 方法，而 JVM 和这个类不在一起，所以 `main` 的访问权限必须是 **`public`**。
3. JVM 执行 `main` 时**不需要创建对象**，所以 `main` 必须是 **`static`** 的。
4. `main` 方法接收一个 `String` 类型的数组参数 `args`，数组中保存的是执行 `java` 命令时传给所运行的类的参数。
5. 传参方式：`java 执行的程序 参数1 参数2 参数3`

```java
public class Main02 {
    public static void main(String[] args) {
        for (int i = 0; i < args.length; i++) {
            System.out.println("args[" + i + "] = " + args[i]);
        }
    }
}
```

```
> java Main02 tom jack smith
args[0] = tom
args[1] = jack
args[2] = smith
```

在 IDEA 中：Run → Edit Configurations → Program arguments 中填写参数，用空格隔开。

示例代码：`main_/Main02.java`

### 3.2 特别提示

1. `main` 是静态方法，所以它可以**直接调用本类的静态成员**（静态属性和静态方法）。
2. 但**不能直接访问本类的非静态成员**，必须先创建一个本类的对象，再通过这个对象去访问。

```java
public class Main01 {
    private static String name = "韩顺平教育";
    private int n1 = 10000;
    public static void hi() { System.out.println("Main01的 hi方法"); }
    public void cry() { System.out.println("Main01的 cry方法"); }

    public static void main(String[] args) {
        System.out.println("name=" + name);  // OK，静态成员
        hi();                                 // OK
        // System.out.println(n1);           // 错误
        // cry();                            // 错误
        Main01 main01 = new Main01();         // 先创建对象
        System.out.println(main01.n1);        // OK
        main01.cry();                         // OK
    }
}
```

示例代码：`main_/Main01.java`

---

## 四、代码块

### 4.1 基本介绍

代码块又叫**初始化块**，属于类的成员（是类的一部分），类似于方法，把逻辑语句用 `{}` 包起来。

和方法不同：**没有方法名、没有返回值、没有参数，只有方法体**，而且不能通过对象或类显式调用，而是在**加载类时**或**创建对象时**隐式调用。

### 4.2 语法

```java
[修饰符] {
    代码
};
```

1. 修饰符可选，要写的话**只能写 `static`**。
2. 用 `static` 修饰的叫**静态代码块**，没有 `static` 的叫**普通代码块 / 非静态代码块**。
3. 里面可以写任何逻辑语句（输入、输出、方法调用、循环、判断等）。
4. 末尾的 `;` 可写可不写。

### 4.3 代码块的好处

- 相当于**另一种形式的构造器**（对构造器的补充），可以做初始化操作。
- 场景：多个构造器中有重复的语句，可以抽取到代码块中，提高代码复用性。**不管调用哪个构造器创建对象，都会先调用代码块的内容。**

```java
class Movie {
    private String name;
    private double price;
    private String director;
    {
        System.out.println("电影屏幕打开...");
        System.out.println("广告开始...");
        System.out.println("电影正是开始...");
    }
    public Movie(String name) {
        System.out.println("Movie(String name) 被调用...");
        this.name = name;
    }
    public Movie(String name, double price, String director) {
        System.out.println("Movie(String name, double price, String director) 被调用...");
        this.name = name; this.price = price; this.director = director;
    }
}

new Movie("你好，李焕英");
```

输出（代码块的调用优先于构造器体）：

```
电影屏幕打开...
广告开始...
电影正是开始...
Movie(String name) 被调用...
```

示例代码：`codeblock_/CodeBlock01.java`

### 4.4 代码块使用细节（重点）

**细节 1：静态代码块随类的加载而执行，并且只执行一次；普通代码块每创建一个对象就执行一次。**

**细节 2：类什么时候被加载（重要）**

1. 创建对象实例时（`new`）。
2. 创建子类对象实例时，父类也会被加载；而且**父类先加载，子类后加载**。
3. 使用类的静态成员时（静态属性、静态方法）。

**细节 3：普通代码块在创建对象时被隐式调用，创建一次调用一次。如果只是使用类的静态成员，普通代码块不会执行。**

可以简单理解：**普通代码块是构造器的补充**，有构造器被调用（创建对象）时才执行。

```java
class DD {
    public static int n1 = 8888;
    static { System.out.println("DD 的静态代码1被执行..."); }
    { System.out.println("DD 的普通代码块..."); }
}

System.out.println(DD.n1);
// 输出：
// DD 的静态代码1被执行...     （使用静态成员 -> 类加载 -> 静态代码块执行）
// 8888                        （没有创建对象，普通代码块不执行）

// 若改为 new DD(); new DD();
// DD 的静态代码1被执行...     （只执行一次）
// DD 的普通代码块...
// DD 的普通代码块...          （每 new 一次执行一次）
```

```java
class Animal { static { System.out.println("Animal 的静态代码1被执行..."); } }
class Cat extends Animal {
    public static int n1 = 999;
    static { System.out.println("Cat 的静态代码1被执行..."); }
}
System.out.println(Cat.n1);
// Animal 的静态代码1被执行...   （加载子类前先加载父类）
// Cat 的静态代码1被执行...
// 999
```

示例代码：`codeblock_/CodeBlockDetail01.java`

### 4.5 创建一个对象时，一个类内部的调用顺序（重点、难点）

1. **调用静态代码块和静态属性初始化**。二者优先级一样，如果有多个，按**定义的顺序**执行。
2. **调用普通代码块和普通属性初始化**。二者优先级一样，有多个时按**定义的顺序**执行。
3. **调用构造器**（的方法体）。

```java
class A {
    { System.out.println("A 普通代码块01"); }
    private int n2 = getN2();                 // 普通属性初始化

    static { System.out.println("A 静态代码块01"); }
    private static int n1 = getN1();          // 静态属性初始化

    public static int getN1() { System.out.println("getN1被调用..."); return 100; }
    public int getN2() { System.out.println("getN2被调用..."); return 200; }
    public A() { System.out.println("A() 构造器被调用"); }
}
new A();
```

输出：

```
A 静态代码块01     <- 静态部分，静态代码块定义在前
getN1被调用...     <- 静态属性初始化定义在后
A 普通代码块01     <- 普通部分，普通代码块定义在前
getN2被调用...
A() 构造器被调用   <- 最后才是构造器
```

示例代码：`codeblock_/CodeBlockDetail02.java`

### 4.6 构造器的隐含内容

构造器的最前面其实隐含了 **`super()`** 和 **调用本类普通代码块（及普通属性初始化）**。静态相关的代码块和属性初始化在类加载时就执行完了，所以总是先于普通代码块和构造器执行。

```java
class A {
    public A() {
        // (1) super();            隐含
        // (2) 调用本类的普通代码块和普通属性初始化   隐含
        System.out.println("ok");
    }
}
```

```java
class AAA {
    { System.out.println("AAA的普通代码块"); }
    public AAA() { System.out.println("AAA() 构造器被调用...."); }
}
class BBB extends AAA {
    { System.out.println("BBB的普通代码块..."); }
    public BBB() { System.out.println("BBB() 构造器被调用...."); }
}
new BBB();
```

输出：

```
AAA的普通代码块
AAA() 构造器被调用....
BBB的普通代码块...
BBB() 构造器被调用....
```

执行流程：进入 `BBB()` → 先执行隐含的 `super()` 进入 `AAA()` → `AAA()` 里先 `super()`（Object），再执行 AAA 的普通代码块，再执行 AAA 构造器体 → 回到 `BBB()`，执行 BBB 的普通代码块 → 执行 BBB 构造器体。

示例代码：`codeblock_/CodeBlockDetail03.java`

### 4.7 有继承关系时的完整调用顺序（面试题）

创建子类对象时，静态代码块、静态属性初始化、普通代码块、普通属性初始化、构造器的调用顺序：

| 顺序 | 内容 | 所处阶段 |
| --- | --- | --- |
| 1 | 父类的静态代码块和静态属性（优先级一样，按定义顺序） | 类加载 |
| 2 | 子类的静态代码块和静态属性（优先级一样，按定义顺序） | 类加载 |
| 3 | 父类的普通代码块和普通属性初始化（优先级一样，按定义顺序） | 创建对象 |
| 4 | 父类的构造器 | 创建对象 |
| 5 | 子类的普通代码块和普通属性初始化（优先级一样，按定义顺序） | 创建对象 |
| 6 | 子类的构造器 | 创建对象 |

分析方法：**(1) 先进行类加载**：先加载父类，再加载子类（静态部分在这时执行）；**(2) 再创建对象**：从子类构造器开始，执行隐含的 `super()` 回到父类，父类处理完普通部分和构造器体后，再回来处理子类的普通部分和构造器体。

```java
class A02 {
    private static int n1 = getVal01();
    static { System.out.println("A02的一个静态代码块.."); }
    { System.out.println("A02的第一个普通代码块.."); }
    public int n3 = getVal02();
    public static int getVal01() { System.out.println("getVal01"); return 10; }
    public int getVal02() { System.out.println("getVal02"); return 10; }
    public A02() { System.out.println("A02的构造器"); }
}
class B02 extends A02 {
    private static int n3 = getVal03();
    static { System.out.println("B02的一个静态代码块.."); }
    public int n5 = getVal04();
    { System.out.println("B02的第一个普通代码块.."); }
    public static int getVal03() { System.out.println("getVal03"); return 10; }
    public int getVal04() { System.out.println("getVal04"); return 10; }
    public B02() { System.out.println("B02的构造器"); }
}
new B02();
```

输出：

```
getVal01                  (1) 父类静态属性
A02的一个静态代码块..      (2) 父类静态代码块
getVal03                  (3) 子类静态属性
B02的一个静态代码块..      (4) 子类静态代码块
A02的第一个普通代码块..    (5) 父类普通代码块
getVal02                  (6) 父类普通属性
A02的构造器               (7) 父类构造器
getVal04                  (8) 子类普通属性
B02的第一个普通代码块..    (9) 子类普通代码块
B02的构造器               (10) 子类构造器
```

示例代码：`codeblock_/CodeBlockDetail04.java`

### 4.8 静态代码块只能调用静态成员

**静态代码块只能直接调用静态成员（静态属性和静态方法）；普通代码块可以调用任意成员。**（和静态方法 / 普通方法的规则一致）

```java
class C02 {
    private int n1 = 100;
    private static int n2 = 200;
    private void m1() { }
    private static void m2() { }
    static {
        // System.out.println(n1);  // 错误
        System.out.println(n2);     // OK
        // m1();                    // 错误
        m2();                       // OK
    }
    {
        System.out.println(n1); System.out.println(n2);  // 都 OK
        m1(); m2();
    }
}
```

### 4.9 练习题

**题 1**：输出什么？

```java
class Person {
    public static int total;
    static {
        total = 100;
        System.out.println("in static block!");
    }
}
System.out.println("total = " + Person.total);
System.out.println("total = " + Person.total);
```

```
in static block!     <- 第一次使用静态成员时类加载，静态代码块只执行一次
total = 100
total = 100
```

示例代码：`codeblock_/CodeBlockExercise01.java`

**题 2**：输出什么？

```java
class Sample {
    Sample(String s) { System.out.println(s); }
    Sample() { System.out.println("Sample默认构造函数被调用"); }
}
class Test {
    Sample sam1 = new Sample("sam1成员初始化");
    static Sample sam = new Sample("静态成员sam初始化 ");
    static {
        System.out.println("static块执行");
        if (sam == null) System.out.println("sam is null");
    }
    Test() { System.out.println("Test默认构造函数被调用"); }
    public static void main(String str[]) {
        Test a = new Test();
    }
}
```

```
静态成员sam初始化       <- 静态属性初始化（定义在静态块前面）
static块执行           <- 静态代码块；此时 sam 已经赋值，不为 null，不输出 "sam is null"
sam1成员初始化          <- 普通属性初始化
Test默认构造函数被调用   <- 构造器
```

示例代码：`codeblock_/CodeBlockExercise02.java`

---

## 五、单例设计模式

### 5.1 什么是设计模式

设计模式是在大量实践中总结和理论化之后优选的代码结构、编程风格以及解决问题的思考方式。就像经典棋谱，不同的棋局用不同的棋谱，免去我们自己再思考和摸索。

### 5.2 什么是单例模式

所谓类的单例设计模式，就是采取一定的方法保证在整个软件系统中，**某个类只能存在一个对象实例**，并且该类只提供一个取得其对象实例的方法。

单例模式有两种方式：**饿汉式**和**懒汉式**。

### 5.3 饿汉式

步骤：

1. **构造器私有化** → 防止外部直接 `new`。
2. **在类的内部直接创建对象**（该对象是 `static` 的）。
3. **提供一个公共的 `static` 方法**，返回该对象。

```java
class GirlFriend {
    private String name;
    // 为了能在静态方法中返回 gf 对象，需要用 static 修饰
    private static GirlFriend gf = new GirlFriend("小红红");

    private GirlFriend(String name) {
        System.out.println("构造器被调用.");
        this.name = name;
    }
    public static GirlFriend getInstance() {
        return gf;
    }
}

GirlFriend instance = GirlFriend.getInstance();
GirlFriend instance2 = GirlFriend.getInstance();
System.out.println(instance == instance2);   // true
```

为什么叫“饿汉式”：**只要类加载了，对象就已经创建好了**，即使还没有用到这个对象（例如只是访问了这个类的另一个静态变量，也会导致类加载从而创建对象）。对象通常是重量级的，饿汉式可能造成**创建了对象但没有使用，浪费资源**。

示例代码：`single_/SingleTon01.java`

### 5.4 懒汉式

步骤：

1. 构造器私有化。
2. 定义一个 `static` 静态属性对象，**但不直接创建**（默认 `null`）。
3. 提供一个 `public static` 方法返回对象。
4. 只有当用户调用 `getInstance` 时才创建对象，之后再调用时返回上次创建的对象，从而保证单例。

```java
class Cat {
    private String name;
    public static int n1 = 999;
    private static Cat cat;          // 默认是 null

    private Cat(String name) {
        System.out.println("构造器调用...");
        this.name = name;
    }
    public static Cat getInstance() {
        if (cat == null) {           // 还没有创建 cat 对象
            cat = new Cat("小可爱");
        }
        return cat;
    }
}

System.out.println(Cat.n1);   // 只输出 999，不会调用构造器（懒汉式不会因为类加载就创建对象）
Cat c1 = Cat.getInstance();   // 这时才输出 "构造器调用..."
Cat c2 = Cat.getInstance();   // 不再调用构造器
System.out.println(c1 == c2); // true
```

示例代码：`single_/SingleTon02.java`

### 5.5 饿汉式 vs 懒汉式

| 对比项 | 饿汉式 | 懒汉式 |
| --- | --- | --- |
| 创建对象的时机 | 类加载时就创建 | 第一次调用 `getInstance()` 时才创建 |
| 线程安全 | 不存在线程安全问题 | **存在线程安全问题**：多个线程同时执行到 `if (cat == null)` 时可能创建出多个对象（后面学线程时再完善） |
| 资源浪费 | 可能创建了对象却没使用，浪费资源 | 用到时才创建，不存在这个问题 |
| JDK 中的例子 | `java.lang.Runtime` 就是经典的饿汉式单例（`Runtime.getRuntime()`） | — |

---

## 六、final 关键字

### 6.1 基本介绍

`final` 意为“最后的、最终的”，可以修饰**类、属性、方法和局部变量**。以下需求会用到 `final`：

1. 不希望类被继承时 → 用 `final` 修饰类。
2. 不希望父类的某个方法被子类覆盖/重写时 → 用 `final` 修饰方法。
3. 不希望类的某个属性的值被修改时 → 用 `final` 修饰属性，例如 `public final double TAX_RATE = 0.08;`
4. 不希望某个局部变量被修改时 → 用 `final` 修饰局部变量，这时也叫**局部常量**。

```java
final class A { }
// class B extends A { }        // 错误：final 类不能被继承

class C {
    public final void hi() { }
}
class D extends C {
    // public void hi() { }     // 错误：final 方法不能被重写
}

class E {
    public final double TAX_RATE = 0.08;
}
// new E().TAX_RATE = 0.09;      // 错误：final 属性不能修改

class F {
    public void cry() {
        final double NUM = 0.01; // 局部常量
        // NUM = 0.9;            // 错误
    }
}
```

示例代码：`final_/Final01.java`

### 6.2 final 使用细节（重点）

1. `final` 修饰的属性又叫**常量**，命名一般用 `XX_XX_XX`（全大写加下划线）。
2. `final` 修饰的属性在定义时**必须赋初值，并且以后不能再修改**。赋值可以在以下位置之一：
   - 定义时：`public final double TAX_RATE = 0.08;`
   - 在构造器中
   - 在（普通）代码块中
3. 如果 `final` 修饰的属性是**静态**的，初始化的位置只能是：
   - 定义时
   - 在静态代码块中
   - **不能在构造器中赋值**（构造器是创建对象时才调用的，而静态常量在类加载时就必须有值）。
4. `final` 类**不能继承，但是可以实例化对象**。
5. 如果类不是 `final` 类，但含有 `final` 方法，则该方法**虽然不能重写，但可以被继承**（仍然遵守继承机制）。
6. 一般来说，如果一个类已经是 `final` 类了，就没有必要再把方法修饰成 `final` 方法（反正也不能被继承重写）。
7. `final` **不能修饰构造器**。
8. `final` 和 `static` 往往**搭配使用，效率更高**：访问 `static final` 的编译期常量**不会导致类加载**，底层编译器做了优化处理（该常量值在编译时就被直接替换进使用处）。
9. 包装类（`Integer`、`Double`、`Float`、`Boolean` 等）和 `String` 都是 `final` 类，不能被继承。

```java
class AA {
    public final double TAX_RATE = 0.08;   // 1. 定义时赋值
    public final double TAX_RATE2;
    public final double TAX_RATE3;
    public AA() { TAX_RATE2 = 1.1; }       // 2. 构造器中赋值
    { TAX_RATE3 = 8.8; }                   // 3. 代码块中赋值
}

class BB {
    public static final double TAX_RATE = 99.9;  // 定义时
    public static final double TAX_RATE2;
    static { TAX_RATE2 = 3.3; }                  // 静态代码块中
}

final class CC { }
CC cc = new CC();          // final 类可以实例化

class DD { public final void cal() { System.out.println("cal()方法"); } }
class EE extends DD { }
new EE().cal();            // final 方法可以被继承使用
```

示例代码：`final_/FinalDetail01.java`

```java
class BBB {
    public final static int num = 10000;
    static { System.out.println("BBB 静态代码块被执行"); }
}
System.out.println(BBB.num);
// 只输出 10000，"BBB 静态代码块被执行" 不会输出 —— 没有触发类加载
```

> 补充：这个优化只对“编译期常量”（基本类型或 `String`，并且用常量表达式初始化）生效。如果是 `static final Integer num = 10000;` 或者 `static final int num = getNum();` 这种运行时才能确定值的情况，访问时仍然会触发类加载。

示例代码：`final_/FinalDetail02.java`

### 6.3 练习题

**题 1**：编写 `Circle` 类求圆的面积，圆周率用 `final` 属性 `PI` 表示，三种赋值方式都可以：

```java
class Circle {
    private double radius;
    private final double PI;   // = 3.14; 方式1：定义时
    public Circle(double radius) {
        this.radius = radius;
        // PI = 3.14;          // 方式2：构造器中
    }
    { PI = 3.14; }             // 方式3：代码块中
    public double calArea() { return PI * radius * radius; }
}
```

示例代码：`final_/FinalExercise01.java`

**题 2**：下面代码是否有误？

```java
public int addOne(final int x) {
    // ++x;          // 错误：不能修改 final 形参 x 的值
    return x + 1;    // 正确：没有修改 x，只是用 x 参与运算
}
```

示例代码：`final_/FinalExercise02.java`

### 6.4 易错点

- `final` 修饰**引用类型**变量时，是**引用（地址）不能改**，但对象内部的属性仍然可以修改。例如 `final int[] arr = {1,2}; arr[0] = 9;` 是合法的，而 `arr = new int[3];` 不合法。

---

## 七、抽象类

### 7.1 引出：父类方法的不确定性

```java
class Animal {
    public void eat() {
        System.out.println("这是一个动物，但是不知道吃什么..");  // 实现了也没意义
    }
}
```

父类中某些方法需要声明，但又**不确定如何实现**，可以把它声明为**抽象方法**，那么这个类就是**抽象类**。

- 所谓抽象方法，就是**没有实现的方法**；所谓没有实现，就是**没有方法体**。
- 当一个类中存在抽象方法时，需要将该类声明为 `abstract` 类。
- 一般来说，抽象类会被继承，由其子类来实现抽象方法。

```java
abstract class Animal {
    private String name;
    public Animal(String name) { this.name = name; }
    public abstract void eat();   // 抽象方法，没有方法体
}
```

示例代码：`abstract_/Abstract01.java`

### 7.2 语法

```java
访问修饰符 abstract class 类名 { }                    // 抽象类
访问修饰符 abstract 返回类型 方法名(参数列表);          // 抽象方法，没有方法体 {}
```

抽象类的价值更多在于**设计**：设计者设计好后，让子类继承并实现。抽象类是考官比较爱问的知识点，在框架和设计模式中使用较多。

### 7.3 抽象类使用细节（重点）

1. **抽象类不能被实例化**。`new A()` 是错误的。
2. **抽象类不一定要包含 `abstract` 方法**。也就是说，抽象类可以没有抽象方法，还可以有实现的方法。
3. **一旦类包含了 `abstract` 方法，这个类必须声明为 `abstract`**。
4. **`abstract` 只能修饰类和方法**，不能修饰属性和其它的。
5. **抽象类可以有任意成员**（抽象类本质还是类），比如：非抽象方法、构造器、静态属性、静态方法等。
6. **抽象方法不能有方法体**，即不能写 `{}`：`abstract void aaa() {}` 是错误的。
7. **如果一个类继承了抽象类，则它必须实现抽象类的所有抽象方法，除非它自己也声明为 `abstract` 类**。所谓“实现方法”，就是有方法体。
8. **抽象方法不能使用 `private`、`final` 和 `static` 来修饰**，因为这些关键字都是和重写相违背的：
   - `private`：子类无法访问，也就无法重写；
   - `final`：不允许重写；
   - `static`：静态方法属于类，和重写（动态绑定）无关。

```java
abstract class A {                 // 抽象类可以没有抽象方法
    public void hi() { System.out.println("hi"); }
}
abstract class B {                 // 有抽象方法就必须是抽象类
    public abstract void hi();
}
class C {
    // public abstract int n1 = 1; // 错误：abstract 不能修饰属性
}

abstract class E { public abstract void hi(); }
abstract class F extends E { }     // 子类也是抽象类，可以不实现
class G extends E {
    @Override
    public void hi() { }           // 普通子类必须实现
}

abstract class D {                 // 抽象类可以有各种成员
    public int n1 = 10;
    public static String name = "韩顺平教育";
    public void hi() { System.out.println("hi"); }
    public abstract void hello();
    public static void ok() { System.out.println("ok"); }
}
```

示例代码：`abstract_/AbstractDetail01.java`、`abstract_/AbstractDetail02.java`

### 7.4 练习：员工类

题目：编写 `Employee` 抽象类，包含 `name`、`id`、`salary` 三个属性，提供构造器和 getter/setter，以及抽象方法 `work()`。`Manager` 类继承 `Employee`，额外有奖金属性 `bonus`；`CommonEmployee` 也继承 `Employee`。`work()` 分别输出“经理/普通员工 名字 工作中...”。

关键思路：

- `Employee` 声明为 `abstract`，`work()` 声明为抽象方法，但**抽象类仍然可以有构造器**，供子类通过 `super(name, id, salary)` 调用。
- 子类重写 `work()`，子类访问父类私有属性要通过 `getName()`。

```java
Manager jack = new Manager("jack", 999, 50000);
jack.setBonus(8000);
jack.work();     // 经理 jack 工作中...
CommonEmployee tom = new CommonEmployee("tom", 888, 20000);
tom.work();      // 普通员工 tom 工作中...
```

示例代码：`abstract_/Employee.java`、`abstract_/Manager.java`、`abstract_/CommonEmployee.java`、`abstract_/AbstractExercise01.java`

### 7.5 抽象类最佳实践：模板设计模式

**需求**：有多个类，各自完成不同的任务 `job`，要求统计每个任务完成的时间。

**最初写法**：在每个类中都写一遍“获取开始时间 → 执行任务 → 获取结束时间 → 输出耗时”，代码重复。

**改进**：把公共的计时逻辑放到抽象父类的普通方法中，把变化的部分（具体任务）设计成抽象方法，由子类实现：

```java
abstract public class Template {          // 抽象类 - 模板设计模式
    public abstract void job();           // 抽象方法，交给子类实现

    public void calculateTime() {         // 模板方法：固定的流程
        long start = System.currentTimeMillis();
        job();                            // 动态绑定机制：调用的是子类的 job
        long end = System.currentTimeMillis();
        System.out.println("任务执行时间 " + (end - start));
    }
}

public class AA extends Template {
    @Override
    public void job() {
        long num = 0;
        for (long i = 1; i <= 800000; i++) num += i;
    }
}
public class BB extends Template {
    public void job() {
        long num = 0;
        for (long i = 1; i <= 80000; i++) num *= i;
    }
}

new AA().calculateTime();
new BB().calculateTime();
```

**原理**：`aa.calculateTime()` 调用的是从父类继承的 `calculateTime`，方法里调用 `job()` 时，根据**动态绑定机制**，运行类型是 `AA`，所以执行 `AA` 的 `job()`。这就是模板设计模式：父类定义算法骨架（模板），子类实现其中可变的步骤。

示例代码：`abstract_/Template.java`、`abstract_/AA.java`、`abstract_/BB.java`、`abstract_/TestTemplate.java`

---

## 八、接口

### 8.1 快速入门：USB 插槽

现实中，电脑的 USB 插槽就是一种规范，手机、相机、U 盘只要按照这个规范生产，就都能插到电脑上用。Java 中的接口就是这样一种**规范**。

```java
public interface UsbInterface {     // 接口：规定方法（规范）
    public void start();
    public void stop();
}

public class Phone implements UsbInterface {   // 实现接口 = 把接口方法实现
    @Override public void start() { System.out.println("手机开始工作..."); }
    @Override public void stop()  { System.out.println("手机停止工作....."); }
}
public class Camera implements UsbInterface {
    @Override public void start() { System.out.println("相机开始工作..."); }
    @Override public void stop()  { System.out.println("相机停止工作...."); }
}

public class Computer {
    // 形参是接口类型：可以接收实现了 UsbInterface 接口的类的对象实例
    public void work(UsbInterface usbInterface) {
        usbInterface.start();
        usbInterface.stop();
    }
}

Computer computer = new Computer();
computer.work(new Phone());    // 把手机接入计算机
computer.work(new Camera());   // 把相机接入计算机
```

示例代码：`interface_/UsbInterface.java`、`interface_/Phone.java`、`interface_/Camera.java`、`interface_/Computer.java`、`interface_/Interface01.java`

### 8.2 基本介绍与语法

接口就是给出一些没有实现的方法，封装到一起，到某个类要使用的时候，再根据具体情况把这些方法写出来。

```java
interface 接口名 {
    // 属性
    // 方法：1. 抽象方法  2. 默认实现方法（default）  3. 静态方法
}

class 类名 implements 接口 {
    自己的属性;
    自己的方法;
    必须实现的接口的抽象方法;
}
```

- **JDK 7.0 前**：接口里的所有方法都没有方法体，即都是抽象方法。
- **JDK 8.0 后**：接口可以有**静态方法**和**默认方法**（用 `default` 修饰），也就是说接口中可以有方法的具体实现。

```java
public interface AInterface {
    public int n1 = 10;            // 属性（实际是 public static final）
    public void hi();              // 抽象方法，可以省略 abstract

    default public void ok() {     // JDK8 后：默认方法，需要用 default 修饰
        System.out.println("ok ...");
    }
    public static void cry() {     // JDK8 后：静态方法
        System.out.println("cry ....");
    }
}
```

关于默认方法和静态方法的补充：

- 默认方法由实现类的对象调用，实现类**可以选择重写**它，也可以直接继承使用。
- 接口的静态方法**只能通过 `接口名.方法名()` 调用**（如 `AInterface.cry()`），不能通过实现类的类名或对象调用。

一个类 `implements` 了接口，就需要把该接口的所有抽象方法都实现：

```java
class A implements AInterface {
    @Override
    public void hi() { System.out.println("hi()...."); }
}
```

示例代码：`interface_/AInterface.java`、`interface_/Interface02.java`

### 8.3 接口的应用场景

项目经理定义接口（规范），程序员按规范实现，这样可以**统一方法名、统一调用方式**。例如项目经理规定连接数据库的方法 `connect()` 和 `close()`，A 程序员实现 MySQL，B 程序员实现 Oracle：

```java
public interface DBInterface {      // 项目经理
    public void connect();
    public void close();
}
public class MysqlDB implements DBInterface {
    public void connect() { System.out.println("连接mysql"); }
    public void close()   { System.out.println("关闭mysql"); }
}
public class OracleDB implements DBInterface {
    public void connect() { System.out.println("连接oracle"); }
    public void close()   { System.out.println("关闭oracle"); }
}

public static void t(DBInterface db) {   // 统一调用
    db.connect();
    db.close();
}
t(new MysqlDB());
t(new OracleDB());
```

如果不用接口，各个程序员可能把方法命名为 `f1`、`connectMySQL`、`linkOracle`……调用方就没法统一管理。

示例代码：`interface_/DBInterface.java`、`interface_/MysqlDB.java`、`interface_/OracleDB.java`、`interface_/Interface03.java`

### 8.4 接口使用细节（重点）

1. **接口不能被实例化**。
2. **接口中所有的方法都是 `public` 方法**，接口中的抽象方法可以不用 `abstract` 修饰。即 `void aaa();` 实际上是 `public abstract void aaa();`
3. **一个普通类实现接口，就必须把该接口的所有抽象方法都实现**（IDEA 中可以用 `Alt + Enter` 快速生成）。
4. **抽象类实现接口时，可以不实现接口的抽象方法**。
5. **一个类可以同时实现多个接口**：`class Pig implements IB, IC`。
6. **接口中的属性只能是 `final` 的，而且是 `public static final` 修饰的**。比如 `int a = 1;` 实际上是 `public static final int a = 1;`（必须初始化）。
7. **接口中属性的访问形式**：`接口名.属性名`。
8. **接口不能继承其它的类，但是可以继承多个别的接口**：`interface ID extends IB, IC {}`
9. **接口的修饰符只能是 `public` 和默认**，这点和类的修饰符是一样的。

```java
interface IA {
    void say();     // 等价于 public abstract void say();
    void hi();
}
class Cat implements IA {          // 普通类：必须实现全部抽象方法
    @Override public void say() { }
    @Override public void hi() { }
}
abstract class Tiger implements IA { }   // 抽象类：可以不实现

interface IB {
    int n1 = 10;    // 等价 public static final int n1 = 10;
    void hi();
}
interface IC { void say(); }
interface ID extends IB, IC { }    // 接口可以继承多个接口
interface IE { }                   // 修饰符只能是 public 或默认
class Pig implements IB, IC {      // 一个类可以实现多个接口
    @Override public void hi() { }
    @Override public void say() { }
}

System.out.println(IB.n1);   // 10，说明 n1 是 static
// IB.n1 = 30;               // 错误，说明 n1 是 final
```

示例代码：`interface_/InterfaceDetail01.java`、`interface_/InterfaceDetail02.java`

### 8.5 接口练习题

**题 1**：下面的语法是否正确？输出什么？

```java
interface A {
    int a = 23;    // 等价 public static final int a = 23;
}
class B implements A { }

B b = new B();
System.out.println(b.a);   // 23，通过实现类对象访问
System.out.println(A.a);   // 23，通过接口名访问
System.out.println(B.a);   // 23，通过实现类类名访问（a 是静态的）
```

全部正确。

示例代码：`interface_/InterfaceExercise01.java`

**题 2**：下面的代码有没有错误？

```java
interface A { int x = 0; }      // 等价 public static final int x = 0;
class B { int x = 1; }          // 普通属性
class C extends B implements A {
    public void pX() {
        // System.out.println(x);           // 错误：x 不明确（父类和接口都有 x）
        System.out.println(A.x + " " + super.x);  // 明确指定：接口的 x 用 A.x，父类的 x 用 super.x
    }
    public static void main(String[] args) {
        new C().pX();   // 0 1
    }
}
```

示例代码：`interface_/InterfaceExercise02.java`

### 8.6 实现接口 vs 继承类

```java
class Monkey {
    private String name;
    public Monkey(String name) { this.name = name; }
    public void climbing() { System.out.println(name + " 会爬树..."); }
    public String getName() { return name; }
}
interface Fishable { void swimming(); }
interface Birdable { void flying(); }

class LittleMonkey extends Monkey implements Fishable, Birdable {
    public LittleMonkey(String name) { super(name); }
    @Override public void swimming() { System.out.println(getName() + " 通过学习，可以像鱼儿一样游泳..."); }
    @Override public void flying()   { System.out.println(getName() + " 通过学习，可以像鸟儿一样飞翔..."); }
}
```

小结：**当子类继承了父类，就自动拥有父类的功能；如果子类需要扩展功能，可以通过实现接口的方式扩展。可以理解为：实现接口是对 Java 单继承机制的一种补充。**

| 对比项 | 继承 | 接口 |
| --- | --- | --- |
| 解决的问题 | 代码的**复用性和可维护性** | **设计**：设计好各种规范（方法），让其它类去实现 |
| 关系 | 满足 **is-a** 关系（猴子是动物） | 只需满足 **like-a** 关系（猴子像鱼一样会游泳） |
| 数量 | 单继承 | 一个类可以实现多个接口 |
| 灵活性 | 较低 | 比继承更灵活 |
| 耦合 | — | 在一定程度上实现代码**解耦**（接口规范性 + 动态绑定机制） |

示例代码：`interface_/ExtendsVsInterface.java`

### 8.7 抽象类 vs 接口（补充对比）

| 对比项 | 抽象类 | 接口 |
| --- | --- | --- |
| 关键字 | `abstract class`，子类 `extends` | `interface`，实现类 `implements` |
| 能否实例化 | 不能 | 不能 |
| 构造器 | 可以有 | 不能有 |
| 属性 | 任意属性 | 只能是 `public static final` 常量 |
| 方法 | 任意方法（抽象 / 非抽象 / 静态） | 抽象方法（`public abstract`）；JDK8 起可有 `default` 方法和 `static` 方法 |
| 继承数量 | 一个类只能继承一个抽象类 | 一个类可以实现多个接口；接口可以继承多个接口 |

### 8.8 接口的多态特性

**1. 多态参数**

接口引用可以指向实现了接口的类的对象。前面 `Computer.work(UsbInterface usbInterface)` 既可以接收手机对象，也可以接收相机对象，就体现了接口多态。

```java
// 接口类型的变量 if01 可以指向实现了 IF 接口的类的对象实例
IF if01 = new Monster();
if01 = new Car();

// 对比：继承体现的多态，父类类型的变量 a 可以指向继承 AAA 的子类对象
AAA a = new BBB();
a = new CCC();
```

示例代码：`interface_/InterfacePolyParameter.java`

**2. 多态数组**

需求：`Usb` 数组中存放 `Phone_` 和 `Camera_` 对象，`Phone_` 还有一个特有方法 `call()`。遍历数组时调用 `work()`，如果是 `Phone_` 对象，还要调用 `call()`。

```java
Usb[] usbs = new Usb[2];
usbs[0] = new Phone_();
usbs[1] = new Camera_();
for (int i = 0; i < usbs.length; i++) {
    usbs[i].work();                       // 动态绑定
    if (usbs[i] instanceof Phone_) {      // 判断运行类型是不是 Phone_
        ((Phone_) usbs[i]).call();        // 向下转型后调用特有方法
    }
}
```

和类的多态一样：接口类型的引用**只能调用接口中定义的方法**，要调用实现类特有的方法，必须先用 `instanceof` 判断，再**向下转型**。

示例代码：`interface_/InterfacePolyArr.java`

**3. 多态传递**

如果接口 `IG` 继承了接口 `IH`，而 `Teacher` 类实现了 `IG` 接口，那么实际上就相当于 `Teacher` 类也实现了 `IH` 接口，这就是**接口多态传递**现象。

```java
interface IH { void hi(); }
interface IG extends IH { }
class Teacher implements IG {
    @Override
    public void hi() { }    // 必须实现 IH 中的 hi
}

IG ig = new Teacher();
IH ih = new Teacher();      // 也可以！多态传递
```

示例代码：`interface_/InterfacePolyPass.java`

---

## 九、内部类

### 9.1 基本介绍

一个类的内部又完整地嵌套了另一个类结构。被嵌套的类称为**内部类（inner class）**，嵌套其他类的类称为**外部类（outer class）**，与它们无关的其它类称为**外部其他类**。

内部类是类的**第五大成员**（类的五大成员：属性、方法、构造器、代码块、内部类）。内部类最大的特点是**可以直接访问外部类的私有属性**，并且可以体现类与类之间的包含关系。

```java
class Outer {                    // 外部类
    private int n1 = 100;        // 属性
    public Outer(int n1) { this.n1 = n1; }   // 构造器
    public void m1() { System.out.println("m1()"); }   // 方法
    { System.out.println("代码块..."); }     // 代码块
    class Inner { }              // 内部类
}
class Other { }                  // 外部其他类
```

示例代码：`innerclass/InnerClass01.java`

### 9.2 内部类的分类

| 定义位置 | 种类 | 是否有类名 |
| --- | --- | --- |
| 外部类的**局部位置**（如方法体、代码块中） | 局部内部类 | 有 |
| | **匿名内部类**（重点！！！） | 没有 |
| 外部类的**成员位置** | 成员内部类 | 没有 `static` 修饰 |
| | 静态内部类 | 使用 `static` 修饰 |

### 9.3 局部内部类

局部内部类定义在外部类的局部位置，比如方法中，并且**有类名**。

**使用细节**：

1. 可以**直接访问外部类的所有成员，包括私有的**。
2. **不能添加访问修饰符**，因为它的地位就是一个局部变量，局部变量是不能使用修饰符的。但是**可以使用 `final` 修饰**，因为局部变量也可以用 `final`。
3. **作用域**：仅仅在定义它的方法或代码块中。
4. 局部内部类 → 访问 → 外部类的成员：**直接访问**。
5. 外部类 → 访问 → 局部内部类的成员：在作用域内（方法中）**创建对象，再访问**。
6. 外部其他类 → **不能访问** → 局部内部类（因为局部内部类的地位是一个局部变量）。
7. 如果外部类和局部内部类的成员**重名**，默认遵循**就近原则**；如果想访问外部类的成员，使用 **`外部类名.this.成员`** 去访问。

记住三点：**(1) 局部内部类定义在方法/代码块中；(2) 作用域在方法体或代码块中；(3) 本质仍然是一个类。**

```java
class Outer02 {
    private int n1 = 100;
    private void m2() { System.out.println("Outer02 m2()"); }

    public void m1() {
        final class Inner02 {            // 局部内部类，可以用 final，不能用 public/private
            private int n1 = 800;        // 和外部类的 n1 重名
            public void f1() {
                // 就近原则：n1 是 Inner02 的 800；外部类的 n1 用 Outer02.this.n1
                System.out.println("n1=" + n1 + " 外部类的n1=" + Outer02.this.n1);
                System.out.println("Outer02.this hashcode=" + Outer02.this);
                m2();                    // 直接访问外部类的私有方法
            }
        }
        Inner02 inner02 = new Inner02(); // 外部类在方法中创建对象再访问
        inner02.f1();
    }
}

Outer02 outer02 = new Outer02();
outer02.m1();
System.out.println("outer02的hashcode=" + outer02);
```

输出（`Outer02.this` 和 `outer02` 打印出的 hashcode 相同）：

```
n1=800 外部类的n1=100
Outer02.this hashcode=com.hspedu.innerclass.Outer02@xxxx
Outer02 m2()
outer02的hashcode=com.hspedu.innerclass.Outer02@xxxx
```

**`外部类名.this` 的本质**：就是外部类的对象，**哪个对象调用了 `m1`，`Outer02.this` 就是哪个对象**。

> 补充：局部内部类（以及匿名内部类）访问所在方法的**局部变量**时，该局部变量必须是 `final` 的，或者是“事实上的 final”（JDK 8 起可以不写 `final`，但赋值后不能再修改）。

示例代码：`innerclass/LocalInnerClass.java`

### 9.4 匿名内部类（重点！！！）

匿名内部类定义在外部类的局部位置，比如方法中，并且**没有类名**。

一句话总结：**(1) 本质是类；(2) 是内部类；(3) 该类没有名字（底层由系统分配名字）；(4) 同时还是一个对象。**

**基本语法**：

```java
new 类或接口(参数列表) {
    类体
};
```

#### 9.4.1 基于接口的匿名内部类

需求：想使用 `IA` 接口并创建对象。传统方式是写一个 `Tiger` 类实现接口，再创建对象。但如果 `Tiger` 类只使用一次，后面再也不用，单独定义一个类就很浪费，这时可以用匿名内部类简化开发。

```java
interface IA { public void cry(); }

class Outer04 {
    public void method() {
        IA tiger = new IA() {
            @Override
            public void cry() { System.out.println("老虎叫唤..."); }
        };
        System.out.println("tiger的运行类型=" + tiger.getClass());  // class com.hspedu.innerclass.Outer04$1
        tiger.cry();
    }
}
```

底层分析：

1. `tiger` 的**编译类型**是 `IA`。
2. `tiger` 的**运行类型**是匿名内部类 `Outer04$1`（系统按 `外部类名$序号` 分配类名）。底层相当于：

   ```java
   class Outer04$1 implements IA {
       @Override
       public void cry() { System.out.println("老虎叫唤..."); }
   }
   ```

3. JDK 底层在创建匿名内部类 `Outer04$1` 后，**立即就创建了 `Outer04$1` 的实例**，并把地址返回给 `tiger`。
4. **匿名内部类使用一次就不能再使用了**（类不能再用来创建新对象），但创建出来的对象 `tiger` 可以反复使用（`tiger.cry()` 调用多次没问题）。

#### 9.4.2 基于类的匿名内部类

```java
class Father {
    public Father(String name) { System.out.println("接收到name=" + name); }
    public void test() { }
}

Father father = new Father("jack") {
    @Override
    public void test() { System.out.println("匿名内部类重写了test方法"); }
};
System.out.println("father对象的运行类型=" + father.getClass());   // Outer04$2
father.test();
```

1. `father` 编译类型 `Father`，运行类型 `Outer04$2`。
2. 底层相当于 `class Outer04$2 extends Father { ... }`，并直接返回 `Outer04$2` 的对象。
3. 注意 `("jack")` 参数列表会**传递给父类 `Father` 的构造器**，所以会输出 `接收到name=jack`。

> 区分：`new Father("jack");` 是创建 `Father` 对象；`new Father("jack") { ... };` 是创建 `Father` 的**匿名子类**对象，有没有 `{}` 意义完全不同。

#### 9.4.3 基于抽象类的匿名内部类

```java
abstract class Animal { abstract void eat(); }

Animal animal = new Animal() {
    @Override
    void eat() { System.out.println("小狗吃骨头..."); }   // 抽象方法必须实现
};
animal.eat();
```

示例代码：`innerclass/AnonymousInnerClass.java`

#### 9.4.4 匿名内部类使用细节

1. 匿名内部类的语法比较奇特，因为它**既是一个类的定义，同时它本身也是一个对象**。从语法上看，它既有定义类的特征，也有创建对象的特征，所以调用匿名内部类的方法有两种方式：

   ```java
   // 方式1：用变量接收，再调用（动态绑定，运行类型是 Outer05$1）
   Person p = new Person() {
       @Override public void hi() { System.out.println("匿名内部类重写了 hi方法"); }
   };
   p.hi();

   // 方式2：直接调用，匿名内部类本身就是返回的对象
   new Person() {
       @Override public void hi() { System.out.println("匿名内部类重写了 hi方法,哈哈..."); }
       @Override public void ok(String str) { super.ok(str); }
   }.ok("jack");   // 输出 Person ok() jack
   ```

2. 可以**直接访问外部类的所有成员，包括私有的**。
3. **不能添加访问修饰符**，因为它的地位就是一个局部变量。
4. **作用域**：仅仅在定义它的方法或代码块中。
5. 匿名内部类 → 访问 → 外部类成员：**直接访问**。
6. 外部其他类 → **不能访问** → 匿名内部类（因为它的地位是一个局部变量）。
7. 如果外部类和匿名内部类的成员**重名**，匿名内部类访问时默认遵循**就近原则**；如果想访问外部类的成员，使用 **`外部类名.this.成员`**。

```java
class Outer05 {
    private int n1 = 99;
    public void f1() {
        Person p = new Person() {
            private int n1 = 88;
            @Override
            public void hi() {
                System.out.println("匿名内部类重写了 hi方法 n1=" + n1 +          // 88
                        " 外部内的n1=" + Outer05.this.n1);                      // 99
                System.out.println("Outer05.this hashcode=" + Outer05.this);   // 就是调用 f1 的对象
            }
        };
        p.hi();
    }
}
```

8. 匿名内部类没有类名，所以**不能定义构造器**；创建时传入的参数会交给父类的构造器。

示例代码：`innerclass/AnonymousInnerClassDetail.java`

#### 9.4.5 匿名内部类的最佳实践：当做实参直接传递

```java
interface IL { void show(); }

public static void f1(IL il) { il.show(); }

// 匿名内部类当做实参直接传递，简洁高效
f1(new IL() {
    @Override
    public void show() { System.out.println("这是一副名画~~..."); }
});

// 传统方法：先写一个类实现 IL（硬编码），再 new 对象传入
class Picture implements IL {
    public void show() { System.out.println("这是一副名画XX..."); }
}
f1(new Picture());
```

如果实现类只用一次，用匿名内部类更简洁；如果要多次复用，传统方式更合适。

示例代码：`innerclass/InnerClassExercise01.java`

**练习：手机闹钟**

题目：

1. 有一个铃声接口 `Bell`，里面有个 `ring` 方法。
2. 有一个手机类 `CellPhone`，具有闹钟功能 `alarmClock`，参数是 `Bell` 类型。
3. 测试手机类的闹钟功能，通过匿名内部类（对象）作为参数，打印：懒猪起床了。
4. 再传入另一个匿名内部类（对象），打印：小伙伴上课了。

```java
interface Bell { void ring(); }
class CellPhone {
    public void alarmClock(Bell bell) {   // 形参是 Bell 接口类型
        System.out.println(bell.getClass());
        bell.ring();                      // 动态绑定
    }
}

CellPhone cellPhone = new CellPhone();
cellPhone.alarmClock(new Bell() {
    @Override public void ring() { System.out.println("懒猪起床了"); }
});
cellPhone.alarmClock(new Bell() {
    @Override public void ring() { System.out.println("小伙伴上课了"); }
});
```

输出：

```
class com.hspedu.innerclass.InnerClassExercise02$1
懒猪起床了
class com.hspedu.innerclass.InnerClassExercise02$2
小伙伴上课了
```

分析：传递的是实现了 `Bell` 接口的匿名内部类 `InnerClassExercise02$1` 的对象，相当于 `Bell bell = new Bell() {...}`，在 `alarmClock` 中调用 `bell.ring()` 时动态绑定到匿名内部类重写的 `ring`。两次传入的是两个不同的匿名内部类（`$1`、`$2`）。

示例代码：`innerclass/InnerClassExercise02.java`

### 9.5 成员内部类

成员内部类定义在外部类的**成员位置**，并且**没有 `static` 修饰**。

**使用细节**：

1. 可以**直接访问外部类的所有成员，包括私有的**。
2. **可以添加任意访问修饰符**（`public`、`protected`、默认、`private`），因为它的地位就是一个成员。
3. **作用域**：和外部类的其他成员一样，为**整个类体**。
4. 成员内部类 → 访问 → 外部类成员：**直接访问**。
5. 外部类 → 访问 → 成员内部类：**创建对象，再访问**。
6. 外部其他类 → 访问 → 成员内部类，有以下方式：
   - 方式 1：`外部类对象.new 内部类()`，例如 `Outer08.Inner08 inner08 = outer08.new Inner08();`（相当于把 `new Inner08()` 当作 `outer08` 的成员，这就是一个语法，不必纠结）。也可以写成 `new Outer08().new Inner08()`。
   - 方式 2：在外部类中编写一个方法，返回内部类对象。
7. 如果外部类和成员内部类的成员**重名**，内部类访问时默认遵循**就近原则**；如果想访问外部类的成员，使用 **`外部类名.this.成员`**。

```java
class Outer08 {
    private int n1 = 10;
    public String name = "张三";
    private void hi() { System.out.println("hi()方法..."); }

    public class Inner08 {               // 成员内部类，可以加任意访问修饰符
        private double sal = 99.8;
        private int n1 = 66;
        public void say() {
            System.out.println("n1 = " + n1 + " name = " + name + " 外部类的n1=" + Outer08.this.n1);
            hi();                        // 直接访问外部类私有方法
        }
    }
    public Inner08 getInner08Instance() { return new Inner08(); }   // 方式 2

    public void t1() {                   // 外部类访问成员内部类：创建对象再访问
        Inner08 inner08 = new Inner08();
        inner08.say();
        System.out.println(inner08.sal); // 外部类可以访问内部类的 private 成员
    }
}

Outer08 outer08 = new Outer08();
outer08.t1();
Outer08.Inner08 inner08 = outer08.new Inner08();              // 方式 1
inner08.say();
Outer08.Inner08 inner08Instance = outer08.getInner08Instance(); // 方式 2
inner08Instance.say();
```

`say()` 的输出：`n1 = 66 name = 张三 外部类的n1=10`，然后输出 `hi()方法...`。

> 补充：成员内部类的对象依附于外部类对象存在，所以创建成员内部类对象之前必须先有外部类对象（这也是 `outer08.new Inner08()` 语法的由来）。

示例代码：`innerclass/MemberInnerClass01.java`

**练习**：输出什么？

```java
class Test {
    public Test() {
        Inner s1 = new Inner();
        s1.a = 10;
        Inner s2 = new Inner();
        System.out.println(s2.a);    // 5：s1 和 s2 是两个不同的对象
    }
    class Inner { public int a = 5; }
    public static void main(String[] args) {
        Test t = new Test();         // 输出 5
        Inner r = t.new Inner();
        System.out.println(r.a);     // 5
    }
}
```

示例代码：`innerclass/InnerClassExercise.java`

### 9.6 静态内部类

静态内部类定义在外部类的**成员位置**，并且**有 `static` 修饰**。

**使用细节**：

1. 可以**直接访问外部类的所有静态成员，包括私有的**，但**不能直接访问非静态成员**。
2. **可以添加任意访问修饰符**（`public`、`protected`、默认、`private`），因为它的地位就是一个成员。
3. **作用域**：同其他成员，为整个类体。
4. 静态内部类 → 访问 → 外部类（比如静态属性）：**直接访问所有静态成员**。
5. 外部类 → 访问 → 静态内部类：**创建对象，再访问**。
6. 外部其他类 → 访问 → 静态内部类：
   - 方式 1：`new 外部类名.静态内部类名()`，例如 `Outer10.Inner10 inner10 = new Outer10.Inner10();`（静态内部类可以通过类名直接访问，前提是满足访问权限，**不需要外部类对象**）。
   - 方式 2：在外部类中编写一个方法（普通方法或静态方法都可以）返回静态内部类的对象实例。
7. 如果外部类和静态内部类的成员**重名**，静态内部类访问时默认遵循**就近原则**；如果想访问外部类的成员，使用 **`外部类名.成员`**（注意这里**没有 `.this`**，因为访问的是静态成员）。

```java
class Outer10 {
    private int n1 = 10;
    private static String name = "张三";
    private static void cry() { }

    static class Inner10 {
        private static String name = "韩顺平教育";
        public void say() {
            System.out.println(name + " 外部类name= " + Outer10.name);  // 韩顺平教育 外部类name= 张三
            cry();                     // 直接访问外部类私有静态方法
            // System.out.println(n1); // 错误：不能直接访问外部类非静态成员
        }
    }

    public void m1() { new Inner10().say(); }          // 外部类：创建对象再访问
    public Inner10 getInner10() { return new Inner10(); }
    public static Inner10 getInner10_() { return new Inner10(); }
}

Outer10.Inner10 inner10 = new Outer10.Inner10();      // 方式 1
inner10.say();
Outer10.Inner10 inner101 = new Outer10().getInner10(); // 方式 2（普通方法）
Outer10.Inner10 inner10_ = Outer10.getInner10_();      // 方式 2（静态方法）
```

示例代码：`innerclass/StaticInnerClass01.java`

### 9.7 四种内部类对比总结

| 对比项 | 局部内部类 | 匿名内部类 | 成员内部类 | 静态内部类 |
| --- | --- | --- | --- | --- |
| 定义位置 | 方法/代码块中 | 方法/代码块中 | 成员位置 | 成员位置（`static`） |
| 是否有类名 | 有 | 没有（系统分配 `外部类$1`） | 有 | 有 |
| 访问修饰符 | 不能加（可加 `final`） | 不能加 | 任意 | 任意 |
| 作用域 | 所在方法/代码块 | 所在方法/代码块 | 整个类体 | 整个类体 |
| 访问外部类成员 | 所有成员（含私有） | 所有成员（含私有） | 所有成员（含私有） | **只能直接访问静态成员** |
| 外部类访问它 | 作用域内创建对象 | — | 创建对象再访问 | 创建对象再访问 |
| 外部其他类访问 | 不能 | 不能 | `外部对象.new 内部类()` 或方法返回 | `new 外部类.内部类()` 或方法返回 |
| 重名时访问外部类成员 | `外部类名.this.成员` | `外部类名.this.成员` | `外部类名.this.成员` | `外部类名.成员` |

---

## 面试重点

> 本模块汇总与本章主题相关的常见 Java 面试题，不局限于课程源码。【高频】表示几乎必问，【中频】表示经常出现或作为追问。基础概念上文已详细讲过的，这里只给面试回答要点并标注“详见上文”。

### （一）static 与类加载

### Q1：说说 static 关键字的用法和限制【高频】

- **能修饰**：成员变量（类变量）、成员方法（类方法）、代码块（静态代码块）、内部类（静态内部类）；还有 `import static` 静态导入。
- **不能修饰**：顶层类（外部类）、局部变量、构造器。
- **限制**：
  - 静态方法 / 静态代码块中只能直接访问静态成员，不能使用 `this`、`super`（因为它们不依赖对象，调用时可能根本没有对象）。
  - 静态方法不能是 `abstract` 的（抽象方法需要子类重写，而静态方法属于类、不参与多态）。
  - 非静态成员可以访问静态成员，反之不行。
- 详见上文第一、二节、第 4.8 节。

### Q2：静态方法能被重写吗？能被继承吗？【高频】

- 静态方法**可以被继承**（子类可以通过 `子类名.方法()` 调用父类的静态方法），但**不能被重写**。
- 子类定义了签名相同的静态方法，叫做**隐藏（hiding）**而不是重写：调用哪个版本由**编译类型**决定，没有动态绑定。

```java
class A { static void f() { System.out.println("A"); } }
class B extends A { static void f() { System.out.println("B"); } }
A a = new B();
a.f();   // 输出 A：静态方法看编译类型（实际会被编译成 A.f()）
```

- 在子类的同名静态方法上加 `@Override` 会编译报错，可以借此验证。
- 同理，`private` 方法也不能被重写（子类根本看不到）。

### Q3：静态变量存放在哪里？不同 JDK 版本有什么变化？【中频】

以 HotSpot 虚拟机为例：

| 版本 | 方法区的实现 | 静态变量位置 | 字符串常量池位置 |
| --- | --- | --- | --- |
| JDK 6 及以前 | 永久代（PermGen） | 永久代 | 永久代 |
| JDK 7 | 永久代（逐步“去永久代”） | **堆**中该类的 `Class` 对象里 | **堆** |
| JDK 8 及以后 | **元空间（Metaspace，使用本地内存）**，永久代被移除 | 堆中该类的 `Class` 对象里 | 堆 |

- 补充说明：静态变量和字符串常量池从永久代移到堆是在 **JDK 7** 完成的；JDK 8 的变化是彻底移除永久代，类的元数据（类结构、方法信息等）放到元空间。
- 面试回答时把“**静态变量跟着 `Class` 对象在堆里，类元数据在元空间**”说清楚即可。

### Q4：类什么时候会被加载（初始化）？哪些情况不会触发初始化？【中频】

会触发类**初始化**（执行 `<clinit>`，即静态变量赋值 + 静态代码块）的主动使用场景：

1. `new` 对象；
2. 读写类的静态变量（`static final` 编译期常量除外）、调用静态方法；
3. 初始化子类时，父类先初始化；
4. 反射调用，如 `Class.forName("xxx")`（默认会初始化）；
5. 包含 `main` 方法的启动类。

**不会**触发初始化的被动引用（经典陷阱）：

- 通过子类引用父类的静态变量：`Son.fatherStaticField` 只初始化父类，不初始化子类。
- 定义该类的数组：`Cat[] arr = new Cat[10];` 不会初始化 `Cat`。
- 访问 `static final` 的编译期常量（如 `static final int N = 10;`），常量在编译期已经放进调用方的常量池（详见上文第 6.2 节）。
- `ClassLoader.loadClass("xxx")` 只加载、不初始化；`Class.forName(name, false, loader)` 也不初始化。

### Q5：父子类中静态代码块、普通代码块、构造器的执行顺序？【高频】

```
父类静态（静态属性初始化 + 静态代码块，按定义顺序）
→ 子类静态（同上）
→ 父类普通（普通属性初始化 + 普通代码块，按定义顺序）
→ 父类构造器
→ 子类普通（同上）
→ 子类构造器
```

- 静态部分只在类初始化时执行一次；普通部分每 `new` 一次执行一次。
- 原理：构造器的第一行隐含 `super()`，`super()` 返回后才执行本类的普通代码块和普通属性初始化，再执行构造器剩余代码。
- 详见上文第 4.5～4.7 节。
- **常见追问（陷阱题）**：父类构造器中调用了被子类重写的方法，会怎样？会动态绑定到子类的方法，但此时子类的普通属性还没初始化，读到的是默认值（`0` / `null`）。

```java
class Father {
    Father() { show(); }
    void show() {}
}
class Son extends Father {
    int x = 10;
    @Override void show() { System.out.println(x); }
}
new Son();   // 输出 0，而不是 10
```

### （二）单例模式

### Q6：单例模式有哪几种写法？各有什么优缺点？【高频】

| 写法 | 懒加载 | 线程安全 | 说明 |
| --- | --- | --- | --- |
| 饿汉式 | 否 | 是 | 类初始化时创建，JVM 保证类初始化线程安全；缺点是可能浪费资源（详见上文第 5.3 节） |
| 懒汉式（无锁） | 是 | **否** | 多线程下可能创建多个实例（详见上文第 5.4 节） |
| 懒汉式（`synchronized` 方法） | 是 | 是 | 每次 `getInstance()` 都加锁，性能差 |
| 双重检查锁（DCL）+ `volatile` | 是 | 是 | 只在第一次创建时加锁，常用 |
| 静态内部类 | 是 | 是 | 利用类加载机制，简洁，推荐 |
| 枚举 | 否 | 是 | 天然防反射、防序列化破坏，《Effective Java》推荐 |

### Q7：手写双重检查锁单例，为什么要两次判空？为什么必须加 volatile？【高频】

```java
public class Singleton {
    private static volatile Singleton instance;
    private Singleton() {}

    public static Singleton getInstance() {
        if (instance == null) {                  // 第一次检查：已创建就不再加锁，提升性能
            synchronized (Singleton.class) {
                if (instance == null) {          // 第二次检查：防止多个线程排队进来后重复创建
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }
}
```

- **为什么要第二次判空**：线程 A、B 同时通过第一次检查，A 先拿到锁创建了对象，B 随后拿到锁，如果不再判断就会再创建一个。
- **为什么要 `volatile`**：`instance = new Singleton()` 不是原子操作，大致分三步：① 分配内存；② 调用构造器初始化对象；③ 把引用赋给 `instance`。JIT / CPU 可能把它**重排序**成 ①③②。这时线程 B 在第一次检查时看到 `instance != null`，直接返回了一个**还没初始化完成的对象**。`volatile` 禁止这种重排序，并保证可见性。
- 注意：`volatile` 修复 DCL 依赖 **JDK 5（JSR-133）** 之后的新 Java 内存模型，JDK 5 之前即使加 `volatile` 也不安全。

### Q8：静态内部类实现单例的原理？【高频】

```java
public class Singleton {
    private Singleton() {}
    private static class Holder {
        private static final Singleton INSTANCE = new Singleton();
    }
    public static Singleton getInstance() {
        return Holder.INSTANCE;
    }
}
```

- **懒加载**：外部类加载时，静态内部类 `Holder` 不会被加载；只有第一次调用 `getInstance()` 访问 `Holder.INSTANCE` 时，才会初始化 `Holder`，创建实例。
- **线程安全**：类的初始化（`<clinit>`）由 JVM 加锁保证只执行一次，无需手动同步。
- 缺点：和普通写法一样，可以被反射、序列化破坏。

### Q9：为什么说枚举是实现单例的最佳方式？【高频】

```java
public enum Singleton {
    INSTANCE;
    public void doSomething() { ... }
}
```

1. **写法最简单**，线程安全由类初始化保证（枚举常量在静态代码块中创建）。
2. **防反射**：`Constructor.newInstance()` 内部会检查，如果目标类是枚举，直接抛出 `IllegalArgumentException: Cannot reflectively create enum objects`。
3. **防序列化破坏**：枚举的序列化只写出常量名，反序列化时通过 `Enum.valueOf()` 按名字查找已有常量，不会创建新对象；而且序列化机制会忽略枚举中自定义的 `readObject` / `writeReplace` 等方法。
- 缺点：不是懒加载；不能继承其他类（已隐式继承 `Enum`）。
- 详见第 11 章面试重点“枚举实现单例”。

### Q10：反射和序列化如何破坏单例？如何防御？【中频】

- **反射破坏**：

```java
Constructor<Singleton> c = Singleton.class.getDeclaredConstructor();
c.setAccessible(true);               // 突破 private
Singleton s2 = c.newInstance();      // 得到一个新对象
```

  防御：在私有构造器中判断实例已存在就抛异常（对饿汉式、静态内部类有效；对懒汉式，如果反射先于 `getInstance()` 调用，仍可能被绕过）。最彻底的办法是用**枚举**。

- **序列化破坏**：单例类实现了 `Serializable`，反序列化时 `ObjectInputStream` 会通过反射新建对象，得到的不是原来的实例。
  防御：添加 `readResolve()` 方法，反序列化时会用它的返回值替换新建的对象：

```java
private Object readResolve() {
    return getInstance();
}
```

- 另外克隆也可能破坏单例：不要实现 `Cloneable`，或在 `clone()` 中返回单例 / 抛异常。

### （三）final

### Q11：final、finally、finalize 的区别？【高频】

| 名称 | 类型 | 作用 |
| --- | --- | --- |
| `final` | 关键字（修饰符） | 修饰类（不能被继承）、方法（不能被重写）、变量（只能赋值一次） |
| `finally` | 关键字（异常处理） | 和 `try` 搭配，无论是否发生异常都会执行，常用于释放资源（详见第 12 章） |
| `finalize()` | `Object` 的方法 | 对象被 GC 回收前可能被调用一次，用于清理资源。执行时机不确定、甚至不保证执行，且影响 GC 性能。**JDK 9 起被标记为 `@Deprecated`，JDK 18（JEP 421）起标记为将要移除**，应改用 `try-with-resources` 或 `java.lang.ref.Cleaner`（JDK 9+） |

### Q12：final 修饰引用类型变量时，对象的内容能改吗？【高频】

- 能改。`final` 修饰引用类型时，**限制的是引用不能再指向别的对象**，对象内部的状态仍可以修改。

```java
final StringBuilder sb = new StringBuilder("a");
sb.append("b");                 // OK，对象内容改变
// sb = new StringBuilder();    // 编译错误，引用不能改变

final int[] arr = {1, 2, 3};
arr[0] = 100;                   // OK
```

- 想要真正不可变，需要设计不可变类（如 `String`）：类用 `final` 修饰、字段 `private final`、不提供 setter、对可变字段做防御性拷贝。

### Q13：final 还有哪些需要注意的点？【中频】

- `final` 成员变量必须初始化：普通 `final` 属性可在定义时、普通代码块、构造器中赋值；`static final` 属性只能在定义时或静态代码块中赋值（详见上文第 6.2 节）。
- `final` 类中的方法隐式不能被重写，所以没必要再加 `final`；`String`、`Integer` 等包装类都是 `final` 类。
- `static final` 修饰的基本类型 / `String` 字面量是**编译期常量**，访问它不会触发类初始化（见 Q4）。
- `abstract` 和 `final` 不能同时修饰类或方法（一个要求被继承/重写，一个禁止）。
- 多线程中，`final` 字段在构造器结束后对其他线程可见（JMM 对 `final` 字段的初始化安全保证），这是不可变对象线程安全的基础。

### （四）抽象类与接口

### Q14：抽象类和接口的区别？什么时候用哪个？【高频】

在上文第 8.7 节对比表的基础上，面试中还要答出版本变化和设计思想：

| 对比项 | 抽象类 | 接口 |
| --- | --- | --- |
| 构造器 | 有（供子类 `super()` 调用） | 没有 |
| 成员变量 | 任意 | 只能是 `public static final` 常量 |
| 方法 | 任意 | JDK 7 及以前：只有 `public abstract` 方法；**JDK 8**：增加 `default` 方法和 `static` 方法；**JDK 9**：增加 `private` 方法（含 `private static`） |
| 访问修饰符 | 任意 | 方法默认 `public`（`private` 方法除外） |
| 继承 | 单继承 | 类可实现多个接口，接口可 `extends` 多个接口 |
| 设计语义 | **is-a**，抽取子类的共性，代码复用 | **like-a / has-a 能力**，定义规范和契约 |

- **怎么选**：需要共享代码、状态（成员变量），且子类是同一类事物时用抽象类；只需定义能力 / 行为规范，或需要多重“继承”时用接口。实际开发中常见“接口 + 抽象类（骨架实现）+ 具体类”的组合，例如 `List` → `AbstractList` → `ArrayList`。

### Q15：接口能有构造器吗？抽象类呢？抽象类不能实例化，要构造器干什么？【高频】

- **接口没有构造器**：接口没有实例字段需要初始化，也不能被实例化。
- **抽象类有构造器**：虽然不能直接 `new`，但子类创建对象时要通过 `super(...)` 调用父类构造器，完成父类部分属性的初始化。
- `new 抽象类() { ... }` 并不是实例化抽象类，而是创建了一个匿名子类的对象（详见上文第 9.4.3 节）。

### Q16：JDK 8 的 default 方法有什么用？多个接口有同名 default 方法怎么办？【中频】

- **作用**：接口演进时**向后兼容**。例如 JDK 8 给 `Collection` 增加 `stream()`、给 `Iterable` 增加 `forEach()`，如果是抽象方法，所有已有实现类都会编译失败；用 `default` 方法提供默认实现就不会。
- **冲突规则**：
  1. **类优先**：父类中的方法优先于接口的 `default` 方法。
  2. **子接口优先**：更具体的接口胜出。
  3. 仍然冲突（两个无关接口有同签名的 `default` 方法）时，实现类**必须重写**该方法，可以用 `接口名.super.方法()` 指定调用哪一个：

```java
interface A { default void hi() { System.out.println("A"); } }
interface B { default void hi() { System.out.println("B"); } }
class C implements A, B {
    @Override
    public void hi() { A.super.hi(); }   // 必须重写，否则编译错误
}
```

- 接口的 `static` 方法**不会被实现类继承**，只能通过 `接口名.方法()` 调用。
- JDK 9 的 `private` 方法用来抽取多个 `default` 方法中的公共代码，又不暴露给实现类。

### Q17：什么是模板方法模式？JDK 或框架中有哪些应用？【中频】

- 定义：在父类（通常是抽象类）中定义算法的**骨架**（模板方法，常用 `final` 修饰防止被重写），把其中可变的步骤延迟到子类实现。依靠的是**动态绑定**。详见上文第 7.5 节。
- 常见应用：
  - `java.util.AbstractList`：`addAll`、`iterator` 等基于子类实现的 `get(int)`、`size()`；
  - `java.io.InputStream`：`read(byte[], int, int)` 基于抽象方法 `read()` 实现；
  - `javax.servlet.http.HttpServlet`：`service()` 根据请求方式分派到 `doGet()` / `doPost()`；
  - `AbstractQueuedSynchronizer`（AQS）：子类实现 `tryAcquire()` / `tryRelease()`；
  - Spring 中的 `JdbcTemplate`、`AbstractApplicationContext.refresh()` 等。
- 钩子方法（hook）：父类提供空实现或默认实现的方法，子类可选择性重写，用来影响模板流程。

### （五）内部类

### Q18：内部类有哪几种？静态内部类和成员内部类有什么区别？【高频】

四种：局部内部类、匿名内部类、成员内部类、静态内部类（对比详见上文第 9.7 节）。

静态内部类 vs 成员（非静态）内部类：

| 对比项 | 成员内部类 | 静态内部类 |
| --- | --- | --- |
| 是否持有外部类引用 | **持有**（编译器生成 `this$0` 字段） | **不持有** |
| 创建方式 | 必须先有外部类对象：`outer.new Inner()` | 不需要外部类对象：`new Outer.Inner()` |
| 访问外部类成员 | 所有成员（含实例成员） | 只能直接访问静态成员 |
| 能否定义静态成员 | JDK 16 之前只能定义 `static final` 常量；**JDK 16 起允许定义静态成员**（JEP 395） | 可以 |
| 典型应用 | 迭代器（如 `ArrayList` 中的 `Itr`） | `HashMap.Node`、Builder 模式、单例的 Holder |

- 能用静态内部类就优先用静态内部类，避免无意中持有外部类引用。

### Q19：为什么匿名内部类 / 局部内部类访问的局部变量必须是 final（或事实上 final）？【高频】

- **原因**：局部变量存储在方法的栈帧中，方法结束就销毁；而内部类对象可能在方法结束后依然存在（比如被作为回调保存起来或交给其他线程）。所以编译器的做法是：把用到的局部变量**复制一份**，通过构造器传进内部类，保存为内部类的字段（如 `val$x`）。
- 既然是一份拷贝，如果允许外面或里面任一方修改，两份数据就会不一致，产生歧义。所以 Java 要求这个变量不可改变。
- **版本差异**：JDK 7 及以前必须显式写 `final`；**JDK 8 起**只要变量是**事实上 final（effectively final）**，即初始化后从未被修改，就可以省略 `final`，但一旦修改就会编译报错。Lambda 表达式也遵循同样的规则。
- 访问外部类的**成员变量**没有这个限制，因为内部类是通过持有的外部类引用 `外部类.this` 去访问的。
- 需要在内部类中修改时，常见变通：使用数组 `int[] count = {0};`、`AtomicInteger` 或改成成员变量。

### Q20：内部类为什么可能导致内存泄漏？如何避免？【中频】

- **原因**：非静态内部类和匿名内部类的对象会**隐式持有外部类对象的引用**（`this$0`）。如果内部类对象的生命周期比外部类长（被静态变量引用、被线程池中长时间运行的任务持有、注册为监听器后未注销等），外部类对象就无法被 GC 回收。
- 典型场景：Android 中 `Activity` 里的非静态 `Handler` / 匿名 `Runnable`；把匿名内部类对象放进静态集合；“双括号初始化” `new HashMap<>() {{ put(...); }}` 会生成匿名子类并持有外部对象。
- **避免方法**：
  1. 不需要访问外部类实例时，改用**静态内部类**；
  2. 确实需要外部对象时，静态内部类 + `WeakReference` 持有外部对象；
  3. 在合适时机注销监听器、取消任务。
- 补充：**JDK 18 起**，javac 对没有使用外部类实例的内部类会省略 `this$0` 字段（JDK-8271623），但不能依赖这一点：只要内部类中用到了外部类的实例成员，就仍然会持有引用。

### Q21：内部类可以访问外部类的 private 成员，原理是什么？【中频】

- 内部类编译后是独立的 class 文件（如 `Outer$Inner.class`、`Outer$1.class`），在 JVM 看来是两个不同的类。
- **JDK 11 之前**：编译器在外部类中生成包级访问的合成方法（`access$000` 这类 synthetic 方法），内部类通过调用它们来读写私有成员。
- **JDK 11 起**（JEP 181，Nest-Based Access Control）：引入“嵌套类（nestmates）”概念，class 文件中记录 `NestHost` / `NestMembers` 属性，JVM 直接允许同一个嵌套组内的类互相访问私有成员，不再需要合成访问方法。

### （六）Lambda 与函数式接口

### Q22：什么是函数式接口？和 Lambda 有什么关系？【高频】

- **函数式接口**：**有且只有一个抽象方法**的接口（`default` 方法、`static` 方法，以及与 `Object` 中 `public` 方法同签名的抽象方法如 `equals` 都不计入）。例如 `Runnable`、`Comparator`、`Callable`。
- `@FunctionalInterface`（JDK 8）是可选的，加上后编译器会校验是否满足条件。
- **关系**：Lambda 表达式（JDK 8）本质上就是函数式接口的一个实例，**只能赋值给函数式接口类型**。可以把 Lambda 理解成“只有一个方法的匿名内部类”的简写。
- `java.util.function` 包中的四大核心函数式接口：

| 接口 | 抽象方法 | 说明 |
| --- | --- | --- |
| `Consumer<T>` | `void accept(T t)` | 消费型 |
| `Supplier<T>` | `T get()` | 供给型 |
| `Function<T, R>` | `R apply(T t)` | 函数型 |
| `Predicate<T>` | `boolean test(T t)` | 断言型 |

```java
// 匿名内部类
Comparator<String> c1 = new Comparator<String>() {
    @Override
    public int compare(String a, String b) { return a.length() - b.length(); }
};
// Lambda
Comparator<String> c2 = (a, b) -> a.length() - b.length();
// 方法引用
Comparator<String> c3 = Comparator.comparingInt(String::length);
```

### Q23：Lambda 和匿名内部类有什么区别？【中频】

| 对比项 | 匿名内部类 | Lambda |
| --- | --- | --- |
| 适用类型 | 接口、抽象类、普通类都可以 | **只能**是函数式接口 |
| 编译产物 | 生成独立的 `外部类$1.class` 文件 | 不生成单独的 class 文件，方法体被编译成外部类中的私有方法（`lambda$main$0`），运行时通过 `invokedynamic` + `LambdaMetafactory` 动态生成实现类 |
| `this` 含义 | 指匿名内部类对象自身 | 指**外部类**对象（Lambda 没有自己的 `this`） |
| 访问局部变量 | 必须是 final / 事实上 final | 同样必须是 final / 事实上 final |
| 是否持有外部引用 | 在实例方法中创建时通常持有外部对象（见 Q20） | 只有用到外部实例成员（或 `this`）时才捕获 |
| 状态 | 可以有自己的字段、多个方法 | 没有字段，只有一个方法体 |

### Q24：为什么 main 方法是 public static void？main 方法可以重载吗？【中频】

- `public`：JVM 在类外部调用它；`static`：调用时还没有对象，JVM 直接通过类名调用；`void`：返回值对 JVM 没有意义，退出码通过 `System.exit(int)` 指定；`String[] args`：接收命令行参数（详见上文第三节）。
- `main` 方法**可以重载**，但 JVM 只把 `public static void main(String[] args)`（或 `String... args`）作为程序入口。
- 补充：**JDK 21 起**以预览特性引入“实例 main 方法”（JEP 445），允许省略 `public static` 和参数，经过多轮预览后在 **JDK 25 正式发布**（JEP 512）。传统写法仍然是面试的标准答案。

---

## 本章重点回顾

- [ ] 类变量被所有对象共享，类加载时创建；推荐用 `类名.类变量名` 访问，要遵守访问权限。
- [ ] 静态方法只能访问静态成员，不能用 `this` / `super`；非静态方法可以访问所有成员。工具类的方法适合做成静态方法。
- [ ] `main` 方法为什么是 `public static void`，`args` 如何传参；`main` 中访问非静态成员需要先创建对象。
- [ ] 类加载的三种时机：`new` 对象、创建子类对象（父类先加载）、使用静态成员。
- [ ] 静态代码块只在类加载时执行一次；普通代码块每创建一个对象执行一次，只使用静态成员时不执行。
- [ ] 单个类创建对象的顺序：静态（代码块 + 属性，按定义顺序）→ 普通（代码块 + 属性，按定义顺序）→ 构造器。
- [ ] 有继承时的完整顺序：父静态 → 子静态 → 父普通 → 父构造器 → 子普通 → 子构造器；构造器中隐含 `super()` 和调用普通代码块。
- [ ] 单例三步：构造器私有化 → 类内部创建 static 对象 → 公共 static 方法返回；饿汉式类加载即创建（可能浪费），懒汉式用时创建（有线程安全问题）。
- [ ] `final` 修饰类（不能继承）、方法（不能重写）、属性（常量，必须初始化）、局部变量；静态 final 属性只能在定义时或静态代码块中赋值；`static final` 编译期常量不会导致类加载。
- [ ] 抽象类不能实例化；有抽象方法必须是抽象类；抽象方法不能用 `private` / `final` / `static`；子类必须实现所有抽象方法，除非自己也是抽象类。
- [ ] 模板设计模式：父类定义固定流程，抽象方法由子类实现，依靠动态绑定机制。
- [ ] 接口：不能实例化，方法默认 `public abstract`，属性默认 `public static final`；JDK8 起有 `default` 方法和静态方法；类可实现多个接口，接口可继承多个接口但不能继承类。
- [ ] 继承解决复用（is-a），接口解决设计规范（like-a），实现接口是对单继承的补充。
- [ ] 接口多态：多态参数、多态数组（配合 `instanceof` 向下转型）、多态传递。
- [ ] 四种内部类的定义位置、修饰符、作用域、访问方式；重名时用 `外部类名.this.成员`（静态内部类用 `外部类名.成员`）。
- [ ] 匿名内部类既是类也是对象，编译类型是接口/父类，运行类型是 `外部类$序号`；最常用的场景是当做实参直接传递。
