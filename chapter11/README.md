# 第 11 章 枚举和注解 学习笔记

本章内容：

1. 枚举：自定义类实现枚举、`enum` 关键字实现枚举、枚举的细节、`Enum` 类常用方法、枚举实现接口
2. 注解：`@Override`、`@Deprecated`、`@SuppressWarnings` 三个基本注解，以及元注解
3. 本章作业（同时复习第 10 章的静态成员、抽象类、接口、内部类）

---

## 一、枚举

### 1.1 引出：为什么需要枚举

需求：创建季节（`Season`）对象，请设计并完成。

```java
class Season {
    private String name;
    private String desc;
    public Season(String name, String desc) { ... }
    // getter / setter ...
}

Season spring = new Season("春天", "温暖");
Season winter = new Season("冬天", "寒冷");
Season summer = new Season("夏天", "炎热");
Season autumn = new Season("秋天", "凉爽");
autumn.setDesc("非常的热..");            // 可以随意修改
Season other = new Season("红天", "~~~"); // 可以随意创建第五个季节
```

问题：季节的值（对象）是**固定的四个**，不会有更多，但上面的设计**不能体现季节是固定的四个对象**，外部可以随意 `new`，也可以随意修改属性。

**枚举**（enumeration，简写 enum）：枚 = 一个一个，举 = 例举。即**把具体的对象一个一个例举出来的类，就称为枚举类**。枚举是一组常量的集合，属于一种特殊的类，里面只包含一组有限的特定对象。

示例代码：`enum_/Enumeration01.java`

枚举的两种实现方式：

1. 自定义类实现枚举
2. 使用 `enum` 关键字实现枚举

### 1.2 自定义类实现枚举

步骤：

1. **构造器私有化**，目的是防止外部直接 `new`。
2. **去掉 `setXxx` 方法**，防止属性被修改（枚举对象的值通常为只读），可以保留 `getXxx`。
3. 在类内部**直接创建固定的对象**。
4. 对外暴露对象：使用 `public static final` 修饰（`final` 是优化，防止对象引用被修改）。

```java
class Season {
    private String name;
    private String desc;

    // 定义了四个对象，固定
    public static final Season SPRING = new Season("春天", "温暖");
    public static final Season WINTER = new Season("冬天", "寒冷");
    public static final Season AUTUMN = new Season("秋天", "凉爽");
    public static final Season SUMMER = new Season("夏天", "炎热");

    private Season(String name, String desc) {   // 构造器私有化
        this.name = name;
        this.desc = desc;
    }
    public String getName() { return name; }     // 只提供 getter
    public String getDesc() { return desc; }

    @Override
    public String toString() {
        return "Season{name='" + name + "', desc='" + desc + "'}";
    }
}

System.out.println(Season.AUTUMN);   // Season{name='秋天', desc='凉爽'}
System.out.println(Season.SPRING);   // Season{name='春天', desc='温暖'}
```

小结（自定义枚举的特点）：

1. 构造器私有化；
2. 本类内部创建一组对象；
3. 对外暴露对象（通过为对象添加 `public static final` 修饰符）；
4. 可以提供 `get` 方法，但不要提供 `set` 方法。

示例代码：`enum_/Enumeration02.java`

### 1.3 使用 enum 关键字实现枚举

```java
enum Season2 {
    // 常量名(实参列表)
    SPRING("春天", "温暖"), WINTER("冬天", "寒冷"), AUTUMN("秋天", "凉爽"),
    SUMMER("夏天", "炎热")/*, What*/;

    private String name;
    private String desc;

    private Season2() { }                         // 无参构造器
    private Season2(String name, String desc) {
        this.name = name;
        this.desc = desc;
    }
    public String getName() { return name; }
    public String getDesc() { return desc; }

    @Override
    public String toString() {
        return "Season{name='" + name + "', desc='" + desc + "'}";
    }
}
```

和自定义实现的对应关系与写法规则：

1. 使用关键字 **`enum` 替代 `class`**。
2. `public static final Season SPRING = new Season("春天", "温暖");` 直接写成 **`SPRING("春天", "温暖")`**，含义是 `常量名(实参列表)`，括号中的实参决定调用哪个构造器。
3. 如果有多个常量（对象），使用 **`,` 号间隔**，最后一个用 `;` 结束。
4. 使用 `enum` 实现枚举，要求**把定义的常量对象写在最前面**（类体的第一行）。
5. 如果使用**无参构造器**创建常量对象，则**实参列表和小括号都可以省略**，例如 `What` 等价于 `What()`。

示例代码：`enum_/Enumeration03.java`

### 1.4 enum 关键字实现枚举的注意事项（底层原理）

1. 用 `enum` 关键字开发一个枚举类时，**默认会继承 `java.lang.Enum` 类**，而且这个枚举类是一个 **`final` 类**。用 `javap` 反编译 `Season2.class` 可以看到类似：

   ```java
   final class Season2 extends java.lang.Enum<Season2> {
       public static final Season2 SPRING;
       public static final Season2 WINTER;
       public static final Season2 AUTUMN;
       public static final Season2 SUMMER;
       public static Season2[] values();
       public static Season2 valueOf(java.lang.String);
       ...
       static {};
   }
   ```

2. 传统写法 `public static final Season2 SPRING = new Season2("春天", "温暖");` 简化成 `SPRING("春天", "温暖")`，这里必须知道它调用的是哪个构造器。
3. 使用无参构造器创建枚举对象时，实参列表和小括号都可以省略。
4. 有多个枚举对象时，用 `,` 间隔，最后有一个 `;` 结尾。
5. **枚举对象必须放在枚举类的行首**。
6. 枚举类的构造器只能是 `private` 的（不写修饰符时默认就是 `private`），外部不能 `new` 枚举对象。

