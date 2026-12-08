# 第 23 章 反射（Reflection）

> 本章是学习框架（Spring、MyBatis 等）的基础。核心问题只有一个：**程序在运行时，如何拿到一个类的全部信息，并用这些信息去创建对象、操作属性、调用方法？**
> 答案是：通过类的 `Class` 对象。

## 目录

1. [反射的引出：配置文件 + 开闭原则](#1-反射的引出配置文件--开闭原则)
2. [反射机制与 Java 程序的三个阶段](#2-反射机制与-java-程序的三个阶段)
3. [反射相关的主要类](#3-反射相关的主要类)
4. [反射的优缺点与调用优化](#4-反射的优缺点与调用优化)
5. [Class 类的特点](#5-class-类的特点)
6. [Class 类的常用方法](#6-class-类的常用方法)
7. [获取 Class 对象的六种方式](#7-获取-class-对象的六种方式)
8. [哪些类型有 Class 对象](#8-哪些类型有-class-对象)
9. [静态加载与动态加载、类加载时机](#9-静态加载与动态加载类加载时机)
10. [类加载的三个阶段](#10-类加载的三个阶段)
11. [通过反射获取类的结构信息](#11-通过反射获取类的结构信息)
12. [通过反射创建对象](#12-通过反射创建对象)
13. [通过反射访问属性](#13-通过反射访问属性)
14. [通过反射调用方法](#14-通过反射调用方法)
15. [课后作业](#15-课后作业)
16. [拓展：Java 程序操作 MySQL](#16-拓展java-程序操作-mysql)
17. [面试重点](#面试重点)
18. [本章重点回顾](#本章重点回顾)

---

## 1. 反射的引出：配置文件 + 开闭原则

### 概念/作用

需求：根据配置文件 `re.properties` 中指定的信息，创建对象并调用方法。

```properties
classfullpath=com.hspedu.Cat
method=cry
```

传统写法 `Cat cat = new Cat(); cat.hi();` 的问题：如果想改成调用 `cry()`，或者换成另一个类，**必须修改源码并重新编译**。

而从配置文件里读到的只是字符串 `"com.hspedu.Cat"`，`new classfullpath()` 这种写法根本不成立——**传统方式无法根据一个字符串去创建对象**。反射正好解决这个问题。

### 使用反射的写法

```java
// 1. 用 Properties 读取配置文件
Properties properties = new Properties();
properties.load(new FileInputStream("src\\re.properties"));
String classfullpath = properties.get("classfullpath").toString(); // "com.hspedu.Cat"
String methodName = properties.get("method").toString();           // "cry"

// 2. 反射
Class cls = Class.forName(classfullpath);   // (1) 加载类，返回 Class 类型的对象
Object o = cls.newInstance();               // (2) 创建该类的实例，o 的运行类型是 Cat
Method method1 = cls.getMethod(methodName); // (3) 得到方法对象：在反射中，方法也被视为对象（万物皆对象）
method1.invoke(o);                          // (4) 通过方法对象调用方法
```

输出：`招财猫 喵喵叫..`

### 细节与注意事项

1. 传统调用是 `对象.方法()`；反射调用是 `方法对象.invoke(对象)`，主语和宾语对调了。
2. 只要修改 `re.properties` 中的 `method=hi` / `method=cry`，就能切换调用的方法，**完全不用改源码**。
3. 这就是**开闭原则（OCP）**：对扩展开放，对修改关闭。不修改源码，只通过外部配置来控制程序行为。框架大量使用这种思路（例如 Spring 通过配置 / 注解中的类名创建 Bean）。
4. 路径 `"src\\re.properties"` 是相对于项目工作目录的 Windows 写法，macOS / Linux 下应写成 `"src/re.properties"`（`/` 在 Windows 下也能用）。

示例代码：`reflection/question/ReflectionQuestion.java`、`reflection/Reflection01.java`

---

## 2. 反射机制与 Java 程序的三个阶段

### 概念

1. 反射机制允许程序在执行期间借助 Reflection API 取得任何类的内部信息（成员变量、构造器、成员方法等），并能操作对象的属性和方法。反射在设计模式和框架底层都会用到。
2. **类加载完之后，在堆中会产生一个 `Class` 类型的对象（一个类只有一个 `Class` 对象），这个对象包含了类的完整结构信息。** 通过这个对象可以得到类的结构。这个对象就像一面镜子，透过镜子看到类的结构，所以形象地称之为“反射”。

### Java 程序在计算机中的三个阶段

```text
┌──────────────────┐   类加载器    ┌───────────────────────────┐            ┌──────────────────────┐
│ 1. 编译阶段       │  ClassLoader │ 2. Class 类阶段（加载阶段）│            │ 3. Runtime 运行阶段    │
│ Cat.java         │ ───────────> │ 堆中生成 Cat 的 Class 对象  │ ─────────> │ Cat cat = new Cat();  │
│   │ javac 编译    │   （体现反射）│  成员变量 Field[] fields   │            │ cat.hi();             │
│   v              │              │  构造器 Constructor[] cons │            │ cat 对象知道自己属于哪个 │
│ Cat.class 字节码  │              │  成员方法 Method[] ms      │            │ Class 对象             │
└──────────────────┘              └───────────────────────────┘            └──────────────────────┘
```

- **编译阶段**：`javac` 把 `Cat.java` 编译成 `Cat.class` 字节码文件（含属性、构造器、方法等信息）。
- **加载阶段**：类加载器把字节码加载进内存，在**方法区**存放类的字节码二进制数据（元数据），在**堆**中生成一个 `Class` 对象，把成员变量、构造器、方法分别当作对象（`Field`、`Constructor`、`Method`）来管理。
- **运行阶段**：`new Cat()` 创建对象，对象可以通过 `getClass()` 找到它对应的 `Class` 对象。拿到 `Class` 对象后，就可以创建对象、调用方法、操作属性。

### 反射机制可以完成的事

1. 在运行时判断任意一个对象所属的类；
2. 在运行时构造任意一个类的对象；
3. 在运行时得到任意一个类所具有的成员变量和方法；
4. 在运行时调用任意一个对象的成员变量和方法；
5. 生成动态代理。

---

## 3. 反射相关的主要类

| 类 | 代表 | 传统写法 | 反射写法 |
| --- | --- | --- | --- |
| `java.lang.Class` | 一个类，`Class` 对象表示某个类加载后在堆中的对象 | — | `Class.forName("...")` |
| `java.lang.reflect.Method` | 类的方法 | `对象.方法()` | `method.invoke(对象)` |
| `java.lang.reflect.Field` | 类的成员变量 | `对象.成员变量` | `field.get(对象)` / `field.set(对象, 值)` |
| `java.lang.reflect.Constructor` | 类的构造方法 | `new 类名(...)` | `constructor.newInstance(...)` |

```java
Field ageField = cls.getField("age");              // getField 不能得到私有属性
System.out.println(ageField.get(o));               // 10

Constructor constructor = cls.getConstructor();    // () 中指定构造器的参数类型，这里返回无参构造器
System.out.println(constructor);                   // public com.hspedu.Cat()

Constructor constructor2 = cls.getConstructor(String.class); // String.class 就是 String 类的 Class 对象
System.out.println(constructor2);                  // public com.hspedu.Cat(java.lang.String)
```

注意事项：

1. `getField` / `getMethod` / `getConstructor` 只能拿到 **public** 成员；要拿非 public 成员使用 `getDeclaredXxx`（见第 11 节）。
2. 获取有参构造器时，传入的是**参数类型的 `Class` 对象**，如 `String.class`、`int.class`。

示例代码：`reflection/Reflection01.java`

---

## 4. 反射的优缺点与调用优化

| | 说明 |
| --- | --- |
| 优点 | 可以动态地创建和使用对象（也是框架底层核心），使用灵活。没有反射机制，框架技术就失去底层支撑 |
| 缺点 | 使用反射基本是解释执行，对执行速度有影响 |

### 反射调用优化：关闭访问检查

1. `Method`、`Field`、`Constructor` 对象都有 `setAccessible()` 方法（它们都继承自 `AccessibleObject`）。
2. `setAccessible` 的作用是**启动和禁用访问安全检查的开关**。
3. 参数为 `true` 表示反射的对象在使用时**取消访问检查**，可以提高反射效率；为 `false` 表示执行访问检查。

```java
// m1：传统 cat.hi()
// m2：反射 hi.invoke(o)
// m3：反射 + 关闭访问检查
Method hi = cls.getMethod("hi");
hi.setAccessible(true);   // 在反射调用方法时，取消访问检查
for (int i = 0; i < 900000000; i++) {
    hi.invoke(o);
}
```

一般结论：传统调用最快，反射调用最慢，`setAccessible(true)` 后反射有一定提升（但仍比直接调用慢）。

注意事项：

1. 源码 `Reflection02.m1()` 中循环次数是 `90`，而 `m2`/`m3` 是 `900000000`，自己测试对比时应改成相同的次数才有意义。
2. 具体耗时与 JDK 版本有关：新版本 JVM 对频繁的反射调用会做优化（生成字节码访问器、JIT 内联），差距可能没有课程演示中那么大。
3. `setAccessible(true)` 还有一个更常用的作用：访问 private 成员（“暴破”，见第 12～14 节）。

示例代码：`reflection/Reflection02.java`

---

## 5. Class 类的特点

```java
Class cls1 = Class.forName("com.hspedu.Cat");
Class cls2 = Class.forName("com.hspedu.Cat");
System.out.println(cls1.hashCode()); // 与 cls2 相同
System.out.println(cls2.hashCode());
Class cls3 = Class.forName("com.hspedu.Dog");
System.out.println(cls3.hashCode()); // 不同
```

1. **`Class` 也是类**，因此也继承 `Object` 类。
2. **`Class` 类对象不是 new 出来的，而是系统创建的。** 无论是 `new Cat()` 还是 `Class.forName("com.hspedu.Cat")`，都是通过 `ClassLoader` 的 `loadClass()` 方法加载类、生成 `Class` 对象。
   - 老师 debug 的小细节：如果前面已经执行过 `new Cat()`，类已经加载，再执行 `Class.forName` 就不会再进入 `loadClass`。
3. **对于某个类的 `Class` 对象，在内存中只有一份，因为类只加载一次。**（上面 `cls1 == cls2`）
4. 每个类的实例都会记得自己是由哪个 `Class` 实例所生成（`对象.getClass()`）。
5. 通过 `Class` 对象可以完整地得到一个类的结构，通过一系列 API 完成。
6. **`Class` 对象存放在堆中。**
7. **类的字节码二进制数据存放在方法区**，有的地方称为类的元数据（包括方法代码、变量名、方法名、访问权限等）。（JDK 8 起方法区的实现是元空间 Metaspace。）

示例代码：`reflection/class_/Class01.java`

---

## 6. Class 类的常用方法

| 方法 | 作用 |
| --- | --- |
| `static Class forName(String name)` | 返回指定全类名对应的 `Class` 对象 |
| `Object newInstance()` | 调用无参构造器，返回该类的一个实例 |
| `getName()` | 返回全类名，如 `com.hspedu.Car` |
| `getSimpleName()` | 返回简单类名，如 `Car` |
| `getPackage()` | 返回 `Package` 对象，`getPackage().getName()` 得到包名 |
| `getSuperclass()` | 返回父类的 `Class` 对象 |
| `getInterfaces()` | 返回实现的接口 `Class[]` |
| `getClassLoader()` | 返回该类的类加载器 |
| `getField(name)` / `getFields()` | 返回 public 属性 |
| `getMethod(name, 参数类型...)` | 返回 public 方法 |
| `getConstructor(参数类型...)` | 返回 public 构造器 |

```java
Class<?> cls = Class.forName("com.hspedu.Car");   // <?> 表示不确定的 Java 类型
System.out.println(cls);                  // class com.hspedu.Car      —— 显示 cls 是哪个类的 Class 对象
System.out.println(cls.getClass());       // class java.lang.Class     —— cls 的运行类型
System.out.println(cls.getPackage().getName()); // com.hspedu
System.out.println(cls.getName());        // com.hspedu.Car
Car car = (Car) cls.newInstance();
Field brand = cls.getField("brand");
System.out.println(brand.get(car));       // 宝马
brand.set(car, "奔驰");
System.out.println(brand.get(car));       // 奔驰
for (Field f : cls.getFields()) {         // brand price color
    System.out.println(f.getName());
}
```

易错点：

1. `System.out.println(cls)` 输出的是“这是哪个类的 `Class` 对象”；`cls.getClass()` 输出的才是 `cls` 本身的类型 `java.lang.Class`。
2. `Class.newInstance()` 自 JDK 9 起已标记为过时（`@Deprecated`），推荐写法是 `cls.getDeclaredConstructor().newInstance()`。课程代码仍使用旧写法，原理相同。

示例代码：`reflection/class_/Class02.java`

---

## 7. 获取 Class 对象的六种方式

| 方式 | 写法 | 前提 / 应用场景 | 对应阶段 |
| --- | --- | --- | --- |
| 1. `Class.forName` | `Class.forName("com.hspedu.Car")` | 已知全类名，且类在类路径下；可能抛 `ClassNotFoundException`。**多用于配置文件**：读取类全路径，加载类 | 编译阶段（源码阶段，只有字符串） |
| 2. `类名.class` | `Car.class` | 已知具体的类，最安全可靠、性能最高。**多用于参数传递**，如 `getConstructor(String.class)` | 加载阶段（Class 类阶段） |
| 3. `对象.getClass()` | `car.getClass()` | 已有对象实例 | 运行阶段 |
| 4. 类加载器 | `car.getClass().getClassLoader().loadClass("com.hspedu.Car")` | 先得到类加载器，再加载类 | 类加载 |
| 5. 基本数据类型 | `int.class`、`char.class`、`boolean.class` … | 8 种基本类型 | — |
| 6. 包装类 `.TYPE` | `Integer.TYPE`、`Character.TYPE` … | 包装类对应的基本类型 | — |

```java
Class<?> cls1 = Class.forName("com.hspedu.Car");
Class cls2 = Car.class;
Class cls3 = car.getClass();
Class cls4 = car.getClass().getClassLoader().loadClass("com.hspedu.Car");
// cls1 ~ cls4 的 hashCode 相同 —— 其实是同一个对象

Class<Integer> integerClass = int.class;
Class<Integer> type1 = Integer.TYPE;
System.out.println(integerClass);                          // int
System.out.println(integerClass.hashCode() == type1.hashCode()); // true，int.class 和 Integer.TYPE 是同一个对象
```

易错点：

1. `int.class == Integer.TYPE` 为 `true`，但 `int.class == Integer.class` 为 `false`：`Integer.class` 表示包装类 `java.lang.Integer`，`int.class` 表示基本类型 `int`。
2. 补充：这几种方式对类“初始化”的影响不同。`Class.forName(name)` 会触发类的初始化（执行静态代码块）；`类名.class` 和 `classLoader.loadClass()` 只加载，不会触发初始化。这也是 JDBC 中要用 `Class.forName` 注册驱动的原因（驱动类的静态代码块完成注册）。

示例代码：`reflection/class_/GetClass_.java`

---

## 8. 哪些类型有 Class 对象

```java
Class<String> cls1 = String.class;              // 外部类（以及成员内部类、静态内部类、局部内部类、匿名内部类）
Class<Serializable> cls2 = Serializable.class;  // 接口
Class<Integer[]> cls3 = Integer[].class;        // 数组
Class<float[][]> cls4 = float[][].class;        // 二维数组
Class<Deprecated> cls5 = Deprecated.class;      // 注解
Class<Thread.State> cls6 = Thread.State.class;  // 枚举
Class<Long> cls7 = long.class;                  // 基本数据类型
Class<Void> cls8 = void.class;                  // void
Class<Class> cls9 = Class.class;                // Class 本身也是类
```

输出（部分）：

```text
class java.lang.String
interface java.io.Serializable
class [Ljava.lang.Integer;
class [[F
interface java.lang.Deprecated
class java.lang.Thread$State
long
void
class java.lang.Class
```

说明：数组的 `Class` 名称是 JVM 内部表示法，`[` 表示一维，`L...;` 表示引用类型，`F` 表示 `float`；注解本质上是一种接口，所以显示 `interface`。

示例代码：`reflection/class_/AllTypeClass.java`

---

## 9. 静态加载与动态加载、类加载时机

反射机制是 Java 实现动态语言特性的关键，也就是通过反射实现类的**动态加载**。

| | 静态加载 | 动态加载 |
| --- | --- | --- |
| 时机 | **编译时**加载相关的类 | **运行时**加载需要的类 |
| 类不存在时 | 编译就报错，依赖性太强 | 编译通过；只有运行到这行代码时才报错 |
| 典型写法 | `new Dog()` | `Class.forName("Person")` |

```java
switch (key) {
    case "1":
        Dog dog = new Dog();          // 静态加载：Dog 类不存在 → 编译直接失败（即使永远不走这个分支）
        break;
    case "2":
        Class cls = Class.forName("Person"); // 动态加载：Person 不存在也能编译；只有走到这里才抛 ClassNotFoundException
        break;
}
```

### 类加载的时机

1. 创建对象时（`new`）—— 静态加载
2. 子类被加载时，父类也会被加载 —— 静态加载
3. 调用类中的静态成员时 —— 静态加载（`System.out.println(B.num)` 也会导致类加载）
4. 通过反射 —— 动态加载

---

## 10. 类加载的三个阶段

```text
 xxx.class ──> ① 加载 Loading ──> ② 连接 Linking ──────────────────────> ③ 初始化 Initialization
              生成 Class 对象     验证 → 准备 → 解析                     执行 <clinit>()
              （JVM 完成）        （JVM 完成）                           （程序员可通过静态代码、静态变量赋值控制）
```

### ① 加载阶段

JVM 将字节码从不同的数据源（`.class` 文件、jar 包、甚至网络）转化为**二进制字节流**加载到内存中，在方法区存放类的元数据，并在堆中生成一个代表该类的 `java.lang.Class` 对象。

### ② 连接阶段

| 子阶段 | 作用 |
| --- | --- |
| 验证 | 确保 Class 文件的字节流包含的信息符合当前虚拟机的要求，且不会危害虚拟机安全。包括文件格式验证（是否以魔数 `0xCAFEBABE` 开头）、元数据验证、字节码验证和符号引用验证。可以用 `-Xverify:none` 关闭大部分验证，缩短类加载时间（新版本 JDK 已标记过时） |
| 准备 | JVM 为**静态变量**分配内存并进行**默认初始化**（`0`、`0L`、`null`、`false` 等），这些内存在方法区中分配 |
| 解析 | 虚拟机将常量池内的**符号引用替换为直接引用**（可以理解为把“名字”换成真正的内存地址） |

**准备阶段的重点（面试常问）：**

```java
class A {
    public int n1 = 10;              // 实例属性，不是静态变量 → 准备阶段不分配内存
    public static int n2 = 20;       // 静态变量 → 准备阶段分配内存，默认初始化为 0（不是 20！）
    public static final int n3 = 30; // static final 常量 → 一旦赋值就不变，准备阶段直接就是 30
}
```

`n2` 的值 20 要等到**初始化阶段**才赋上；`n3` 是编译期常量，在准备阶段就被赋值为 30。

### ③ 初始化阶段

1. 到初始化阶段，才真正开始执行类中定义的 Java 程序代码，此阶段是执行 `<clinit>()` 方法的过程。
2. `<clinit>()` 方法是由编译器**按语句在源文件中出现的顺序**，依次自动收集类中的所有**静态变量的赋值动作**和**静态代码块中的语句**，并进行**合并**。
3. 虚拟机会保证一个类的 `<clinit>()` 方法在多线程环境中被正确地**加锁、同步**。如果多个线程同时去初始化一个类，只有一个线程执行 `<clinit>()`，其他线程阻塞等待。

```java
class B {
    static {
        System.out.println("B 静态代码块被执行");
        num = 300;
    }
    static int num = 100;
    public B() { System.out.println("B() 构造器被执行"); }
}
```

分析 `new B()`：

1. 加载 B 类，生成 B 的 `Class` 对象；
2. 连接：准备阶段 `num = 0`；
3. 初始化：收集并合并为

   ```java
   clinit() {
       System.out.println("B 静态代码块被执行");
       num = 300;
       num = 100;   // 按源码顺序，后面的覆盖前面的 → num = 100
   }
   ```

4. 执行构造器。

输出：

```text
B 静态代码块被执行
B() 构造器被执行
```

若把 `static int num = 100;` 写在静态代码块前面，最终 `num` 就是 300。

**加载时的同步机制**：`ClassLoader.loadClass` 源码中有 `synchronized (getClassLoadingLock(name)) { ... }`，正因为有这个机制，才能保证某个类在内存中只有一份 `Class` 对象。

示例代码：`reflection/classload_/ClassLoad02.java`、`reflection/classload_/ClassLoad03.java`

---

## 11. 通过反射获取类的结构信息

### `java.lang.Class` 类的方法

| 方法 | 返回 | 范围 |
| --- | --- | --- |
| `getName()` | 全类名 | — |
| `getSimpleName()` | 简单类名 | — |
| `getFields()` | `Field[]` | 所有 **public** 属性，**包含本类及父类** |
| `getDeclaredFields()` | `Field[]` | **本类**中所有属性（任意修饰符），**不含父类** |
| `getMethods()` | `Method[]` | 所有 **public** 方法，**包含本类及父类**（一直到 `Object`） |
| `getDeclaredMethods()` | `Method[]` | **本类**中所有方法 |
| `getConstructors()` | `Constructor[]` | **本类**所有 public 构造器（构造器不继承，所以没有父类的） |
| `getDeclaredConstructors()` | `Constructor[]` | **本类**中所有构造器 |
| `getPackage()` | `Package` | 包信息 |
| `getSuperclass()` | `Class` | 父类信息 |
| `getInterfaces()` | `Class[]` | 接口信息 |
| `getAnnotations()` | `Annotation[]` | 注解信息 |

记忆口诀：**不带 Declared → 只要 public，但会往父类找；带 Declared → 不论修饰符，但只看本类。**

### `java.lang.reflect.Field` 类

| 方法 | 作用 |
| --- | --- |
| `getModifiers()` | 以 `int` 形式返回修饰符 |
| `getType()` | 以 `Class` 形式返回属性类型 |
| `getName()` | 返回属性名 |

### `java.lang.reflect.Method` 类

| 方法 | 作用 |
| --- | --- |
| `getModifiers()` | 以 `int` 形式返回修饰符 |
| `getReturnType()` | 以 `Class` 形式返回返回值类型 |
| `getName()` | 返回方法名 |
| `getParameterTypes()` | 以 `Class[]` 返回形参类型数组 |

### `java.lang.reflect.Constructor` 类

| 方法 | 作用 |
| --- | --- |
| `getModifiers()` | 以 `int` 形式返回修饰符 |
| `getName()` | 返回构造器名（全类名） |
| `getParameterTypes()` | 以 `Class[]` 返回形参类型数组 |

### getModifiers 的数值含义

规定：**默认（包访问）是 0，public 是 1，private 是 2，protected 是 4，static 是 8，final 是 16**。多个修饰符时**相加**（本质是按位或）。

以测试类为例：

```java
class A { public String hobby; public void hi() {} public A() {} public A(String name) {} }
interface IA {}  interface IB {}

@Deprecated
class Person extends A implements IA, IB {
    public String name;          // 1
    protected static int age;    // 4 + 8 = 12
    String job;                  // 0
    private double sal;          // 2

    public Person() {}
    public Person(String name) {}
    private Person(String name, int age) {}

    public void m1(String name, int age, double sal) {}  // 1
    protected String m2() { return null; }               // 4
    void m3() {}                                         // 0
    private void m4() {}                                 // 2
}
```

| 调用 | 结果 |
| --- | --- |
| `getFields()` | `name`、`hobby`（父类 A 的 public 属性） |
| `getDeclaredFields()` | `name`、`age`、`job`、`sal` |
| `getMethods()` | `m1`、`hi`，以及 `Object` 的 public 方法（`toString`、`equals`、`hashCode`、`wait`…） |
| `getDeclaredMethods()` | `m1`、`m2`、`m3`、`m4` |
| `getConstructors()` | `Person()`、`Person(String)` |
| `getDeclaredConstructors()` | 以上两个 + `private Person(String, int)` |
| `getSuperclass()` | `class com.hspedu.reflection.A` |
| `getInterfaces()` | `IA`、`IB` |
| `getAnnotations()` | `@java.lang.Deprecated`（具体格式随 JDK 版本略有不同） |

注意事项：

1. `getDeclaredMethods()` / `getDeclaredFields()` 返回数组的**顺序没有保证**，不要依赖顺序。
2. `getAnnotations()` 只能拿到保留策略为 `RUNTIME` 的注解（`@Deprecated` 是 RUNTIME，所以能拿到；`@Override` 是 SOURCE，拿不到）。
3. 想判断修饰符而不是死记数字，可以用 `java.lang.reflect.Modifier.toString(mod)`、`Modifier.isStatic(mod)` 等工具方法。

示例代码：`reflection/ReflectionUtils.java`（JUnit 的 `api_01`、`api_02`）

---

## 12. 通过反射创建对象

### 方式

1. 调用类中 **public 无参构造器**：`Class.newInstance()`
2. 调用类中**指定构造器**：先 `getConstructor(参数类型...)` / `getDeclaredConstructor(参数类型...)` 拿到 `Constructor` 对象，再 `constructor.newInstance(实参...)`

### Class / Constructor 相关方法

| 方法 | 作用 |
| --- | --- |
| `Class.newInstance()` | 调用无参构造器，获取对应类的对象 |
| `Class.getConstructor(Class... clazz)` | 根据参数列表，获取对应的 **public** 构造器对象 |
| `Class.getDeclaredConstructor(Class... clazz)` | 根据参数列表，获取对应的**所有**构造器对象（含 private） |
| `Constructor.setAccessible(true)` | 暴破，允许访问 private 构造器 |
| `Constructor.newInstance(Object... obj)` | 调用构造器 |

```java
class User {
    private int age = 10;
    private String name = "韩顺平教育";
    public User() {}
    public User(String name) { this.name = name; }
    private User(int age, String name) { this.age = age; this.name = name; }
}

Class<?> userClass = Class.forName("com.hspedu.reflection.User");
// 1. public 无参构造器
Object o = userClass.newInstance();                                   // User [age=10, name=韩顺平教育]
// 2. public 有参构造器
Constructor<?> constructor = userClass.getConstructor(String.class);
Object hsp = constructor.newInstance("hsp");                          // User [age=10, name=hsp]
// 3. private 有参构造器
Constructor<?> constructor1 = userClass.getDeclaredConstructor(int.class, String.class);
constructor1.setAccessible(true);   // 暴破【暴力破解】：使用反射可以访问 private 构造器/方法/属性，反射面前都是纸老虎
Object user2 = constructor1.newInstance(100, "张三丰");               // User [age=100, name=张三丰]
```

易错点：

1. private 构造器用 `getConstructor` 拿不到，会抛 `NoSuchMethodException`；必须用 `getDeclaredConstructor`。
2. 拿到 private 构造器后不 `setAccessible(true)` 直接 `newInstance`，会抛 `IllegalAccessException`。
3. 参数类型要严格匹配：构造器参数是 `int` 就写 `int.class`，写成 `Integer.class` 会找不到。
4. 类没有无参构造器时，`Class.newInstance()` 会抛 `InstantiationException`。（这也是 JavaBean 必须提供无参构造器的原因之一，第 25 章 DBUtils 会用到。）
5. 暴破会破坏封装性，这正是反射“强大但危险”的一面。另外 JDK 9+ 有模块系统，对 JDK 内部类的非 public 成员暴破可能抛 `InaccessibleObjectException`，自定义类不受影响。

示例代码：`reflection/ReflecCreateInstance.java`

---

## 13. 通过反射访问属性

### 步骤

1. 根据属性名获取 `Field` 对象：`Field f = clazz.getDeclaredField(属性名);`
2. 如果是 private，暴破：`f.setAccessible(true);`
3. 访问：`f.set(o, 值);` / `f.get(o);`
4. **如果是静态属性，`set` 和 `get` 中的参数 `o` 可以写成 `null`**

```java
class Student {
    public int age;
    private static String name;
    public Student() {}
    public String toString() { return "Student [age=" + age + ", name=" + name + "]"; }
}

Class<?> stuClass = Class.forName("com.hspedu.reflection.Student");
Object o = stuClass.newInstance();          // o 的运行类型就是 Student

Field age = stuClass.getField("age");       // public 属性
age.set(o, 88);
System.out.println(o);                      // Student [age=88, name=null]
System.out.println(age.get(o));             // 88

Field name = stuClass.getDeclaredField("name"); // private static 属性
name.setAccessible(true);                   // 暴破
name.set(null, "老韩~");                     // static 属性，对象可以写 null
System.out.println(o);                      // Student [age=88, name=老韩~]
System.out.println(name.get(o));            // 老韩~
System.out.println(name.get(null));         // 老韩~ （要求 name 是 static）
```

注意事项：

1. 静态属性属于类、不属于某个对象，所以传 `null` 也能定位到它；**非静态属性传 `null` 会抛 `NullPointerException`**。
2. `field.get(o)` 返回 `Object`，基本类型会被自动装箱（如 `88` 返回 `Integer`）。
3. 修改 `static final` 常量通过反射通常不可行（会抛异常，或者因编译期常量内联而看不到效果），不要依赖。

示例代码：`reflection/ReflecAccessProperty.java`

---

## 14. 通过反射调用方法

### 步骤

1. 根据方法名和参数列表获取 `Method` 对象：`Method m = clazz.getDeclaredMethod(方法名, XX.class...);`
2. 获取对象：`Object o = clazz.newInstance();`
3. 如果是 private，暴破：`m.setAccessible(true);`
4. 调用：`Object returnValue = m.invoke(o, 实参列表...);`
5. **如果是静态方法，`invoke` 的第一个参数 `o` 可以写成 `null`**

```java
class Monster {}
class Boss {
    public int age;
    private static String name;
    public Boss() {}
    public Monster m1() { return new Monster(); }
    private static String say(int n, String s, char c) { return n + " " + s + " " + c; }
    public void hi(String s) { System.out.println("hi " + s); }
}

Class<?> bossCls = Class.forName("com.hspedu.reflection.Boss");
Object o = bossCls.newInstance();

// 1. public 方法：getMethod 和 getDeclaredMethod 都可以
Method hi = bossCls.getDeclaredMethod("hi", String.class);
hi.invoke(o, "韩顺平教育~");                         // hi 韩顺平教育~

// 2. private static 方法：需要暴破
Method say = bossCls.getDeclaredMethod("say", int.class, String.class, char.class);
say.setAccessible(true);
System.out.println(say.invoke(o, 100, "张三", '男'));  // 100 张三 男
System.out.println(say.invoke(null, 200, "李四", '女')); // 静态方法，可以传 null

// 3. 返回值
Object reVal = say.invoke(null, 300, "王五", '男');
System.out.println(reVal.getClass());               // class java.lang.String
Object reVal2 = bossCls.getDeclaredMethod("m1").invoke(o);
System.out.println(reVal2.getClass());              // class com.hspedu.reflection.Monster
```

细节：

1. **在反射中，如果方法有返回值，`invoke` 统一返回 `Object`，但它的运行类型和方法定义的返回类型一致。** 需要使用时向下转型。
2. 方法返回 `void` 时，`invoke` 返回 `null`。
3. 获取方法时，参数类型列表必须和方法定义一致（`int.class`、`char.class` 不能写成包装类）。
4. 被调用的方法内部抛出异常时，`invoke` 会把它包装成 `InvocationTargetException` 抛出，用 `getCause()` 可以拿到原始异常。

示例代码：`reflection/ReflecAccessMethod.java`

### 小结：私有、静态的统一规则

| 操作 | public | private | static |
| --- | --- | --- | --- |
| 获取 | `getXxx` 或 `getDeclaredXxx` | 只能 `getDeclaredXxx` | 按修饰符同左 |
| 使用前 | 直接用 | 先 `setAccessible(true)` | — |
| 对象参数 | 必须传对象 | 必须传对象 | 可以传 `null` |

---

## 15. 课后作业

### 作业 1：修改私有属性（`homework/Homework01.java`）

**题目**：定义 `PrivateTest` 类，有私有 `name` 属性，值为 `"hellokitty"`，提供公有 `getName()` 方法。利用 `Class` 类得到私有的 `name` 属性，修改它的值，并调用 `getName()` 打印。

**思路**：

1. `PrivateTest.class` 拿到 `Class` 对象（泛型写成 `Class<PrivateTest>`，`newInstance()` 就直接返回 `PrivateTest`，不用强转）；
2. `newInstance()` 创建对象；
3. `getDeclaredField("name")` 得到私有属性 → `setAccessible(true)` 暴破 → `set(obj, "天龙八部")`；
4. `getMethod("getName")`（public 方法，直接拿）→ `invoke(obj)`，输出 `name属性值=天龙八部`。

### 作业 2：反射操作 File 类（`homework/Homework02.java`）

**题目**：利用 `Class.forName` 得到 `File` 类的 `Class` 对象；在控制台打印 `File` 类的所有构造器；通过 `newInstance` 创建 `File` 对象，并创建 `E:\mynew.txt` 文件。

**思路**：

1. `Class.forName("java.io.File")`；
2. `getDeclaredConstructors()` 遍历打印（会包含 `File` 的 private 构造器）；
3. `getDeclaredConstructor(String.class)` 拿到 `public File(String pathname)`，`newInstance("e:\\mynew.txt")` 创建 `File` 对象；
4. `getMethod("createNewFile")` 拿到方法对象，`invoke(file)` 真正在磁盘上创建文件；`file.getClass()` 输出 `class java.io.File`。

注意：`new File(...)` 只是在内存中创建一个表示路径的对象，**调用 `createNewFile()` 才会真正创建文件**。路径 `e:\\mynew.txt` 是 Windows 写法，在 macOS 上需改成自己的路径。

---

## 16. 拓展：Java 程序操作 MySQL

`javamysql/JavaMysql.java` 是老师为第 25 章 JDBC 做的提前演示，正好体现了反射的应用：

```java
Class.forName("com.mysql.jdbc.Driver");   // 反射加载驱动类（其静态代码块会完成驱动注册）
Connection connection = DriverManager.getConnection("jdbc:mysql://localhost:3306/hsp_db02", "root", "hsp");
Statement statement = connection.createStatement();
statement.executeUpdate(sql);             // 可以执行 create / insert / drop 等 SQL
statement.close();
connection.close();
```

驱动类名以字符串形式给出，换成别的数据库只需换驱动类名和 URL，这和第 1 节“配置文件 + 反射”的思想完全一致。详细内容见第 25 章。

---

## 面试重点

> 本节按主题整理反射与类加载相关的常见面试题。【高频】表示几乎必问，【中频】表示常作为追问出现。正文已讲透的内容只给结论并注明“详见上文第 X 节”。
> 文中涉及版本差异的结论均注明 JDK 版本；标注“本机 JDK 21 实测”的结果是在 Temurin 21 上运行验证过的。

### 一、反射基础

### Q1：什么是反射？有哪些典型应用场景？【高频】

- **定义**：程序在**运行期**通过 `Class` 对象获取任意类的结构信息（构造器、字段、方法、注解、泛型签名等），并能动态创建对象、读写字段、调用方法的能力。核心入口是 `Class`，详见上文第 2、3 节。
- **典型场景**：
  - **Spring IoC**：根据 XML/注解中的类名用反射实例化 Bean，再通过 `Field.set` / setter 的 `Method.invoke` 完成依赖注入。
  - **动态代理 / AOP**：JDK 动态代理的 `InvocationHandler.invoke(proxy, method, args)` 里拿到的就是 `Method` 对象，最终 `method.invoke(target, args)`。
  - **注解解析**：Spring MVC 的 `@RequestMapping`、JUnit 的 `@Test`、Lombok 以外的大部分运行期注解，都靠 `getAnnotation` 读取。
  - **JDBC 驱动加载**：`Class.forName("com.mysql.cj.jdbc.Driver")` 触发驱动类初始化完成注册（见第 25 章）。
  - **ORM / 序列化**：MyBatis、Jackson、Gson 通过反射把结果集或 JSON 填充到 JavaBean。
  - **IDE / 调试工具**：代码提示、对象属性查看。

### Q2：反射的优缺点？【高频】

| 优点 | 缺点 |
| --- | --- |
| 运行期动态加载、动态调用，配合配置文件实现解耦（OCP），是框架的基础 | **性能开销**：方法查找、参数装箱和 `Object[]` 包装、访问检查、难以被 JIT 内联 |
| 可以访问编译期未知的类 | **破坏封装**：`setAccessible(true)` 可访问 private 成员，甚至破坏单例 |
| 统一处理各种类型（通用工具、序列化） | **绕过编译期检查**：方法名、字段名写错只有运行时才报错；可绕过泛型检查 |
| | 代码可读性差，重构工具难以追踪；在 JDK 9+ 模块系统下受访问限制 |

### Q3：获取 Class 对象有哪几种方式？有什么区别？【高频】

常用 4 种（另外基本类型 `int.class` 与 `Integer.TYPE` 共 6 种，详见上文第 7 节）：

| 方式 | 是否触发类初始化（执行 static 块） | 场景 |
| --- | --- | --- |
| `Class.forName("全类名")` | **会**（单参数版本默认 `initialize = true`） | 配置文件、驱动加载 |
| `类名.class` | **不会**，只加载 | 参数传递，如 `getMethod("m", String.class)` |
| `对象.getClass()` | 对象都 new 出来了，类早已初始化 | 已有实例时，获取**运行类型** |
| `classLoader.loadClass("全类名")` | **不会**，只加载（连链接都可能推迟） | 自定义类加载、延迟初始化 |

无论哪种方式，同一个类加载器下拿到的都是**同一个** `Class` 对象。

### Q4：`Class.forName` 和 `ClassLoader.loadClass` 的区别？【高频】

```java
// Class.forName 的重载
Class.forName(String name);                                        // 等价于下面 initialize = true，使用调用者的类加载器
Class.forName(String name, boolean initialize, ClassLoader loader);

// ClassLoader
protected Class<?> loadClass(String name, boolean resolve);       // public 的 loadClass(name) 传 resolve = false
```

| | `Class.forName(name)` | `ClassLoader.loadClass(name)` |
| --- | --- | --- |
| 初始化 | 执行 `<clinit>`（静态代码块、静态变量赋值） | 不初始化，只完成加载 |
| 类加载器 | 调用者所在类的类加载器（可通过三参数版本指定） | 当前这个 `ClassLoader` 实例 |
| 典型应用 | JDBC 注册驱动（依赖 static 块） | Spring 加载类时为了**延迟初始化**常用 `loadClass` 或 `forName(name, false, cl)` |

验证（本机 JDK 21 实测）：`ClassLoader.getSystemClassLoader().loadClass("R$C")` 不输出静态块内容，随后 `Class.forName("R$C")` 才输出。

### Q5：`getFields` 和 `getDeclaredFields`（以及 Method、Constructor 对应方法）的区别？【中频】

| 方法 | 访问修饰符 | 是否包含父类 |
| --- | --- | --- |
| `getFields()` / `getMethods()` | 只有 **public** | **包含**父类、父接口继承来的 public 成员 |
| `getDeclaredFields()` / `getDeclaredMethods()` | **所有**修饰符（含 private） | **只含本类**声明的，不含继承 |
| `getConstructors()` / `getDeclaredConstructors()` | 同上 | 构造器**不继承**，都只看本类 |

追问：想拿父类的 private 字段怎么办？—— 循环 `cls.getSuperclass()` 逐层调用 `getDeclaredFields()`（Spring 的 `ReflectionUtils.doWithFields` 就是这么做的）。详见上文第 11 节。

### Q6：`Class.newInstance()` 为什么被废弃？该用什么替代？【中频】

- `Class.newInstance()` 自 **JDK 9** 起标记 `@Deprecated`。原因：
  1. 只能调用**无参**构造器；
  2. 它会把构造器抛出的**任何异常（包括受检异常）原样抛出**，绕过了编译期的受检异常检查。
- 替代写法：

```java
Object o = cls.getDeclaredConstructor().newInstance();
// 构造器内部抛出的异常会被包装成 InvocationTargetException，可通过 getCause() 拿到原始异常
```

### Q7：反射能绕过泛型检查吗？运行期能拿到泛型信息吗？【中频】

- **能绕过**：泛型在编译后被**擦除**，`List<Integer>` 的 `add` 方法在字节码层面是 `add(Object)`：

```java
List<Integer> list = new ArrayList<>();
list.getClass().getMethod("add", Object.class).invoke(list, "str");
System.out.println(list); // [str]（本机 JDK 21 实测），取出时按 Integer 使用才会 ClassCastException
```

- **能部分拿到**：擦除的是“运行时对象的类型参数”，但**类、字段、方法签名上声明的泛型**会保存在 class 文件的 `Signature` 属性中，可以用 `Field.getGenericType()`、`Method.getGenericReturnType()`、`Class.getGenericSuperclass()` 得到 `ParameterizedType`。
- 应用：Gson 的 `new TypeToken<List<User>>(){}`、Jackson 的 `new TypeReference<List<User>>(){}` —— 利用**匿名子类**把泛型固化到父类签名里，再用 `getGenericSuperclass()` 读出来。

### 二、性能与安全

### Q8：反射为什么慢？如何优化？【高频】

**慢的原因**：

1. **查找开销**：`getMethod` / `getDeclaredField` 要按名字遍历成员，而且每次返回的都是 `Method` 的**拷贝**；
2. **调用开销**：参数要装进 `Object[]`，基本类型要装箱/拆箱，返回值要强转；
3. **访问检查**：每次 `invoke` 默认都要校验调用者是否有权限；
4. **JIT 难优化**：反射调用对 JIT 来说是“黑盒”，难以内联和逃逸分析。
5. 实现细节（版本相关）：JDK 8 中 `Method.invoke` 前 15 次走 `NativeMethodAccessorImpl`（JNI），超过阈值（`sun.reflect.inflationThreshold`，默认 15）后动态生成字节码访问器 `GeneratedMethodAccessorN`，这称为 **inflation** 机制；**JDK 18（JEP 416）** 起核心反射改为基于 `MethodHandle` 实现。

**优化手段**：

| 手段 | 说明 |
| --- | --- |
| **缓存** `Class`/`Method`/`Field`/`Constructor` | 最有效：查找只做一次，存到 static 字段或 `ConcurrentHashMap` 里（Spring、MyBatis 的 `Reflector` 都这样做） |
| `setAccessible(true)` | 关闭访问检查，有一定提升，详见上文第 4 节 |
| `MethodHandle` / `VarHandle`（JDK 7 / JDK 9） | 声明为 `static final` 时可被 JIT 当作常量内联，接近直接调用 |
| `LambdaMetafactory` 生成函数式接口实现 | 把反射调用转成普通接口调用 |
| 字节码生成（ReflectASM、ByteBuddy、CGLIB 的 FastClass） | 生成直接调用的类，绕开反射 |
| 热点路径避免反射 | 框架通常在启动时反射、运行时走缓存或生成的代码 |

### Q9：反射能修改 final 字段吗？【中频】

分情况（本机 JDK 21 实测）：

| 字段类型 | `setAccessible(true)` 后 `field.set` |
| --- | --- |
| 非 static 的 final 实例字段 | **可以修改**成功 |
| `static final` 字段 | 抛 `IllegalAccessException` |
| `record` 的字段（JDK 16 正式）、隐藏类（hidden class，JDK 15）的 final 字段 | 抛 `IllegalAccessException`，规定不可修改 |

注意：

1. **编译期常量会被内联**：`private final int x = 1;` 这种用常量表达式初始化的 final 字段，javac 会把读取处直接替换成 `1`。反射改了字段值，`field.get(a)` 得到 100，但 `a.getX()` 仍返回 1。对 `final Integer y = 2` 这种非编译期常量，修改后 getter 能看到新值。
2. 老技巧“反射去掉 `Field.modifiers` 的 FINAL 位再改 static final”在 **JDK 12+** 失效：`Field.class.getDeclaredField("modifiers")` 直接抛 `NoSuchFieldException`。
3. 趋势：**JDK 26（JEP 500，Prepare to Make Final Mean Final）** 起，通过深度反射修改 final 字段会发出警告，未来版本计划默认禁止。

### Q10：为什么 JDK 17 上 `setAccessible(true)` 访问 JDK 内部成员会报错？【中频】

- **JDK 9** 引入模块系统（JPMS），模块没有 `opens` 的包，外部不能做“深度反射”。
- JDK 9～15：默认 `--illegal-access=permit`，只打印警告；**JDK 16（JEP 396）** 默认改为 deny；**JDK 17（JEP 403）** 强封装，`--illegal-access` 选项失效。
- 结果：`String.class.getDeclaredField("value").setAccessible(true)` 抛 `java.lang.reflect.InaccessibleObjectException`（本机 JDK 21 实测）。
- 解决：启动参数 `--add-opens java.base/java.lang=ALL-UNNAMED`；或者自己的模块在 `module-info.java` 里 `opens` 对应包。这也是老版本框架升级 JDK 17 时最常见的报错之一。

### Q11：反射如何破坏单例？怎么防御？【高频】

```java
Constructor<Singleton> c = Singleton.class.getDeclaredConstructor();
c.setAccessible(true);                 // 暴破私有构造器
Singleton s2 = c.newInstance();        // 得到第二个实例，单例被破坏
```

防御方式：

1. **构造器中检查**：已有实例就抛异常。

   ```java
   private Singleton() {
       if (INSTANCE != null) throw new IllegalStateException("单例不允许重复创建");
   }
   ```

   局限：懒汉式下，若反射先于 `getInstance()` 调用，仍可能创建多个；用标志位也能被反射改回去。

2. **枚举单例（推荐，《Effective Java》）**：`Constructor.newInstance` 源码中判断目标是枚举就抛 `IllegalArgumentException: Cannot reflectively create enum objects`（本机 JDK 21 实测）。枚举还天然防止**反序列化**破坏单例。
3. 非枚举单例防反序列化：实现 `readResolve()` 返回 `INSTANCE`。

### 三、类加载

### Q12：类加载的过程（类的生命周期）是什么？【高频】

```text
加载 → 验证 → 准备 → 解析 → 初始化 → 使用 → 卸载
        └──── 连接（Linking）────┘
```

| 阶段 | 要点（详见上文第 10 节） |
| --- | --- |
| 加载 | ① 通过全限定名获取二进制字节流（来源可以是 jar、网络、动态生成）；② 把字节流代表的静态结构转为方法区（JDK 8+ 为元空间）的运行时数据结构；③ 在堆中生成 `java.lang.Class` 对象 |
| 验证 | 文件格式（魔数 `0xCAFEBABE`）、元数据、字节码、符号引用验证 |
| 准备 | 为**静态变量**分配内存并设**零值**；`static final` 编译期常量直接赋值 |
| 解析 | 符号引用 → 直接引用；JVM 规范允许解析在初始化**之后**再进行（支持运行期动态绑定） |
| 初始化 | 执行 `<clinit>()`，JVM 保证多线程下只执行一次（加锁） |

加载、验证、准备、初始化、卸载的**开始顺序**是确定的，但各阶段可以交叉进行。

### Q13：什么时候会触发类的初始化？什么是被动引用？【高频】

JVM 规范规定**有且只有**以下情况必须立即初始化（**主动引用**）：

1. 遇到 `new`、`getstatic`、`putstatic`、`invokestatic` 字节码指令：new 对象、读写静态字段（**编译期常量除外**）、调用静态方法；
2. 使用反射调用类时，如 `Class.forName(name)`；
3. 初始化一个类时，若父类还没初始化，先初始化父类（接口例外：子接口初始化不要求父接口初始化）；
4. 虚拟机启动时，包含 `main` 方法的主类；
5. `MethodHandle` 解析结果为 `REF_getStatic`、`REF_putStatic`、`REF_invokeStatic`、`REF_newInvokeSpecial` 时；
6. JDK 8+：接口定义了 `default` 方法时，实现类初始化前要先初始化该接口。

**被动引用**（不会触发初始化）的三个经典例子（本机 JDK 21 实测）：

```java
class P { static { System.out.println("P init"); } static int v = 1; static final int C = 2; }
class C extends P { static { System.out.println("C init"); } }

System.out.println(C.v);   // 只输出 P init：通过子类引用父类静态字段，只初始化父类
C[] arr = new C[3];        // 什么都不输出：数组类型由 JVM 直接创建，不初始化元素类型
System.out.println(P.C);   // 什么都不输出：编译期常量在编译时已放进调用方的常量池
```

### Q14：父子类的静态代码块、构造代码块、构造器执行顺序？【高频】

`new Son()` 时：

1. 父类静态变量赋值和静态代码块（按源码顺序）
2. 子类静态变量赋值和静态代码块（按源码顺序）
3. 父类实例变量赋值和普通代码块（按源码顺序）
4. 父类构造器
5. 子类实例变量赋值和普通代码块（按源码顺序）
6. 子类构造器

前两步对应类初始化 `<clinit>()`，只执行一次；后四步对应对象初始化 `<init>()`，每次 new 都执行。追问常见陷阱：父类构造器中调用被子类重写的方法，此时子类字段还是零值。

### Q15：Java 有哪些类加载器？JDK 9 前后有什么变化？【高频】

| JDK 8 及以前 | JDK 9 及以后 | 负责加载 |
| --- | --- | --- |
| **Bootstrap ClassLoader**（C++ 实现） | Bootstrap ClassLoader（仍由 JVM 实现） | JDK 8：`jre/lib/rt.jar` 等核心类库；JDK 9+：`java.base` 等核心模块 |
| **Extension ClassLoader**（`sun.misc.Launcher$ExtClassLoader`） | **Platform ClassLoader**（`jdk.internal.loader.ClassLoaders$PlatformClassLoader`） | JDK 8：`jre/lib/ext` 目录；JDK 9+：部分平台模块（如 `java.sql`） |
| **Application ClassLoader**（`sun.misc.Launcher$AppClassLoader`） | Application ClassLoader（`ClassLoaders$AppClassLoader`） | 用户 classpath（以及 module path 上的应用模块） |
| 自定义类加载器 | 自定义类加载器 | 用户指定来源 |

要点：

- Bootstrap 加载的类调用 `getClassLoader()` 返回 **`null`**（`String.class.getClassLoader()` 为 null）。
- JDK 9 **移除了扩展机制**（`jre/lib/ext`、`java.ext.dirs`），Platform 和 App 类加载器也**不再继承 `URLClassLoader`**，以前把 `getSystemClassLoader()` 强转成 `URLClassLoader` 的代码会抛 `ClassCastException`。
- 本机 JDK 21 输出：`AppClassLoader` 的 parent 是 `PlatformClassLoader`，再往上是 `null`（Bootstrap）。
- JDK 9+ 的委派也有调整：Platform/App 加载器收到请求时，会先看这个包属于哪个已命名模块，直接交给负责该模块的加载器。

### Q16：什么是双亲委派模型？有什么好处？【高频】

**原理**：类加载器收到加载请求时，先**委派给父加载器**，父加载器无法完成（在自己的搜索范围找不到）时，子加载器才自己尝试加载。这里的“父子”是**组合关系**（`parent` 字段），不是继承。

`ClassLoader.loadClass` 核心源码（简化）：

```java
protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
    synchronized (getClassLoadingLock(name)) {
        Class<?> c = findLoadedClass(name);          // 1. 已经加载过就直接返回
        if (c == null) {
            try {
                if (parent != null) {
                    c = parent.loadClass(name, false); // 2. 委派给父加载器
                } else {
                    c = findBootstrapClassOrNull(name); // 父为 null 表示委派给 Bootstrap
                }
            } catch (ClassNotFoundException e) { }
            if (c == null) {
                c = findClass(name);                  // 3. 父加载器都找不到，自己加载
            }
        }
        if (resolve) resolveClass(c);
        return c;
    }
}
```

**好处**：

1. **避免重复加载**：父加载器加载过的类，子加载器不会再加载一遍，保证同一个类只有一份 `Class`。
2. **安全，防止核心 API 被篡改**：自己写一个 `java.lang.String` 放在 classpath，请求会委派到 Bootstrap，加载的永远是 JDK 的 `String`。即使自定义类加载器绕开委派，`defineClass` 也会对 `java.*` 包名抛 `SecurityException: Prohibited package name`。
3. 补充：**类的唯一性 = 类加载器 + 全限定名**。同一个 class 文件被两个不同的类加载器加载，得到的是两个不同的类，相互强转会 `ClassCastException`。

### Q17：如何打破双亲委派？有哪些典型案例？【高频】

打破方式：**重写 `loadClass`**，改变“先父后子”的顺序（只重写 `findClass` 不会打破委派）。

| 案例 | 为什么要打破 | 做法 |
| --- | --- | --- |
| **SPI 机制（JDBC、JNDI 等）** | `DriverManager`、`ServiceLoader` 在核心类库中由 Bootstrap 加载，但具体实现（如 `com.mysql.cj.jdbc.Driver`）在 classpath 上，Bootstrap 看不到（父加载器需要“反向”加载子加载器的类） | **线程上下文类加载器**：`ServiceLoader.load(Driver.class)` 内部用 `Thread.currentThread().getContextClassLoader()`（默认是 App 类加载器）去加载实现类 |
| **Tomcat** | 同一个容器中多个 Web 应用可能依赖同一个库的不同版本，需要**隔离**；同时容器自身的类也要与应用隔离 | 每个 Web 应用一个 `WebappClassLoader`，**先自己加载 `/WEB-INF/classes` 和 `/WEB-INF/lib`**，找不到再委派父加载器（但 JRE 核心类仍会先交给上层，防止覆盖） |
| **OSGi / 热部署** | 模块化热插拔，需要网状的委派关系 | 每个 Bundle 一个类加载器，按导入导出规则互相委派 |
| JDK 1.2 之前的代码 | 历史原因，双亲委派是 JDK 1.2 才引入的 | 早期自定义加载器直接重写 `loadClass` |

### Q18：如何自定义类加载器？有什么用途？【中频】

继承 `ClassLoader`，**重写 `findClass`**（保持双亲委派），在里面读取字节码并调用 `defineClass`：

```java
public class MyClassLoader extends ClassLoader {
    private final Path root;
    public MyClassLoader(Path root) { this.root = root; }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        Path file = root.resolve(name.replace('.', '/') + ".class");
        try {
            byte[] bytes = Files.readAllBytes(file);
            // 这里可以先解密 bytes
            return defineClass(name, bytes, 0, bytes.length);
        } catch (IOException e) {
            throw new ClassNotFoundException(name, e);
        }
    }
}

Class<?> cls = new MyClassLoader(Path.of("D:/classes")).loadClass("com.hspedu.Cat");
```

用途：从网络、数据库等非标准来源加载类；**字节码加密/解密**防反编译；**热部署**（每次用新的类加载器加载新版本）；**类隔离**（插件化、中间件隔离依赖冲突）。

### Q19：类什么时候会被卸载？【中频】

同时满足三个条件，类才**可能**在 GC 时被卸载：

1. 该类的所有实例都已被回收；
2. 加载该类的 `ClassLoader` 实例已被回收；
3. 该类的 `Class` 对象没有在任何地方被引用（无法通过反射访问）。

推论：Bootstrap、Platform、App 类加载器在 JVM 运行期间一直存在，它们加载的类**基本不会卸载**；只有自定义类加载器加载的类才可能被卸载（热部署的基础）。大量动态生成类且类加载器不释放，会导致元空间（JDK 8+，`Metaspace`）OOM。

### 四、代理与框架

### Q20：JDK 动态代理和 CGLIB 有什么区别？Spring 用哪个？【高频】

| | JDK 动态代理 | CGLIB |
| --- | --- | --- |
| 原理 | 运行期生成一个 `extends Proxy implements 目标接口` 的类，方法调用转发到 `InvocationHandler.invoke` | 基于 ASM 生成目标类的**子类**，重写方法，调用转发到 `MethodInterceptor.intercept` |
| 前提 | 目标类**必须实现接口**（只能代理接口中的方法） | 不需要接口，但**不能代理 `final` 类和 `final`/`private`/`static` 方法** |
| 依赖 | JDK 自带 `java.lang.reflect.Proxy` | 第三方库（Spring 内置了重新打包的 `org.springframework.cglib`） |
| 性能 | 早期 JDK 下比 CGLIB 慢，JDK 8 以后两者差距已经不大，不应作为选型主要依据 | 生成代理类较慢，调用时可用 FastClass 避免反射 |

```java
UserService proxy = (UserService) Proxy.newProxyInstance(
        target.getClass().getClassLoader(),
        target.getClass().getInterfaces(),
        (p, method, args) -> {
            System.out.println("before " + method.getName());
            Object result = method.invoke(target, args);   // 反射调用目标方法
            System.out.println("after");
            return result;
        });
```

**Spring AOP 的选择**：Spring Framework 默认规则是目标实现了接口用 JDK 动态代理，否则用 CGLIB；**Spring Boot 2.x 起** `spring.aop.proxy-target-class` 默认为 `true`，即默认使用 CGLIB。另外，原版 cglib 项目已停止维护，新项目通常使用 ByteBuddy。

### Q21：Spring IoC 是怎么用反射创建和注入 Bean 的？【中频】

简化流程（对应本章第 1 节“配置文件 + 反射”的思想）：

1. 读取 XML 或扫描 `@Component` 等注解，把类名、作用域、属性等信息封装为 `BeanDefinition`；
2. 根据类名 `Class.forName` / `ClassLoader.loadClass` 得到 `Class`；
3. 推断构造器，`constructor.newInstance(args)` 实例化；
4. 依赖注入：`@Autowired` 字段用 `field.setAccessible(true)` + `field.set(bean, dep)`；setter 注入用 `method.invoke(bean, dep)`；
5. 执行 `@PostConstruct`（反射调用）、`BeanPostProcessor`，需要 AOP 时在这里生成代理对象。

### Q22：如何用“注解 + 反射”实现一个简单框架？【中频】

以“模拟 JUnit 执行带 `@MyTest` 的方法”为例：

```java
@Retention(RetentionPolicy.RUNTIME)   // 关键：必须保留到运行期，反射才能读到
@Target(ElementType.METHOD)
@interface MyTest { }

public class MiniJUnit {
    public static void run(Class<?> cls) throws Exception {
        Object o = cls.getDeclaredConstructor().newInstance();
        for (Method m : cls.getDeclaredMethods()) {
            if (m.isAnnotationPresent(MyTest.class)) {
                m.setAccessible(true);
                try {
                    m.invoke(o);
                    System.out.println(m.getName() + " 通过");
                } catch (InvocationTargetException e) {      // 测试方法内部抛出的异常
                    System.out.println(m.getName() + " 失败：" + e.getCause());
                }
            }
        }
    }
}
```

要点：

- `@Retention` 有 `SOURCE`（如 `@Override`，编译后丢弃）、`CLASS`（默认值，保留在 class 文件但运行期读不到）、`RUNTIME` 三种，**只有 `RUNTIME` 能被反射读取**。
- `getDeclaredMethods()` 返回的顺序**不保证**与源码顺序一致，框架需要排序时要自己处理。
- 同样的套路可以实现简易的依赖注入（`@MyAutowired` 字段 + `field.set`）、ORM 映射（`@Table`/`@Column` + 字段名拼 SQL）、参数校验（`@NotNull` + `field.get` 判空）。

---

## 本章重点回顾

- [ ] 反射的引出：根据配置文件中的字符串创建对象、调用方法，符合开闭原则（OCP）。
- [ ] 类加载后在**堆**中生成唯一的 `Class` 对象，类的字节码二进制数据（元数据）在**方法区**；`Class` 对象由系统创建、每个类只加载一次。
- [ ] Java 程序三阶段：编译阶段 → Class 类阶段（加载）→ 运行阶段。
- [ ] 反射四大类：`Class`、`Method`、`Field`、`Constructor`；调用写法：`method.invoke(o)`、`field.get(o)`、`constructor.newInstance()`。
- [ ] 反射缺点是慢（解释执行），可用 `setAccessible(true)` 关闭访问检查优化。
- [ ] 获取 `Class` 对象的六种方式：`Class.forName`（配置文件）、`类名.class`（参数传递）、`对象.getClass()`（有对象）、类加载器、`int.class`、`Integer.TYPE`；`int.class == Integer.TYPE`。
- [ ] 外部类、内部类、接口、数组、注解、枚举、基本类型、`void` 都有 `Class` 对象。
- [ ] 静态加载（编译时，`new`）vs 动态加载（运行时，反射）；类加载时机：new、子类加载、使用静态成员、反射。
- [ ] 类加载三阶段：加载 → 连接（验证、准备、解析）→ 初始化。
- [ ] 准备阶段：静态变量默认初始化（`static int n2 = 20` → 0），`static final` 常量直接赋值（30），实例变量不分配。
- [ ] 初始化阶段执行 `<clinit>()`：按源码顺序合并静态变量赋值和静态代码块，JVM 保证加锁同步。
- [ ] `getXxx` 只要 public 且包含父类；`getDeclaredXxx` 本类所有修饰符；构造器不继承。
- [ ] `getModifiers()`：默认 0、public 1、private 2、protected 4、static 8、final 16，组合相加。
- [ ] 访问 private 成员：`getDeclaredXxx` + `setAccessible(true)`（暴破）。
- [ ] 静态属性 / 静态方法：`set`/`get`/`invoke` 的对象参数可以传 `null`。
- [ ] `invoke` 返回 `Object`，运行类型与方法声明的返回类型一致；`void` 方法返回 `null`。