### 1.5 枚举练习

**练习 1**：下面代码是否正确？输出什么？

```java
enum Gender2 {
    BOY, GIRL;     // 调用的是无参构造器
}

Gender2 boy = Gender2.BOY;     // OK
Gender2 boy2 = Gender2.BOY;    // OK
System.out.println(boy);       // BOY
System.out.println(boy2 == boy);  // true
```

解释：

- `BOY, GIRL` 相当于调用了 `Gender2` 的无参构造器创建了两个对象（没有自定义构造器时，有默认的私有无参构造器）。
- 输出 `boy` 本质是调用 `Gender2` 的父类 `Enum` 的 `toString()`，源码是：

  ```java
  public String toString() {
      return name;
  }
  ```

  所以输出的是常量名 `BOY`。
- 枚举对象是 `static final` 的，`boy` 和 `boy2` 指向同一个对象，所以 `==` 为 `true`。

示例代码：`enum_/EnumExercise01.java`

**练习 2**：声明 `Week` 枚举类，包含星期一至星期日的定义（`MONDAY` … `SUNDAY`），使用 `values()` 返回所有枚举对象的数组并遍历输出中文名。

```java
enum Week {
    MONDAY("星期一"), TUESDAY("星期二"), WEDNESDAY("星期三"), THURSDAY("星期四"),
    FRIDAY("星期五"), SATURDAY("星期六"), SUNDAY("星期日");
    private String name;
    private Week(String name) { this.name = name; }
    @Override
    public String toString() { return name; }   // 重写 toString 输出中文名
}

Week[] weeks = Week.values();
System.out.println("===所有星期的信息如下===");
for (Week week : weeks) {
    System.out.println(week);
}
```

输出：

```
===所有星期的信息如下===
星期一
星期二
...
星期日
```

示例代码：`enum_/EnumExercise02.java`

### 1.6 Enum 类的常用方法

使用 `enum` 关键字时会隐式继承 `Enum` 类，所以可以使用 `Enum` 类的相关方法：

| 方法 | 作用 |
| --- | --- |
| `toString()` | `Enum` 类已重写，返回当前对象名（常量名）。子类可以重写，用于返回对象的属性信息 |
| `name()` | 返回当前对象名（常量名），子类中不能重写（`final` 方法） |
| `ordinal()` | 返回当前对象的位置号（次序/编号），**默认从 0 开始** |
| `values()` | 返回当前枚举类中所有的常量，类型是 `枚举类[]`（编译器生成的静态方法，反编译可以看到） |
| `valueOf(String)` | 将字符串转换成枚举对象，要求字符串**必须为已有的常量名**，否则报异常（`IllegalArgumentException`） |
| `compareTo(E o)` | 比较两个枚举常量，比较的是**编号**，返回 `自己的编号 - 参数的编号` |

```java
Season2 autumn = Season2.AUTUMN;

System.out.println(autumn.name());       // AUTUMN
System.out.println(autumn.ordinal());    // 2   （SPRING=0, WINTER=1, AUTUMN=2, SUMMER=3）

Season2[] values = Season2.values();
for (Season2 season : values) {          // 增强 for
    System.out.println(season);
}

Season2 autumn1 = Season2.valueOf("AUTUMN");
System.out.println("autumn1=" + autumn1);
System.out.println(autumn == autumn1);   // true，是同一个对象

System.out.println(Season2.AUTUMN.compareTo(Season2.SUMMER));   // 2 - 3 = -1
```

`valueOf` 执行流程：根据传入的 `"AUTUMN"` 到 `Season2` 的枚举对象中查找，找到就返回，找不到就报错。

`compareTo` 源码核心：

```java
public final int compareTo(E o) {
    ...
    return self.ordinal - other.ordinal;
}
```

**补充：增强 for 循环**

```java
int[] nums = {1, 2, 9};
// 执行流程：依次从 nums 数组中取出数据赋给 i，取完就退出 for
for (int i : nums) {
    System.out.println("i=" + i);
}
```

示例代码：`enum_/EnumMethod.java`

### 1.7 enum 实现接口

1. 使用 `enum` 关键字后，**就不能再继承其它类了**，因为 `enum` 会隐式继承 `Enum`，而 Java 是单继承机制。

   ```java
   // enum Season3 extends A { }   // 错误
   ```

2. 枚举类和普通类一样，**可以实现接口**，语法：`enum 类名 implements 接口1, 接口2 { }`

```java
interface IPlaying {
    public void playing();
}
enum Music implements IPlaying {
    CLASSICMUSIC;
    @Override
    public void playing() {
        System.out.println("播放好听的音乐...");
    }
}

Music.CLASSICMUSIC.playing();   // 播放好听的音乐...
```

示例代码：`enum_/EnumDetail.java`

### 1.8 枚举在 switch 中使用

`switch()` 中可以放入枚举对象，每个 `case` 后**直接写枚举类中定义的枚举对象名即可**（不需要写 `Color.`）：

```java
Color green = Color.GREEN;
switch (green) {
    case YELLOW:
        System.out.println("匹配到黄色");
        break;
    case BLACK:
        System.out.println("匹配到黑色");
        break;
    default:
        System.out.println("没有匹配到..");
}
```

示例代码：`homework/Homework08.java`

### 1.9 自定义枚举 vs enum 关键字

| 对比项 | 自定义类实现 | `enum` 关键字实现 |
| --- | --- | --- |
| 定义 | `class` | `enum` |
| 父类 | 默认 `Object`，可以继承其他类 | 隐式继承 `java.lang.Enum`，不能再继承其他类 |
| 是否 final | 需要自己控制 | 自动是 `final` 类 |
| 对象定义 | `public static final Season SPRING = new Season(...)` | `SPRING(...)`，必须写在行首 |
| 构造器 | 自己写成 `private` | 只能是 `private`（默认即 private） |
| 常用方法 | 需要自己写 | 自带 `name()`、`ordinal()`、`values()`、`valueOf()`、`compareTo()` 等 |
| 实现接口 | 可以 | 可以 |

---

## 二、注解

### 2.1 注解的理解

1. 注解（Annotation）也被称为**元数据（Metadata）**，用于修饰和解释包、类、方法、属性、构造器、局部变量等数据信息。
2. 和注释一样，**注解不影响程序逻辑**，但注解可以被编译或运行，相当于嵌入在代码中的补充信息。
3. 在 JavaSE 中，注解的使用目的比较简单，例如标记过时的功能、忽略警告等。在 JavaEE 中注解占据了更重要的角色，例如用来配置应用程序的切面，代替 JavaEE 旧版中所遗留的繁冗代码和 XML 配置等。

使用注解时要在其前面加 `@` 符号，并把该注解当成一个修饰符使用，用于修饰它支持的程序元素。

### 2.2 三个基本注解

| 注解 | 作用 |
| --- | --- |
| `@Override` | 限定某个方法，是重写父类方法，**该注解只能用于方法** |
| `@Deprecated` | 用于表示某个程序元素（类、方法等）已过时 |
| `@SuppressWarnings` | 抑制编译器警告 |

### 2.3 @Override

```java
class Father {
    public void fly() { System.out.println("Father fly..."); }
    public void say() { }
}
class Son extends Father {
    @Override
    public void fly() { System.out.println("Son fly...."); }
    @Override
    public void say() { }
}
```

解读：

1. `@Override` 注解放在 `fly` 方法上，表示子类的 `fly` 方法重写了父类的 `fly`。
2. 这里**如果没有写 `@Override`，仍然是重写了父类的 `fly`**。
3. 如果写了 `@Override`，**编译器就会去检查该方法是否真的重写了父类的方法**，如果确实重写了，则编译通过；如果没有构成重写，则**编译错误**。
4. `@Override` 的定义：

   ```java
   @Target(ElementType.METHOD)
   @Retention(RetentionPolicy.SOURCE)
   public @interface Override {
   }
   ```

   - `@interface` 不是 interface，而是表示这是一个**注解类**（JDK 5.0 之后加入）。
   - `@Target(ElementType.METHOD)` 说明只能修饰方法。
   - `@Target` 是修饰注解的注解，称为**元注解**。

使用说明：`@Override` 只能修饰方法，不能修饰其它类、包、属性等；它的价值在于语法校验。

示例代码：`annotation_/Override_.java`

### 2.4 @Deprecated

```java
@Deprecated
class A {
    @Deprecated
    public int n1 = 10;
    @Deprecated
    public void hi() { }
}

A a = new A();     // IDEA 中会显示删除线，但仍然可以使用
a.hi();
System.out.println(a.n1);
```

解读：

1. `@Deprecated` 修饰某个元素，表示该元素已经**过时**。
2. 即**不再推荐使用，但是仍然可以使用**。
3. 可以修饰方法、类、字段、包、参数等等，源码：

   ```java
   @Documented
   @Retention(RetentionPolicy.RUNTIME)
   @Target(value={CONSTRUCTOR, FIELD, LOCAL_VARIABLE, METHOD, PACKAGE, PARAMETER, TYPE})
   public @interface Deprecated {
   }
   ```

4. `@Deprecated` 可以做**版本升级过渡**使用：新版本提供了更好的替代方案后，把旧的标记为过时，而不是直接删除。

示例代码：`annotation_/Deprecated_.java`

### 2.5 @SuppressWarnings

当我们不希望看到某些警告的时候，可以使用 `@SuppressWarnings` 注解来抑制警告信息。

```java
@SuppressWarnings({"rawtypes", "unchecked", "unused"})
public class SuppressWarnings_ {
    public static void main(String[] args) {
        List list = new ArrayList();   // rawtypes：没有使用泛型
        list.add("jack");              // unchecked
        int i;                         // unused：变量未使用
        System.out.println(list.get(1));
    }
}
```

解读：

1. 在 `{""}` 中写入希望抑制（不显示）的警告类型。
2. 常用的警告类型：

   | 类型 | 含义 |
   | --- | --- |
   | `all` | 抑制所有警告 |
   | `boxing` | 抑制与装箱/拆箱相关的警告 |
   | `cast` | 抑制与强制转型相关的警告 |
   | `deprecation` | 抑制与使用过时元素相关的警告 |
   | `fallthrough` | 抑制与 `switch` 中遗漏 `break` 相关的警告 |
   | `rawtypes` | 抑制与使用 raw 类型（没有指定泛型）相关的警告 |
   | `unchecked` | 抑制与未检查的操作相关的警告 |
   | `unused` | 抑制与未使用的代码相关的警告 |
   | `serial` | 抑制可序列化类缺少 `serialVersionUID` 的警告 |

   （源码注释中还列了 `dep-ann`、`finally`、`hiding`、`incomplete-switch`、`javadoc`、`nls`、`null`、`resource`、`restriction`、`static-access`、`static-method`、`super`、`synthetic-access`、`sync-override`、`unqualified-field-access` 等，具体支持哪些取决于编译器/IDE。）

3. `@SuppressWarnings` 的**作用范围和放置的位置相关**。比如放在 `main` 方法上，抑制警告的范围就是 `main`；通常可以放在具体的语句、方法、类上。
4. 源码：

   ```java
   @Target({TYPE, FIELD, METHOD, PARAMETER, CONSTRUCTOR, LOCAL_VARIABLE})
   @Retention(RetentionPolicy.SOURCE)
   public @interface SuppressWarnings {
       String[] value();
   }
   ```

   - 可以放置的位置：`TYPE`、`FIELD`、`METHOD`、`PARAMETER`、`CONSTRUCTOR`、`LOCAL_VARIABLE`。
   - 该注解有一个数组属性 `String[] value()`，所以传入 `{"rawtypes", "unchecked", "unused"}` 这样的数组；只有一个值时可以省略大括号，如 `@SuppressWarnings("unused")`。

示例代码：`annotation_/SuppressWarnings_.java`

### 2.6 元注解

JDK 的**元注解**用于修饰其他注解。元注解本身作用不大，学习它是为了**看懂源码**。

| 元注解 | 作用 |
| --- | --- |
| `@Retention` | 指定注解的作用范围（保留到什么时候） |
| `@Target` | 指定注解可以在哪些地方使用 |
| `@Documented` | 指定该注解是否会在 javadoc 中体现 |
| `@Inherited` | 子类会继承父类的注解 |

**1. `@Retention`**

只能用于修饰一个注解定义，指定该注解可以保留多长时间。`@Retention` 包含一个 `RetentionPolicy` 类型的成员变量，使用时必须为它指定值：

| 取值 | 含义 |
| --- | --- |
| `RetentionPolicy.SOURCE` | 编译器使用后，直接丢弃这种策略的注解（只在源码中有效），如 `@Override`、`@SuppressWarnings` |
| `RetentionPolicy.CLASS` | 编译器把注解记录在 class 文件中，运行 Java 程序时 JVM 不会保留注解。**这是默认值** |
| `RetentionPolicy.RUNTIME` | 编译器把注解记录在 class 文件中，运行时 JVM 会保留注解，程序可以通过**反射**获取该注解，如 `@Deprecated` |

**2. `@Target`**

用于修饰注解定义，指定被修饰的注解能用于修饰哪些程序元素。包含一个名为 `value` 的成员变量，取值是 `ElementType` 枚举，例如 `TYPE`、`FIELD`、`METHOD`、`PARAMETER`、`CONSTRUCTOR`、`LOCAL_VARIABLE`、`PACKAGE` 等。

**3. `@Documented`**

用于指定被该元注解修饰的注解类将被 javadoc 工具提取成文档，即生成文档时可以看到该注解。`@Deprecated` 就被 `@Documented` 修饰。

**4. `@Inherited`**

被它修饰的注解将具有**继承性**：如果某个类使用了被 `@Inherited` 修饰的注解，则其子类将自动具有该注解。

---

## 三、本章作业

> 本章 `homework` 包中的作业主要是对第 10 章（面向对象高级）的综合复习，最后一题是枚举。

### 作业 1：静态变量 + 构造器（看代码写输出）

```java
class Car {
    double price = 10;
    static String color = "white";
    public String toString() { return price + "\t" + color; }
    public Car() {
        this.price = 9;
        this.color = "red";
    }
    public Car(double price) {
        this.price = price;
    }
}

Car c = new Car();
Car c1 = new Car(100);
System.out.println(c);    // 9.0	red
System.out.println(c1);   // 100.0	red
```

关键点：`color` 是**静态变量**，所有对象共享。`new Car()` 时把 `color` 改成了 `"red"`，之后 `c1` 访问到的也是 `"red"`；而 `price` 是实例变量，各自独立。

示例代码：`homework/Homework01.java`

### 作业 2：静态属性生成唯一序列号

题目：

1. 在 `Frock` 类中声明私有的静态属性 `currentNum`（`int`），初始值为 100000，作为衣服出厂的序列号起始值。
2. 声明公有的静态方法 `getNextNum`，作为生成上衣唯一序列号的方法。每调用一次，将 `currentNum` 增加 100，并作为返回值。
3. 在 `TestFrock` 类的 `main` 方法中，分两次调用 `getNextNum` 方法，获取序列号并打印输出。
4. 在 `Frock` 类中声明 `serialNumber`（序列号）属性，并提供对应的 get 方法。
5. 在 `Frock` 类的构造器中，通过调用 `getNextNum` 方法为 `Frock` 对象获取唯一序列号，赋给 `serialNumber` 属性。
6. 在 `main` 方法中创建三个 `Frock` 对象，打印三个对象的序列号，验证是否按 100 递增。

关键实现：

```java
class Frock {
    private static int currentNum = 100000;
    private int serialNumber;
    public Frock() { serialNumber = getNextNum(); }   // 构造器中获取唯一序列号
    public static int getNextNum() {
        currentNum += 100;
        return currentNum;
    }
    public int getSerialNumber() { return serialNumber; }
}

System.out.println(Frock.getNextNum());   // 100100
System.out.println(Frock.getNextNum());   // 100200
Frock frock = new Frock();                // 100300
Frock frock1 = new Frock();               // 100400
Frock frock2 = new Frock();               // 100500
```

思路：静态变量 `currentNum` 被所有对象共享，充当“全局计数器”；每个对象的 `serialNumber` 是实例变量，各自保存自己的序列号。

示例代码：`homework/Homework02.java`

### 作业 3：抽象类

题目：动物类 `Animal` 包含抽象方法 `shout()`；`Cat` 类继承 `Animal` 并实现 `shout`，打印“猫会喵喵叫”；`Dog` 类继承 `Animal` 并实现 `shout`，打印“狗会汪汪叫”。在测试类中 `Animal cat = new Cat()`、`Animal dog = new Dog()`，分别调用 `shout`。

思路：`Animal` 声明为 `abstract`，`shout()` 为抽象方法；子类重写；用父类引用指向子类对象，调用时动态绑定到子类实现。

示例代码：`homework/Homework03.java`

### 作业 4：匿名内部类实现计算器

题目：

1. 计算器接口具有 `work` 方法，功能是运算；有一个手机类 `Cellphone`，定义方法 `testWork` 测试计算功能，调用计算接口的 `work` 方法。
2. 要求调用 `Cellphone` 对象的 `testWork` 方法时，使用匿名内部类。

```java
interface ICalculate {
    public double work(double n1, double n2);   // 具体怎么算交给匿名内部类
}
class Cellphone {
    public void testWork(ICalculate iCalculate, double n1, double n2) {
        double result = iCalculate.work(n1, n2);   // 动态绑定
        System.out.println("计算后的结果是=" + result);
    }
}

Cellphone cellphone = new Cellphone();
cellphone.testWork(new ICalculate() {
    @Override
    public double work(double n1, double n2) { return n1 + n2; }
}, 10, 8);   // 计算后的结果是=18.0

cellphone.testWork(new ICalculate() {
    @Override
    public double work(double n1, double n2) { return n1 * n2; }
}, 10, 8);   // 计算后的结果是=80.0
```

思路：匿名内部类既是类也是对象，编译类型是 `ICalculate`，运行类型是匿名内部类；通过传入不同的匿名内部类，可以灵活实现不同的计算任务。

示例代码：`homework/Homework04.java`

### 作业 5：局部内部类 + 重名访问

题目：编写一个类 `A`，在类中定义局部内部类 `B`，`B` 中有一个私有 `final` 常量 `name`，有一个方法 `show()` 打印常量 `name`，进行测试。进阶：`A` 中也定义一个私有变量 `name`，在 `show` 方法中打印测试。

```java
class A {
    private String NAME = "hello";
    public void f1() {
        class B {                                // 局部内部类
            private final String NAME = "韩梅梅教育";
            public void show() {
                // 重名时，外部类的属性用 外部类名.this.属性名
                System.out.println("NAME=" + NAME + " 外部类的name=" + A.this.NAME);
            }
        }
        B b = new B();                           // 在作用域内创建对象
        b.show();
    }
}
new A().f1();   // NAME=韩梅梅教育 外部类的name=hello
```

示例代码：`homework/Homework05.java`

### 作业 6：唐僧过河（接口 + 工厂类 + 单例思想）

题目：

1. 有一个交通工具接口类 `Vehicles`，有 `work` 接口方法。
2. 有 `Horse` 类和 `Boat` 类分别实现 `Vehicles`。
3. 创建交通工具工厂类，有两个方法分别获得交通工具 `Horse` 和 `Boat`。
4. 有 `Person` 类，有 `name` 和 `Vehicles` 属性，在构造器中为两个属性赋值。
5. 实例化 `Person` 对象“唐僧”，要求一般情况下用 `Horse` 作为交通工具，遇到大河时用 `Boat` 作为交通工具。
6. 扩展：如果唐僧过火焰山，使用飞机 `Plane`（检验程序的扩展性）。

关键实现思路：

- **接口**：`Vehicles` 定义 `work()`，`Horse`、`Boat`、`Plane` 分别实现。
- **工厂类** `VehiclesFactory`：构造器私有化，提供 `static` 方法 `getHorse()`、`getBoat()`、`getPlane()`，不用创建工厂对象即可获取交通工具。
- **马始终是同一匹**：工厂中用**饿汉式**的方式保存一匹马 `private static Horse horse = new Horse();`，`getHorse()` 每次返回这同一个对象。
- **把具体需求封装成方法**：`Person` 中编写 `common()`（一般情况）、`passRiver()`（过河）、`passFireHill()`（过火焰山）。
- **避免浪费**：创建 `Person` 时已经传入了交通工具，不要每次都去工厂拿新的。用 `instanceof` 判断当前的交通工具是不是需要的类型，不是才去工厂获取：

```java
public void passRiver() {
    // vehicles 为 null 或是马时，instanceof Boat 都是 false，需要换船；已经是船就直接用
    if (!(vehicles instanceof Boat)) {
        vehicles = VehiclesFactory.getBoat();
    }
    vehicles.work();          // 接口调用，动态绑定
}
public void common() {
    if (!(vehicles instanceof Horse)) {
        vehicles = VehiclesFactory.getHorse();   // 多态：Vehicles 引用指向 Horse
    }
    vehicles.work();
}
public void passFireHill() {
    if (!(vehicles instanceof Plane)) {
        vehicles = VehiclesFactory.getPlane();
    }
    vehicles.work();
}
```

扩展火焰山时，只需要新增 `Plane` 类实现 `Vehicles`、工厂中加 `getPlane()`、`Person` 中加 `passFireHill()`，原有代码不需要修改，体现了面向接口编程的扩展性。

编程思路：**需求 → 理解 → 代码 → 优化**。

示例代码：`homework/Homework06.java`、`homework/Vehicles.java`、`homework/Horse.java`、`homework/Boat.java`、`homework/Plane.java`、`homework/VehiclesFactory.java`、`homework/Person.java`

### 作业 7：成员内部类（汽车空调）

题目：有一个 `Car2` 类，有属性 `temperature`（温度），车内有 `Air`（空调）类，有吹风的功能 `flow`。`Air` 会监视车内的温度，如果温度超过 40 度则吹冷气，如果温度低于 0 度则吹暖气，如果在这之间则关掉空调。实例化具有不同温度的 `Car2` 对象，调用空调的 `flow` 方法，测试空调吹的风是否正确。

```java
class Car2 {
    private double temperature;
    public Car2(double temperature) { this.temperature = temperature; }

    class Air {                                    // 成员内部类
        public void flow() {
            if (temperature > 40) {                // 直接访问外部类的私有属性
                System.out.println("温度大于40 空调吹冷气..");
            } else if (temperature < 0) {
                System.out.println("温度小于0 空调吹暖气..");
            } else {
                System.out.println("温度正常，关闭空调..");
            }
        }
    }
    public Air getAir() { return new Air(); }      // 提供方法返回内部类对象
}

new Car2(60).getAir().flow();   // 温度大于40 空调吹冷气..
new Car2(-1).getAir().flow();   // 温度小于0 空调吹暖气..
new Car2(20).getAir().flow();   // 温度正常，关闭空调..
```

思路：空调是车的一部分，体现**类与类的包含关系**，用成员内部类表达；内部类可以直接访问外部类的私有属性 `temperature`。

示例代码：`homework/Homework07.java`

### 作业 8：枚举类 + 实现接口 + switch

题目：

1. 创建一个 `Color` 枚举类，有 `RED`、`BLUE`、`BLACK`、`YELLOW`、`GREEN` 五个枚举值/对象。
2. `Color` 有三个属性 `redValue`、`greenValue`、`blueValue`。
3. 创建构造方法，参数包括这三个属性。
4. 每个枚举值都要给这三个属性赋值：red: 255,0,0；blue: 0,0,255；black: 0,0,0；yellow: 255,255,0；green: 0,255,0。
5. 定义接口，里面有方法 `show`，要求 `Color` 实现该接口。
6. `show` 方法中显示三个属性的值。
7. 将枚举对象在 `switch` 语句中匹配使用。

```java
interface IMyInterface { public void show(); }

enum Color implements IMyInterface {
    RED(255, 0, 0), BLUE(0, 0, 255), BLACK(0, 0, 0), YELLOW(255, 255, 0), GREEN(0, 255, 0);
    private int redValue;
    private int greenValue;
    private int blueValue;

    Color(int redValue, int greenValue, int blueValue) {   // 不写修饰符，默认 private
        this.redValue = redValue;
        this.greenValue = greenValue;
        this.blueValue = blueValue;
    }
    @Override
    public void show() {
        System.out.println("属性值为" + redValue + "," + greenValue + "," + blueValue);
    }
}

Color green = Color.GREEN;
green.show();                  // 属性值为0,255,0
switch (green) {               // case 后直接写枚举对象名
    case YELLOW: System.out.println("匹配到黄色"); break;
    case BLACK:  System.out.println("匹配到黑色"); break;
    default:     System.out.println("没有匹配到..");   // 输出这一句
}
```

示例代码：`homework/Homework08.java`

---

## 面试重点

> 本模块汇总与枚举、注解相关的常见 Java 面试题，不局限于课程源码。【高频】表示几乎必问，【中频】表示经常出现或作为追问。

### （一）枚举

### Q1：枚举的本质是什么？编译后是什么样子？【高频】

- `enum` 是语法糖，编译后就是一个**继承 `java.lang.Enum` 的普通类**（详见上文第 1.4 节的 `javap` 结果）：
  - 类被 `final` 修饰（不能被继承）；
  - 每个枚举常量都是该类的 `public static final` 实例，在**静态代码块**中创建；
  - 构造器是 `private` 的，编译器会额外加上 `String name, int ordinal` 两个参数，传给父类 `Enum(String name, int ordinal)`；
  - 编译器还生成一个私有的 `$VALUES` 数组保存全部常量。
- **`values()` 和 `valueOf(String)` 是编译器生成的静态方法**，在 `Enum` 类的源码里找不到：
  - `values()` 返回 `$VALUES.clone()`，所以每次调用都会复制一个新数组；
  - `valueOf(String)` 内部调用 `Enum.valueOf(Class<T>, String)`，名字不存在时抛出 `IllegalArgumentException`，传 `null` 抛出 `NullPointerException`。
- 补充：如果某个枚举常量带有类体（比如为每个常量重写方法），这个常量会被编译成匿名子类（如 `Season$1`），此时枚举类不再是 `final`，但依然不能被外部继承（JDK 17 起 JLS 描述为隐式 `sealed`）。

### Q2：枚举可以继承其他类吗？可以实现接口吗？可以有抽象方法吗？【高频】

- **不能继承其他类**：已经隐式继承了 `java.lang.Enum`，Java 是单继承。
- **不能被继承**：枚举类隐式 `final`（或 `sealed`，见 Q1）。
- **可以实现接口**，详见上文第 1.7 节。
- **可以定义抽象方法**，此时每个枚举常量都必须通过类体实现它（常用于“策略枚举”）：

```java
public enum Operation {
    PLUS  { public int apply(int a, int b) { return a + b; } },
    MINUS { public int apply(int a, int b) { return a - b; } };

    public abstract int apply(int a, int b);
}
Operation.PLUS.apply(1, 2);   // 3
```

- 构造器只能是 `private`（不写默认就是 `private`），枚举不能用 `new` 创建，也不能被反射创建、被 `clone()`（`Enum.clone()` 是 `final` 的且直接抛 `CloneNotSupportedException`）。

### Q3：为什么枚举可以用 == 比较？Enum 中哪些方法是 final 的？【中频】

- 每个枚举常量在 JVM 中**只有一个实例**（类初始化时创建一次，且无法通过 `new`、反射、克隆、反序列化产生新实例），所以 `==` 和 `equals()` 结果一致。
- 用 `==` 更好：不会抛 NPE（`null == Color.RED` 为 `false`，而 `null.equals(...)` 会 NPE），而且编译期会检查类型是否兼容。
- `Enum` 中 `equals()`、`hashCode()`、`compareTo()`、`name()`、`ordinal()`、`clone()` 都是 `final` 的；`toString()` 不是 `final`，可以重写（默认返回 `name()`）。
- `compareTo()` 比较的是 `ordinal` 的差值（详见上文第 1.6 节）。

### Q4：为什么枚举实现单例是最好的？【高频】

```java
public enum Singleton {
    INSTANCE;
    public void doSomething() { ... }
}
```

- **线程安全**：枚举常量在静态代码块中创建，JVM 保证类初始化只执行一次且线程安全。
- **防反射**：`Constructor.newInstance()` 发现目标是枚举类时抛出 `IllegalArgumentException("Cannot reflectively create enum objects")`。
- **防序列化破坏**：枚举序列化时只写出常量的 `name()`，反序列化时用 `Enum.valueOf()` 找回已有常量，不会创建新对象，也不需要写 `readResolve()`。
- 缺点：不是懒加载；不能继承别的类。
- 其他单例写法的对比详见第 10 章面试重点 Q6～Q10。

### Q5：枚举在 switch 中是如何实现的？【中频】

- `switch` 支持枚举是从 **JDK 5** 开始的；`case` 后直接写常量名，不能写 `Season.SPRING`（详见上文第 1.8 节；JDK 21 起模式匹配 `switch` 允许写限定名）。
- 原理：`switch` 本质只支持整数，编译器会利用枚举的 `ordinal()`。为了防止枚举类重新编译后常量顺序改变导致错乱，javac 会生成一个合成类（如 `Main$1`），里面有一个 `$SwitchMap$包名$Season` 数组，把 `ordinal()` 映射成 `case` 的编号：

```java
// 源码
switch (season) { case SPRING: ...; case SUMMER: ...; }
// 编译后大致等价于
switch (Main$1.$SwitchMap$Season[season.ordinal()]) { case 1: ...; case 2: ...; }
```

- 所以 `switch` 的变量为 `null` 时，调用 `ordinal()` 会抛出 `NullPointerException`。
- **JDK 14** 起正式支持 `switch` 表达式和箭头语法 `case SPRING -> ...`，作为表达式使用时如果覆盖了全部枚举常量，可以不写 `default`。

### Q6：EnumMap 和 EnumSet 了解吗？为什么效率高？【中频】

- **`EnumMap`**：key 必须是同一个枚举类型的 `Map`。内部用一个**数组**存 value，下标就是 key 的 `ordinal()`，没有哈希计算和冲突，性能比 `HashMap` 更好；遍历顺序就是常量声明顺序；不允许 `null` key。
- **`EnumSet`**：元素是同一枚举类型的 `Set`，抽象类，通过静态工厂方法创建（`EnumSet.of()`、`allOf()`、`noneOf()`、`range()`）。内部用**位向量**实现：
  - 枚举常量不超过 64 个时用 `RegularEnumSet`，一个 `long` 的每一位表示一个常量；
  - 超过 64 个时用 `JumboEnumSet`，用 `long[]` 表示。
  - `add`、`contains`、集合的并 / 交 / 差都是位运算，非常快。
- 使用场景：用 `EnumSet` 代替位标志（如 `READ | WRITE`），用 `EnumMap` 做按枚举分类的统计。

### Q7：枚举和常量（public static final int）相比有什么优势？【中频】

| 对比项 | `int` / `String` 常量 | 枚举 |
| --- | --- | --- |
| 类型安全 | 否，任何 `int` 都能传入，编译器无法检查 | 是，只能传该枚举类型的值 |
| 可读性 | 打印出来只是数字 | `toString()` 默认是常量名 |
| 命名空间 | 需要加前缀区分（`COLOR_RED`） | 自带命名空间（`Color.RED`） |
| 携带数据和行为 | 不能 | 可以有属性、方法、实现接口、抽象方法 |
| 遍历 | 不方便 | `values()` |
| 修改后的影响 | `static final` 常量被内联到调用方，常量值改了而调用方不重新编译会出错 | 不会被内联 |
| 开销 | 小 | 每个常量是一个对象，内存稍大 |

- 结论：取值有限且固定的场景，优先使用枚举（《Effective Java》第 34 条：用 enum 代替 int 常量）。

### （二）注解

### Q8：注解的本质是什么？【高频】

- 注解本质上是一个**继承了 `java.lang.annotation.Annotation` 的接口**。用 `javap` 反编译 `@interface MyAnno` 可以看到：

```java
public interface MyAnno extends java.lang.annotation.Annotation {
    public abstract String value();
}
```

- 注解中的“属性”其实是接口中的**抽象方法**，`default` 值保存在 class 文件中。
- 运行时通过反射 `getAnnotation()` 拿到的注解对象，是 JDK 用**动态代理**生成的代理对象（`$Proxy` 类，调用由 `AnnotationInvocationHandler` 处理，从一个 `Map<String, Object>` 中取出属性值）。
- 注解本身不包含任何逻辑，**必须有人去解析它**才有作用（编译器、APT、反射框架）。

### Q9：元注解有哪些？RetentionPolicy 的三种取值有什么区别？【高频】

- 四个常用元注解：`@Retention`、`@Target`、`@Documented`、`@Inherited`（详见上文第 2.6 节）；**JDK 8** 新增了元注解 `@Repeatable`（允许同一个注解在同一位置重复使用）。
- `RetentionPolicy` 三种取值：

| 取值 | 保留到 | 能否反射获取 | 典型例子 |
| --- | --- | --- | --- |
| `SOURCE` | 源码，编译后丢弃 | 否 | `@Override`、`@SuppressWarnings`、Lombok 的 `@Getter` |
| `CLASS`（**默认**） | class 文件，JVM 加载时丢弃 | 否 | 多用于字节码处理工具 |
| `RUNTIME` | 运行时 | **能** | `@Deprecated`、`@FunctionalInterface`、Spring 的 `@Component`、`@Autowired` |

- 自定义注解如果想在运行时通过反射读取，**必须**声明 `@Retention(RetentionPolicy.RUNTIME)`，否则 `getAnnotation()` 返回 `null`，这是最常见的坑。
- `@Target` 的 `ElementType` 在 **JDK 8** 新增了 `TYPE_PARAMETER`、`TYPE_USE`（类型注解），**JDK 9** 新增了 `MODULE`。
- `@Inherited` 的限制：只对**类上的注解**有效，只能从**父类**继承，**实现接口不会继承接口上的注解**，方法上的注解也不会被继承。

### Q10：如何自定义一个注解并解析它？【高频】

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {
    String value() default "";     // 只有一个名为 value 的属性时，使用时可以省略 "value="
    int level() default 1;
}

public class UserService {
    @Log(value = "添加用户", level = 2)
    public void add() { }
}

// 通过反射解析
for (Method m : UserService.class.getDeclaredMethods()) {
    if (m.isAnnotationPresent(Log.class)) {
        Log log = m.getAnnotation(Log.class);
        System.out.println(m.getName() + " -> " + log.value() + ", " + log.level());
    }
}
```

- 注解属性的类型只能是：**基本类型、`String`、`Class`、枚举、注解，以及它们的一维数组**；不能是包装类或其他对象。
- 属性的默认值和使用时赋的值都必须是**编译期常量**，**不能是 `null`**。
- 实际开发中最常见的用法：自定义注解 + Spring AOP 实现日志、权限校验、限流、分布式锁等。

### Q11：注解有哪些解析方式？APT 是什么？【中频】

1. **编译器直接处理**：如 `@Override`、`@SuppressWarnings`、`@FunctionalInterface`，由 javac 校验或使用。
2. **编译期注解处理器（APT，Annotation Processing Tool）**：基于 **JSR 269（JDK 6 起）** 的 `javax.annotation.processing` API，继承 `AbstractProcessor`，在编译期扫描注解并**生成新的源文件**或做检查。不影响运行时性能。典型例子：Lombok（它还借助 javac 内部 API 修改语法树，生成 getter/setter）、MapStruct、Dagger、AutoService。注解一般是 `SOURCE` 或 `CLASS` 级别。
3. **运行时反射解析**：注解必须是 `RUNTIME` 级别，通过 `Class` / `Method` / `Field` / `Constructor` 的 `getAnnotation()`、`isAnnotationPresent()`、`getAnnotations()` 等方法读取。Spring、JUnit、MyBatis 等框架大量使用。有一定的反射开销，框架通常会缓存解析结果。
4. **字节码工具**：如 ASM、Byte Buddy 在类加载时读取 `CLASS` / `RUNTIME` 级别的注解并修改字节码。

### Q12：@Override、@FunctionalInterface 等内置注解有什么作用？不写 @Override 可以吗？【中频】

- **`@Override`**：`SOURCE` 级别，只能修饰方法。让编译器检查该方法**是否真的重写**了父类方法或实现了接口方法，防止方法名拼错、参数类型写错时变成了“重载”而不自知。不写也能构成重写，但强烈建议写（详见上文第 2.3 节）。
- **`@Deprecated`**：标记过时。**JDK 9** 起增加了 `since` 和 `forRemoval` 两个属性，`forRemoval = true` 表示未来会删除。
- **`@SuppressWarnings`**：抑制编译器警告（详见上文第 2.5 节）。
- **`@FunctionalInterface`**（JDK 8）：`RUNTIME` 级别，标记函数式接口，编译器校验该接口**有且只有一个抽象方法**（不计 `default`、`static` 方法和 `Object` 的 `public` 方法）。不写也可以用 Lambda，写上可以防止别人往接口里再加抽象方法。
- **`@SafeVarargs`**（JDK 7）：抑制泛型可变参数的“堆污染”警告，只能用于不能被重写的方法（`static`、`final` 方法、构造器，**JDK 9** 起也可用于 `private` 方法）。

---

## 本章重点回顾

- [ ] 枚举适用于对象个数有限且固定的场景（季节、星期、性别、颜色等）。
- [ ] 自定义枚举四步：构造器私有化、去掉 setter、内部创建固定对象、用 `public static final` 对外暴露。
- [ ] `enum` 写法：常量对象写在行首，`常量名(实参列表)`，多个用 `,` 分隔、`;` 结尾；无参构造器可以省略 `()`。
- [ ] `enum` 类隐式继承 `java.lang.Enum` 且是 `final` 类，所以不能再继承其他类，但可以实现接口；构造器只能是 `private`。
- [ ] `Enum` 常用方法：`toString()`（默认返回常量名）、`name()`、`ordinal()`（从 0 开始）、`values()`、`valueOf()`（名字不存在会抛异常）、`compareTo()`（返回编号差）。
- [ ] 枚举对象可以用 `==` 比较；可以用于 `switch`，`case` 后直接写常量名。
- [ ] `@Override` 只能修饰方法，写上后编译器会校验是否真的重写；不写也能构成重写。
- [ ] `@Deprecated` 表示过时，不推荐但仍可使用，可用于版本过渡。
- [ ] `@SuppressWarnings({"..."})` 抑制警告，作用范围和放置位置相关。
- [ ] 四个元注解：`@Retention`（SOURCE / CLASS（默认）/ RUNTIME）、`@Target`、`@Documented`、`@Inherited`。
- [ ] 作业复习：静态变量共享、静态方法生成序列号、抽象类、匿名内部类当实参、局部内部类重名访问、接口 + 工厂 + 单例（唐僧过河）、成员内部类、枚举实现接口并用于 switch。
