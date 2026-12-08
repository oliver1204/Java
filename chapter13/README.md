# 第 13 章 常用类 学习笔记

本章学习 JDK 中最常用的一批类：包装类、`String` / `StringBuffer` / `StringBuilder`、`Math`、`Arrays`、`System`、`BigInteger` / `BigDecimal`，以及三代日期类。其中 **Integer 缓存、String 常量池与内存分析、三种字符串类的区别** 是面试高频点。

> 说明：课程基于 JDK 8 讲解源码，下文的源码片段（如 `String` 的 `char[] value`）均以 JDK 8 为准，与新版本不同之处会单独注明。

---

## 一、包装类（Wrapper）

### 1.1 概念与分类

包装类就是 8 种基本数据类型对应的引用类型。有了类的特点，就可以调用类中的方法，也可以放进集合（集合只能存对象）。

| 基本类型 | 包装类 | 父类 |
| --- | --- | --- |
| `boolean` | `Boolean` | `Object` |
| `char` | `Character` | `Object` |
| `byte` | `Byte` | `Number` |
| `short` | `Short` | `Number` |
| `int` | `Integer` | `Number` |
| `long` | `Long` | `Number` |
| `float` | `Float` | `Number` |
| `double` | `Double` | `Number` |

- 所有包装类都实现了 `Serializable`（可串行化）和 `Comparable`（可比较大小）接口（见根目录 `Boolean.uml`、`Byte.uml`、`Character.uml` 类图）。
- 六个数值型包装类的父类是 `Number`，`Number` 提供了 `intValue()`、`doubleValue()` 等方法。
- 注意只有 `int → Integer`、`char → Character` 两个名字不是首字母大写。

示例代码：`wrapper/WrapperType.java`

### 1.2 装箱与拆箱

- **装箱**：基本类型 → 包装类型；**拆箱**：包装类型 → 基本类型。
- JDK 5 以前只能**手动**装箱/拆箱；JDK 5 以后支持**自动**装箱/拆箱。

```java
// 手动装箱 int -> Integer
int n1 = 100;
Integer integer  = new Integer(n1);      // 方式1：构造器（JDK 9 起已过时）
Integer integer1 = Integer.valueOf(n1);  // 方式2：valueOf（推荐）
// 手动拆箱 Integer -> int
int i = integer.intValue();

// 自动装箱：底层调用的是 Integer.valueOf(n2)
Integer integer2 = 200;
// 自动拆箱：底层调用的是 integer2.intValue()
int n3 = integer2;
```

**底层原理**：自动装箱/拆箱是编译器提供的“语法糖”，编译后仍然是 `valueOf()` / `xxxValue()` 方法调用（可在 Debug 时 Step Into 验证）。其它包装类同理，如 `Double d = 100d;` 底层是 `Double.valueOf(100d)`。

**注意事项**

1. 对 `null` 的包装类对象自动拆箱会抛出 `NullPointerException`。
2. 自动装箱走的是 `valueOf()`，因此会受到下面讲的**缓存机制**影响；`new Integer()` 则每次都在堆里创建新对象。

示例代码：`wrapper/Integer01.java`

### 1.3 面试题：三元运算符是一个整体

```java
Object obj1 = true ? new Integer(1) : new Double(2.0);
System.out.println(obj1);   // 1.0

Object obj2;
if (true) obj2 = new Integer(1);
else      obj2 = new Double(2.0);
System.out.println(obj2);   // 1
```

**解释**：三元运算符是一个整体，当第二、三个操作数是不同的数值类型时，会进行“二元数值提升”，统一提升为精度最高的类型 `double`，所以输出 `1.0`。而 `if-else` 中两个分支是分别独立执行的，不存在提升，输出 `1`。

示例代码：`wrapper/WrapperExercise01.java`

### 1.4 包装类与 String 的相互转换

```java
// 包装类(Integer) -> String
Integer i = 100;
String str1 = i + "";               // 方式1：拼接空串
String str2 = i.toString();         // 方式2：toString()
String str3 = String.valueOf(i);    // 方式3：String.valueOf()

// String -> 包装类(Integer)
String str4 = "12345";
Integer i2 = Integer.parseInt(str4);   // parseInt 返回 int，再自动装箱
Integer i3 = new Integer(str4);        // 构造器
Integer i4 = Integer.valueOf(str4);    // valueOf(String)
```

注意：字符串内容不是合法数字时（如 `"12a"`），`parseInt` 会抛出 `NumberFormatException`。

示例代码：`wrapper/WrapperVSString.java`

### 1.5 Integer 与 Character 常用方法

| 方法 / 常量 | 作用 |
| --- | --- |
| `Integer.MIN_VALUE` / `Integer.MAX_VALUE` | int 的最小值 / 最大值 |
| `Character.isDigit(c)` | 是否是数字 |
| `Character.isLetter(c)` | 是否是字母 |
| `Character.isUpperCase(c)` / `isLowerCase(c)` | 是否大写 / 小写 |
| `Character.isWhitespace(c)` | 是否是空白字符 |
| `Character.toUpperCase(c)` / `toLowerCase(c)` | 转大写 / 小写 |

示例代码：`wrapper/WrapperMethod.java`

### 1.6 面试重点：Integer 缓存（-128 ~ 127）

**源码分析**（`Integer.valueOf`）：

```java
public static Integer valueOf(int i) {
    if (i >= IntegerCache.low && i <= IntegerCache.high)   // low = -128, high = 127
        return IntegerCache.cache[i + (-IntegerCache.low)]; // 直接返回缓存数组中的对象
    return new Integer(i);                                  // 超出范围才 new
}
```

- `Integer` 内部有一个静态内部类 `IntegerCache`，类加载时就创建好了 -128 ~ 127 的 `Integer` 对象数组。
- 值在 -128 ~ 127 之间：直接返回缓存中的**同一个对象**；否则 `new` 一个新对象。
- `new Integer(x)` 不走缓存，**每次都是新对象**。

**经典判断题**（`==` 比较引用类型时比较的是地址）：

```java
Integer i1 = new Integer(127);  Integer i2 = new Integer(127);
System.out.println(i1 == i2);   // F：两个 new，两个不同对象

Integer i3 = new Integer(128);  Integer i4 = new Integer(128);
System.out.println(i3 == i4);   // F

Integer i5 = 127;  Integer i6 = 127;   // valueOf(127)，在缓存范围内
System.out.println(i5 == i6);   // T：同一个缓存对象

Integer i7 = 128;  Integer i8 = 128;   // valueOf(128)，超出范围，各自 new
System.out.println(i7 == i8);   // F

Integer i9 = 127;  Integer i10 = new Integer(127);
System.out.println(i9 == i10);  // F：一个是缓存对象，一个是新对象

Integer i11 = 127; int i12 = 127;
System.out.println(i11 == i12); // T：只要有基本数据类型，== 判断的是“值”是否相等

Integer i13 = 128; int i14 = 128;
System.out.println(i13 == i14); // T：同上，Integer 自动拆箱后比较值
```

**规律总结**

1. 两边都是 `new` 出来的 → 一定是 `false`。
2. 两边都是自动装箱（或 `valueOf`）→ 在 -128 ~ 127 内为 `true`，否则 `false`。
3. 一边是基本类型 → 包装类拆箱，比较值。
4. 比较包装类对象的值应该使用 `equals()`，不要用 `==`。

**补充**：`Byte`、`Short`、`Long` 也缓存 -128 ~ 127，`Character` 缓存 0 ~ 127，`Boolean` 的 `valueOf` 返回 `Boolean.TRUE/FALSE`；`Float`、`Double` 没有缓存。`Integer` 缓存上限可以通过 JVM 参数 `-XX:AutoBoxCacheMax` 调大。

示例代码：`wrapper/WrapperExercise02.java`、`wrapper/WrapperExercise03.java`

---

## 二、String 类

### 2.1 String 的结构

1. `String` 对象用于保存字符串，也就是一组字符序列。
2. `"jack"` 这种用双引号括起来的字符序列叫**字符串常量（字面量）**。
3. 字符使用 Unicode 编码，一个字符（不区分字母还是汉字）占 2 个字节（`char`）。
4. 常用构造器（重载）：

   ```java
   String s1 = new String();
   String s2 = new String(String original);
   String s3 = new String(char[] a);
   String s4 = new String(char[] a, int startIndex, int count);
   String s5 = new String(byte[] b);
   ```

5. `String` 实现了 `Serializable`（可串行化，能在网络中传输）、`Comparable`（对象可以比较大小）、`CharSequence` 接口。
6. `String` 是 `final` 类，**不能被继承**。
7. JDK 8 中 `String` 用属性 `private final char value[];` 存放字符串内容。
8. **一定注意**：`value` 是 `final` 的，意思是 `value` 这个引用**不能再指向新的数组地址**，但数组里单个字符本身是“可以”变的。只是 `value` 是 `private` 的，`String` 也没有提供任何修改它的方法，所以 `String` 对外表现为**不可变**。

```java
final char[] value = {'a', 'b', 'c'};
char[] v2 = {'t', 'o', 'm'};
value[0] = 'H';     // 可以：修改数组元素
// value = v2;      // 不可以：final 引用不能指向新地址
```

> JDK 9 起 `String` 内部改为 `byte[] value` + `coder`（紧凑字符串），但“`final`、不可变”的特性不变。

示例代码：`string_/String01.java`

### 2.2 String 不可变的含义

```java
String name = "jack";
name = "tom";
```

这里**不是**把 `"jack"` 改成了 `"tom"`，而是让 `name` 这个引用重新指向了常量池中的 `"tom"`。`"jack"` 本身没有变化。字符串的 `replace`、`toUpperCase`、`concat`、`substring` 等方法也都**返回新字符串**，原字符串不变。

### 2.3 两种创建方式与内存分析

| | 方式一：直接赋值 `String s = "hsp";` | 方式二：构造器 `String s2 = new String("hsp");` |
| --- | --- | --- |
| 过程 | 先在常量池查找是否有 `"hsp"`，有则 `s` 直接指向它；没有则在池中创建再指向 | 先在**堆**中创建 `String` 对象，对象里的 `value` 指向常量池中的 `"hsp"`（池中没有则先创建） |
| `s` 最终指向 | 常量池中的地址 | 堆中对象的地址 |
| 创建对象数 | 0 或 1 个 | 1 或 2 个（堆中 1 个 + 池中可能 1 个） |

**练习题**

```java
String a = "abc";
String b = "abc";
System.out.println(a.equals(b)); // T
System.out.println(a == b);      // T：都指向常量池中同一个 "abc"

String a = "hsp";                // a 指向常量池的 "hsp"
String b = new String("hsp");    // b 指向堆中对象
System.out.println(a.equals(b)); // T：比较内容
System.out.println(a == b);      // F：一个在池，一个在堆
System.out.println(a == b.intern()); // T：intern() 返回常量池地址
System.out.println(b == b.intern()); // F

String s1 = "hspedu";
String s2 = "java";
String s4 = "java";
String s3 = new String("java");
System.out.println(s2 == s3);      // F
System.out.println(s2 == s4);      // T
System.out.println(s2.equals(s3)); // T
System.out.println(s1 == s2);      // F

Person p1 = new Person(); p1.name = "hspedu";
Person p2 = new Person(); p2.name = "hspedu";
System.out.println(p1.name.equals(p2.name)); // T
System.out.println(p1.name == p2.name);      // T：两个属性都指向池中同一个 "hspedu"
System.out.println(p1.name == "hspedu");     // T
String s1 = new String("bcde");
String s2 = new String("bcde");
System.out.println(s1 == s2);                // F：堆中两个不同对象
```

示例代码：`string_/StringExercise01.java`、`StringExercise03.java`、`StringExercise04.java`、`StringExercise05.java`

### 2.4 intern() 方法

- 作用：如果常量池中已经包含一个与当前字符串 `equals` 相等的字符串，就返回池中那个字符串的地址；否则把当前字符串加入常量池，并返回其引用。
- 结论：**`x.intern()` 最终返回的一定是常量池中的地址（对象）**。

```java
String s1 = "hspedu";
String s2 = "java";
String s5 = "hspedujava";
String s6 = (s1 + s2).intern();    // 池中已有 "hspedujava"，返回池中地址
System.out.println(s5 == s6);      // T
System.out.println(s5.equals(s6)); // T
```

示例代码：`string_/StringExercise09.java`

### 2.5 面试重点：字符串拼接的内存分析

**规则：常量相加看池，变量相加看堆。**

```java
String e = "hello" + "abc";   // 编译器优化，等价于 String e = "helloabc"; 只在池中创建 1 个对象
```

```java
String a = "hello";
String b = "abc";
String c = a + b;     // c 指向堆中的对象
String d = "helloabc";
System.out.println(c == d);  // false
System.out.println(d == e);  // true
```

**`c = a + b` 的底层流程**（JDK 8，可 Debug 进入验证）：

1. 先创建一个 `StringBuilder sb = new StringBuilder();`
2. 执行 `sb.append("hello");`
3. 执行 `sb.append("abc");`
4. `String c = sb.toString();` —— `toString()` 内部 `new String(...)`，所以 `c` 指向**堆**中的 `String` 对象。

**面试题：`String a = "hello" + "abc";` 创建了几个对象？** 答：1 个。编译器会把常量相加优化成 `"helloabc"`。

**面试题：下面代码创建了几个对象？**

```java
String a = "hello";   // 池中 1 个
String b = "abc";     // 池中 1 个
String c = a + b;     // 堆中 1 个 String 对象
```

答：一共 3 个 String 对象（中间的 `StringBuilder` 不算字符串对象）。

> JDK 9 起变量拼接改为通过 `invokedynamic`（`StringConcatFactory`）实现，不一定再生成 `StringBuilder`，但“变量拼接的结果是堆中新对象、`== 字面量` 为 false”的结论不变。

示例代码：`string_/StringExercise08.java`

### 2.6 综合题：String 与 char[] 作为参数传递

```java
class Test1 {
    String str = new String("hsp");
    final char[] ch = {'j', 'a', 'v', 'a'};

    public void change(String str, char ch[]) {
        str = "java";   // 只是让形参 str 指向池中的 "java"，不影响 ex.str
        ch[0] = 'h';    // 通过引用修改了同一个数组的内容
    }

    public static void main(String[] args) {
        Test1 ex = new Test1();
        ex.change(ex.str, ex.ch);
        System.out.print(ex.str + " and ");
        System.out.println(ex.ch);
    }
}
// 输出：hsp and hava
```

**分析**：方法调用时会在栈中开辟新栈帧，形参 `str`、`ch` 是实参地址的拷贝。`str = "java"` 只是改变形参的指向（String 不可变，无法通过形参修改原对象）；`ch[0] = 'h'` 是通过同一地址修改堆中数组内容，所以主方法能看到变化。另外，`println(char[])` 会直接打印字符数组内容。

示例代码：`string_/StringExercise10.java`

### 2.7 String 常用方法

| 方法 | 说明 | 示例 / 结果 |
| --- | --- | --- |
| `equals(s)` | 比较内容，区分大小写 | `"hello".equals("Hello")` → `false` |
| `equalsIgnoreCase(s)` | 忽略大小写比较内容 | `"john".equalsIgnoreCase("johN")` → `true` |
| `length()` | 字符个数 | `"韩顺平".length()` → `3` |
| `indexOf(ch/str)` | 第一次出现的索引，找不到返回 -1 | `"wer@terwe@g".indexOf('@')` → `3`；`indexOf("we")` → `0` |
| `lastIndexOf(ch/str)` | 最后一次出现的索引，找不到返回 -1 | `"wer@terwe@g@".lastIndexOf('@')` → `11` |
| `substring(begin)` | 从 begin 截取到末尾 | `"hello,张三".substring(6)` → `"张三"` |
| `substring(begin, end)` | 截取 `[begin, end)`，**左闭右开** | `"hello,张三".substring(2,5)` → `"llo"` |
| `trim()` | 去掉前后空格 | |
| `charAt(index)` | 获取某索引处的字符（不能用 `str[index]`） | |
| `toUpperCase()` / `toLowerCase()` | 转大写 / 小写 | `"heLLo"` → `"HELLO"` / `"hello"` |
| `concat(s)` | 拼接 | `"宝玉".concat("林黛玉")` → `"宝玉林黛玉"` |
| `replace(old, new)` | 替换**所有**匹配内容，返回新串，原串不变 | |
| `split(regex)` | 按分隔符分割成 `String[]`，特殊字符要转义 | |
| `toCharArray()` | 转成 `char[]` | |
| `compareTo(s)` | 比较大小 | 见下 |
| `String.format(...)` | 格式化字符串 | 见下 |

**使用细节**

1. `replace` 不会修改原字符串，返回值才是替换后的结果：
   ```java
   String s1 = "宝玉 and 林黛玉 林黛玉 林黛玉";
   String s11 = s1.replace("宝玉", "jack");
   // s1  仍是 "宝玉 and 林黛玉 林黛玉 林黛玉"
   // s11 是   "jack and 林黛玉 林黛玉 林黛玉"
   ```
2. `split` 的参数是正则表达式，遇到 `|`、`\`、`.` 等特殊字符需要转义：
   ```java
   String poem = "E:\\aaa\\bbb";
   String[] split = poem.split("\\\\");   // 按 \ 分割 → [E:, aaa, bbb]
   ```
3. `compareTo` 的比较规则（源码逻辑）：
   - 从头开始逐个字符比较，遇到第一个不同的字符，返回 `c1 - c2`；
   - 如果较短串的字符全部相同，返回 `str1.length() - str2.length()`；
   - 长度相同且每个字符都相同，返回 `0`。
   ```java
   "jcck".compareTo("jack");   // 'c' - 'a' = 2
   ```
4. `String.format` 的占位符：`%s` 字符串、`%c` 字符、`%d` 整数、`%.2f` 浮点数（保留两位小数并**四舍五入**）。
   ```java
   String formatStr = "我的姓名是%s 年龄是%d，成绩是%.2f 性别是%c.希望大家喜欢我！";
   String info2 = String.format(formatStr, "john", 10, 56.857, '男');
   // 我的姓名是john 年龄是10，成绩是56.86 性别是男.希望大家喜欢我！
   ```

示例代码：`string_/StringMethod01.java`、`string_/StringMethod02.java`

---

## 三、StringBuffer 类

### 3.1 概念与结构

`java.lang.StringBuffer` 代表**可变的字符序列**，可以对字符串内容进行增删。很多方法与 `String` 相同，但 `StringBuffer` 是可变长度的，是一个容器。

1. `StringBuffer` 的直接父类是 `AbstractStringBuilder`。
2. `StringBuffer` 实现了 `Serializable`，对象可以串行化。
3. 父类 `AbstractStringBuilder` 中有属性 `char[] value;`，**不是 `final`**，该 `value` 数组存放字符串内容，**存放在堆中**（不是常量池）。
4. `StringBuffer` 是 `final` 类，不能被继承。
5. 因为字符内容存放在 `char[] value` 中，增加/删除时不用每次都更换地址（不是每次都创建新对象），只有空间不够时才扩容，所以效率高于 `String`。
6. `StringBuffer` 的方法大都使用 `synchronized` 修饰，**线程安全**。

### 3.2 String vs StringBuffer

| | `String` | `StringBuffer` |
| --- | --- | --- |
| 存储 | `private final char value[]`，指向常量池（或堆中对象） | `char[] value`（非 final），在堆中 |
| 可变性 | 不可变，每次“修改”实际上是更改地址（创建新对象），效率较低 | 可变，修改内容不用每次更新地址，空间不足时才扩容，效率较高 |

示例代码：`stringbuffer_/StringBuffer01.java`

### 3.3 构造器

```java
StringBuffer sb1 = new StringBuffer();          // 创建大小为 16 的 char[]
StringBuffer sb2 = new StringBuffer(100);       // 指定 char[] 大小为 100
StringBuffer sb3 = new StringBuffer("hello");   // char[] 大小为 str.length() + 16
```

**扩容机制（JDK 8 源码）**：容量不足时，新容量 = `原容量 * 2 + 2`（`(value.length << 1) + 2`），如果仍不够则直接使用所需的最小容量，然后用 `Arrays.copyOf` 复制到新数组。

示例代码：`stringbuffer_/StringBuffer02.java`

### 3.4 String 与 StringBuffer 相互转换

```java
// String -> StringBuffer
String str = "hello tom";
StringBuffer stringBuffer = new StringBuffer(str);      // 方式1：构造器（对 str 本身没有影响）
StringBuffer stringBuffer1 = new StringBuffer();
stringBuffer1 = stringBuffer1.append(str);              // 方式2：append

// StringBuffer -> String
StringBuffer stringBuffer3 = new StringBuffer("韩顺平教育");
String s  = stringBuffer3.toString();                   // 方式1：toString()
String s1 = new String(stringBuffer3);                  // 方式2：String 构造器
```

示例代码：`stringbuffer_/StringAndStringBuffer.java`

### 3.5 常用方法（增删改查插）

```java
StringBuffer s = new StringBuffer("hello");
// 增：append，可以链式调用，支持各种类型
s.append(',').append("张三丰").append("赵敏").append(100).append(true).append(10.5);
// "hello,张三丰赵敏100true10.5"

// 删：delete(start, end) 删除 [start, end) 的字符
s.delete(11, 14);              // 删除 "100" → "hello,张三丰赵敏true10.5"

// 改：replace(start, end, str) 用 str 替换 [start, end) 的字符
s.replace(9, 11, "周芷若");     // "hello,张三丰周芷若true10.5"

// 查：indexOf(str) 第一次出现的索引，找不到返回 -1
s.indexOf("张三丰");            // 6

// 插：insert(index, str) 在 index 处插入，原内容自动后移
s.insert(9, "赵敏");            // "hello,张三丰赵敏周芷若true10.5"

// 长度
s.length();                     // 22
```

**要点**：`StringBuffer` 的方法直接修改对象本身（并返回 `this`，所以能链式调用），这点和 `String` 不同。

示例代码：`stringbuffer_/StringBufferMethod.java`

### 3.6 练习题：append(null) 与 new StringBuffer(null)

```java
String str = null;
StringBuffer sb = new StringBuffer();
sb.append(str);                  // 底层调用 AbstractStringBuilder 的 appendNull()，追加 'n','u','l','l'
System.out.println(sb.length()); // 4
System.out.println(sb);          // null

StringBuffer sb1 = new StringBuffer(str); // 抛出 NullPointerException
// 源码：super(str.length() + 16); 对 null 调用 length()
```

示例代码：`stringbuffer_/StringBufferExercise01.java`

### 3.7 练习题：价格千分位格式化

需求：输入价格 `"8123564.59"`，输出 `8,123,564.59`（小数点前每三位用逗号隔开）。

思路：把 `String` 转成 `StringBuffer`，借助 `insert`。先找到小数点索引，从它前 3 位开始插入逗号，然后每次再往前 3 位，循环直到索引 ≤ 0。

```java
StringBuffer sb = new StringBuffer("8123564.59");
for (int i = sb.lastIndexOf(".") - 3; i > 0; i -= 3) {
    sb = sb.insert(i, ",");
}
System.out.println(sb);  // 8,123,564.59
```

示例代码：`stringbuffer_/StringBufferExercise02.java`

---

## 四、StringBuilder 类

### 4.1 概念与结构

`StringBuilder` 也是一个可变的字符序列，提供与 `StringBuffer` **兼容的 API**，但**不保证同步（线程不安全）**。它被设计用作 `StringBuffer` 的简易替换，用在字符串缓冲区被单个线程使用的时候。如果可能，优先使用 `StringBuilder`，因为在大多数实现中它比 `StringBuffer` 要快。

1. `StringBuilder` 继承 `AbstractStringBuilder` 类。
2. 实现了 `Serializable`，对象可以串行化（可以网络传输、可以保存到文件）。
3. `StringBuilder` 是 `final` 类，不能被继承。
4. 字符序列仍然存放在父类 `AbstractStringBuilder` 的 `char[] value` 中，因此在堆中。
5. `StringBuilder` 的方法**没有做互斥处理**，即没有 `synchronized` 关键字，因此适合在**单线程**情况下使用。
6. 主要操作是 `append` 和 `insert`，方法用法与 `StringBuffer` 相同。

示例代码：`stringbuilder_/StringBuilder01.java`

### 4.2 String、StringBuffer、StringBuilder 对比

| 对比项 | `String` | `StringBuffer` | `StringBuilder` |
| --- | --- | --- | --- |
| 可变性 | 不可变字符序列 | 可变字符序列 | 可变字符序列 |
| 线程安全 | 安全（不可变） | 安全（方法 `synchronized`） | 不安全 |
| 效率 | 低 | 较高 | 最高 |
| 出现版本 | JDK 1.0 | JDK 1.0 | JDK 1.5 |
| 存储位置 | `value` 指向常量池/堆中的不可变数组 | 父类 `char[] value`，堆中 | 父类 `char[] value`，堆中 |

**效率测试**（循环拼接 80000 次）：结果总是 `StringBuilder` < `StringBuffer` 远小于 `String`。原因是 `String` 每次拼接都会产生新对象和大量“垃圾”副本留在内存中，如果这样的操作放在循环里，会极大影响性能。

**结论**：如果要对 `String` 做大量修改，**不要使用 `String`**。

### 4.3 如何选择

1. 字符串存在**大量修改**操作，一般使用 `StringBuffer` 或 `StringBuilder`。
2. 大量修改 + **单线程**：使用 `StringBuilder`。
3. 大量修改 + **多线程**：使用 `StringBuffer`。
4. 字符串**很少修改**，被多个对象引用：使用 `String`，比如配置信息等。

示例代码：`stringbuilder_/StringVsStringBufferVsStringBuilder.java`

---

## 五、Math 类

`Math` 类包含执行基本数学运算的方法，**均为静态方法**，直接 `Math.xxx()` 调用。

| 方法 | 作用 | 示例 / 结果 |
| --- | --- | --- |
| `abs(x)` | 绝对值 | `Math.abs(-9)` → `9` |
| `pow(a, b)` | a 的 b 次方，返回 `double` | `Math.pow(2, 4)` → `16.0` |
| `ceil(x)` | 向上取整，返回 ≥ x 的最小整数（`double`） | `Math.ceil(3.9)` → `4.0` |
| `floor(x)` | 向下取整，返回 ≤ x 的最大整数（`double`） | `Math.floor(4.001)` → `4.0` |
| `round(x)` | 四舍五入，相当于 `Math.floor(x + 0.5)`，返回 `long` | `Math.round(5.51)` → `6` |
| `sqrt(x)` | 开平方 | `Math.sqrt(9.0)` → `3.0` |
| `random()` | 返回 `[0, 1)` 之间的随机小数 | |
| `max(a,b)` / `min(a,b)` | 最大值 / 最小值 | `Math.min(1, 9)` → `1` |

**重点：获取 `[a, b]` 之间的随机整数**

公式：`(int)(a + Math.random() * (b - a + 1))`

推导（以 a = 2，b = 7 为例）：

1. `Math.random() * 6` 返回 `0 <= x < 6` 的小数；
2. `2 + Math.random() * 6` 返回 `2 <= x < 8` 的小数；
3. `(int)(2 + Math.random() * 6)` 取整后得到 `2 <= x <= 7` 的整数。

**易错点**：`Math.round` 是 `floor(x + 0.5)`，所以 `Math.round(-5.5)` 结果是 `-5`，`Math.round(-5.51)` 结果是 `-6`。

示例代码：`math_/MathMethod.java`

---

## 六、Arrays 类

`Arrays` 里面包含了一系列静态方法，用于管理或操作数组（排序、搜索等）。

### 6.1 常用方法

| 方法 | 作用与细节 |
| --- | --- |
| `toString(arr)` | 返回数组的字符串形式，如 `[1, 20, 90]` |
| `sort(arr)` | 自然排序（从小到大） |
| `sort(arr, Comparator)` | 定制排序 |
| `binarySearch(arr, key)` | 二分查找，**要求数组已排好序**；找不到返回 `-(low + 1)`（即 `-(插入点) - 1`） |
| `copyOf(arr, newLength)` | 拷贝数组：长度 > 原长度时后面补默认值（`Integer[]` 补 `null`，`int[]` 补 `0`）；长度 < 0 抛 `NegativeArraySizeException`；底层用 `System.arraycopy()` |
| `fill(arr, val)` | 用 val 填充（替换）数组所有元素 |
| `equals(arr1, arr2)` | 比较两个数组的元素是否**完全一致** |
| `asList(...)` | 将一组值转成 `List` |

```java
Integer[] arr = {1, 2, 90, 123, 567};
Arrays.binarySearch(arr, 567);              // 4
Integer[] newArr = Arrays.copyOf(arr, arr.length);

Integer[] num = {9, 3, 2};
Arrays.fill(num, 99);                        // [99, 99, 99]

Integer[] arr2 = {1, 2, 90, 123};
Arrays.equals(arr, arr2);                    // false

List asList = Arrays.asList(2, 3, 4, 5, 6, 1);
asList.getClass();                           // class java.util.Arrays$ArrayList
```

**`asList` 的细节**

1. 编译类型是 `List`（接口）。
2. 运行类型是 `java.util.Arrays$ArrayList`，是 `Arrays` 的**静态内部类** `private static class ArrayList<E> extends AbstractList<E>`，**不是** `java.util.ArrayList`。
3. 它是一个固定长度的列表，调用 `add`/`remove` 会抛 `UnsupportedOperationException`。

示例代码：`arrays_/ArraysMethod02.java`

### 6.2 sort 与定制排序（Comparator）

```java
Integer arr[] = {1, -1, 7, 0, 89};
Arrays.sort(arr, new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        Integer i1 = (Integer) o1;
        Integer i2 = (Integer) o2;
        return i2 - i1;     // 从大到小
    }
});
System.out.println(Arrays.toString(arr));   // [89, 7, 1, 0, -1]
```

**老师解读**

1. 可以自己写冒泡排序，也可以直接用 `Arrays.sort`。
2. 数组是引用类型，`sort` 排序后会**直接影响实参** `arr`。
3. `sort` 是重载的，可以传入一个实现了 `Comparator` 接口的匿名内部类，实现定制排序，要求实现 `compare` 方法。
4. 这里体现了**接口编程 + 动态绑定 + 匿名内部类**的综合使用，在将来的框架和源码中非常常见。

**源码分析**

1. `Arrays.sort(arr, new Comparator(){...})`
2. 最终进入 `TimSort` 类的 `private static <T> void binarySort(T[] a, int lo, int hi, int start, Comparator<? super T> c)`
3. 在 `binarySort` 中会根据**动态绑定机制**执行 `c.compare()`，也就是我们传入的匿名内部类的 `compare` 方法：
   ```java
   while (left < right) {
       int mid = (left + right) >>> 1;
       if (c.compare(pivot, a[mid]) < 0)
           right = mid;
       else
           left = mid + 1;
   }
   ```
4. 所以 `compare` 返回值是 `> 0` 还是 `< 0`，会影响整个排序结果。

**记忆规则**：`return o1 - o2` 为升序，`return o2 - o1` 为降序。

**注意**：`sort(arr, Comparator)` 只能用于**对象数组**（如 `Integer[]`），不能用于 `int[]`。

示例代码：`arrays_/ArraysMethod01.java`

### 6.3 模拟定制排序（冒泡 + Comparator）

自己实现一个“结合冒泡和 `Comparator`”的排序，理解 `Arrays.sort` 定制排序的原理：**是否交换由 `c.compare()` 的返回值决定**。

```java
public static void bubble02(int[] arr, Comparator c) {
    int temp = 0;
    for (int i = 0; i < arr.length - 1; i++) {
        for (int j = 0; j < arr.length - 1 - i; j++) {
            // 排序规则由 c.compare(arr[j], arr[j + 1]) 的返回值决定
            if (c.compare(arr[j], arr[j + 1]) > 0) {
                temp = arr[j];
                arr[j] = arr[j + 1];
                arr[j + 1] = temp;
            }
        }
    }
}

// 调用：传入匿名内部类，返回 i2 - i1 即为从大到小
bubble02(arr, new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        int i1 = (Integer) o1;
        int i2 = (Integer) o2;
        return i2 - i1;
    }
});
```

示例代码：`arrays_/ArraysSortCustom.java`

### 6.4 练习：Book 数组排序

需求：自定义 `Book` 类（`name`、`price`），有 4 本书，使用 `Comparator` 定制排序，分别按 (1) 价格从大到小、(2) 价格从小到大、(3) 书名长度从大到小排序。

**关键细节**：`price` 是 `double`，而 `compare` 要返回 `int`，不能直接 `return (int)(p2 - p1)`（差值小于 1 时会被截断成 0）。老师的做法是先求差值再转换成 `1 / -1 / 0`：

```java
Arrays.sort(books, new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        Book book1 = (Book) o1;
        Book book2 = (Book) o2;
        double priceVal = book2.getPrice() - book1.getPrice();
        if (priceVal > 0) return 1;       // 从大到小；如果结果相反，交换 1 和 -1 即可
        else if (priceVal < 0) return -1;
        else return 0;
    }
});

// 按书名长度从大到小
return book2.getName().length() - book1.getName().length();
```

示例代码：`arrays_/ArrayExercise.java`

---

## 七、System 类

| 方法 | 作用 |
| --- | --- |
| `System.exit(0)` | 退出当前程序，`0` 表示正常退出的状态 |
| `System.arraycopy(src, srcPos, dest, destPos, length)` | 复制数组元素，比较适合底层调用；一般使用 `Arrays.copyOf` |
| `System.currentTimeMillis()` | 返回当前时间距离 1970-01-01 00:00:00（UTC）的毫秒数，常用于统计耗时 |
| `System.gc()` | 运行垃圾回收机制（只是建议 JVM 回收） |

`arraycopy` 五个参数的含义：

| 参数 | 含义 |
| --- | --- |
| `src` | 源数组 |
| `srcPos` | 从源数组的哪个索引开始拷贝 |
| `dest` | 目标数组 |
| `destPos` | 拷贝到目标数组的哪个索引 |
| `length` | 拷贝多少个元素 |

```java
int[] src = {1, 2, 3};
int[] dest = new int[3];                         // {0, 0, 0}
System.arraycopy(src, 0, dest, 0, src.length);
System.out.println(Arrays.toString(dest));       // [1, 2, 3]
```

示例代码：`system_/System_.java`

---

## 八、BigInteger 与 BigDecimal

### 8.1 应用场景

- `BigInteger`：保存**比较大的整型**（`long` 不够用时）。
- `BigDecimal`：保存**精度很高的浮点数**（`double` 不够用时，比如金额计算）。

### 8.2 使用规则

1. 一般用**字符串**构造：`new BigInteger("23788888899999999999999999999")`、`new BigDecimal("1999.11")`。
2. 不能直接使用 `+ - * /`，必须调用对应方法：`add`、`subtract`、`multiply`、`divide`。
3. 这些方法都**返回新对象**，原对象不变（它们也是不可变类）。

```java
BigInteger bigInteger  = new BigInteger("23788888899999999999999999999");
BigInteger bigInteger2 = new BigInteger("100999999999...999");
BigInteger add      = bigInteger.add(bigInteger2);       // 加
BigInteger subtract = bigInteger.subtract(bigInteger2);  // 减
BigInteger multiply = bigInteger.multiply(bigInteger2);  // 乘
BigInteger divide   = bigInteger.divide(bigInteger2);    // 除（整除）

BigDecimal bigDecimal  = new BigDecimal("1999.11");
BigDecimal bigDecimal2 = new BigDecimal("3");
bigDecimal.add(bigDecimal2);       // 2002.11
bigDecimal.subtract(bigDecimal2);  // 1996.11
bigDecimal.multiply(bigDecimal2);  // 5997.33
// bigDecimal.divide(bigDecimal2); // 结果是无限循环小数时抛 ArithmeticException
bigDecimal.divide(bigDecimal2, BigDecimal.ROUND_CEILING);  // 指定舍入模式，结果保留被除数（分子）的精度
```

### 8.3 注意事项

1. `BigDecimal.divide(divisor)` 如果除不尽（无限循环小数）会抛出 `ArithmeticException`，要指定舍入模式或精度。
2. `BigDecimal.ROUND_CEILING` 等常量在 JDK 9 后已过时，推荐使用枚举 `RoundingMode.CEILING`、`RoundingMode.HALF_UP` 等，也可以 `divide(divisor, scale, RoundingMode)` 指定保留几位小数。
3. 推荐用字符串构造 `BigDecimal`：`new BigDecimal(0.1)` 得到的是 0.1 在二进制下的近似值（一长串小数），`new BigDecimal("0.1")` 才是精确的 0.1。
4. 比较 `BigDecimal` 大小用 `compareTo`；`equals` 还会比较精度（scale），`new BigDecimal("1.0").equals(new BigDecimal("1.00"))` 为 `false`。

示例代码：`bignum/BigInteger_.java`、`bignum/BigDecimal_.java`

---

## 九、日期类（三代）

### 9.1 第一代：Date + SimpleDateFormat（JDK 1.0）

- `java.util.Date`：精确到毫秒，代表特定的瞬间。
- `java.text.SimpleDateFormat`：格式化（日期 → 文本）和解析（文本 → 日期）。

```java
Date d1 = new Date();               // 获取当前系统时间
Date d2 = new Date(9234567);        // 通过指定毫秒数（距 1970-01-01）得到时间

SimpleDateFormat sdf = new SimpleDateFormat("yyyy年MM月dd日 hh:mm:ss E");
String format = sdf.format(d1);     // Date -> String，如 2021年06月01日 10:20:30 星期二

String s = "1996年01月01日 10:20:30 星期一";
Date parse = sdf.parse(s);          // String -> Date，会抛 ParseException（编译时异常）
System.out.println(sdf.format(parse));
```

**细节**

1. 这里的 `Date` 是 `java.util.Date`（不要导成 `java.sql.Date`）。
2. `Date` 默认输出的是国外格式（如 `Tue Jun 01 10:20:30 CST 2021`），通常需要格式化。
3. 格式中的字母是规定好的，不能乱写：`y` 年、`M` 月、`d` 日、`H` 时(0-23)、`h` 时(1-12)、`m` 分、`s` 秒、`S` 毫秒、`E` 星期。
4. `parse` 时使用的格式必须和字符串的格式一致，否则抛出 `ParseException`。
5. 解析得到的 `Date` 输出时仍然是国外格式，需要再 `format` 才能按指定格式显示。

示例代码：`date_/Date01.java`

### 9.2 第二代：Calendar（JDK 1.1）

```java
Calendar c = Calendar.getInstance();             // 获取实例
System.out.println("年：" + c.get(Calendar.YEAR));
System.out.println("月：" + (c.get(Calendar.MONTH) + 1));  // 月份从 0 开始，要 +1
System.out.println("日：" + c.get(Calendar.DAY_OF_MONTH));
System.out.println("小时：" + c.get(Calendar.HOUR));       // 12 小时制
System.out.println("小时：" + c.get(Calendar.HOUR_OF_DAY));// 24 小时制
System.out.println("分钟：" + c.get(Calendar.MINUTE));
System.out.println("秒：" + c.get(Calendar.SECOND));
```

**细节**

1. `Calendar` 是一个**抽象类**，构造器不对外公开（源码中是 `protected`），不能直接 `new`，通过 `getInstance()` 获取实例。
2. 提供大量的方法和字段（`YEAR`、`MONTH`、`DAY_OF_MONTH` 等）供程序员使用。
3. `Calendar` 没有专门的格式化方法，需要程序员自己组合输出（灵活）。
4. **`Calendar.MONTH` 从 0 开始编号**，显示时要 `+1`。
5. 需要 24 小时制时，把 `Calendar.HOUR` 改成 `Calendar.HOUR_OF_DAY`。

示例代码：`date_/Calendar_.java`

### 9.3 前两代日期类的不足

JDK 1.0 的 `Date` 大多数方法在 JDK 1.1 引入 `Calendar` 后已被弃用，而 `Calendar` 也存在问题：

1. **可变性**：像日期和时间这样的类应该是不可变的。
2. **偏移性**：`Date` 中的年份从 1900 开始，月份都从 0 开始。
3. **格式化**：格式化只对 `Date` 有用，`Calendar` 不行。
4. 它们不是线程安全的；不能处理闰秒等。

### 9.4 第三代：LocalDate / LocalTime / LocalDateTime（JDK 8）

| 类 | 含义 |
| --- | --- |
| `LocalDate` | 日期（年月日） |
| `LocalTime` | 时间（时分秒） |
| `LocalDateTime` | 日期 + 时间 |
| `DateTimeFormatter` | 格式化（类似 `SimpleDateFormat`） |
| `Instant` | 时间戳（类似 `Date`） |

```java
LocalDateTime ldt = LocalDateTime.now();     // 当前日期时间；LocalDate.now()、LocalTime.now() 同理
DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
String format = dtf.format(ldt);             // 格式化

ldt.getYear();          // 年
ldt.getMonth();         // 月，返回枚举，如 DECEMBER
ldt.getMonthValue();    // 月，返回数字，如 12
ldt.getDayOfMonth();    // 日
ldt.getHour(); ldt.getMinute(); ldt.getSecond();

// plus / minus 系列方法：对时间进行加减，返回新对象
LocalDateTime after  = ldt.plusDays(890);       // 890 天后
LocalDateTime before = ldt.minusMinutes(3456);  // 3456 分钟前
```

**细节**

1. 这些类都是**不可变**的，`plusXxx` / `minusXxx` 返回新的对象。
2. `getMonth()` 返回 `Month` 枚举，`getMonthValue()` 返回 1~12 的数字。
3. 还有很多实用方法，如 `isLeapYear()` 判断闰年、`isBefore()` / `isAfter()` 比较先后等，使用时查 API 即可。

示例代码：`date_/LocalDate_.java`

### 9.5 Instant 时间戳与 Date 互转

```java
Instant now = Instant.now();        // 通过静态方法 now() 获取当前时间戳
Date date = Date.from(now);         // Instant -> Date
Instant instant = date.toInstant(); // Date -> Instant
```

示例代码：`date_/Instant_.java`

### 9.6 三代日期类对比

| | 第一代 | 第二代 | 第三代 |
| --- | --- | --- | --- |
| 代表类 | `Date` | `Calendar` | `LocalDate` / `LocalTime` / `LocalDateTime` |
| 版本 | JDK 1.0 | JDK 1.1 | JDK 8 |
| 获取实例 | `new Date()` | `Calendar.getInstance()` | `LocalDateTime.now()` |
| 格式化 | `SimpleDateFormat` | 无，自己拼接 | `DateTimeFormatter` |
| 可变性 | 可变 | 可变 | 不可变 |
| 月份 | 从 0 开始 | 从 0 开始 | 从 1 开始 |

> `date_/Dog.java` 是老师用来演示 IDEA 类图（Diagram）中 properties 显示含义的类：只要有 `getXxx`/`setXxx` 方法，类图就会显示出名为 `xxx` 的属性（如 `setAddress` → `address`、`getSalary` → `salary`），与是否真的有该字段无关。
>
> `src/java/util/Map.java` 是一个空接口，用来演示自定义类与 JDK 同包同名的情况，可忽略。

---

## 十、本章作业

### 作业 1：字符串指定部分反转

- **要求**：编写 `public static String reverse(String str, int start, int end)`，将字符串指定部分反转，如 `"abcdef"` 反转索引 1~4 得到 `"aedcbf"`。
- **思路**：
  1. 先对参数做校验。**老师的编程技巧**：先写出正确的情况，再整体取反，思路不乱：
     ```java
     if (!(str != null && start >= 0 && end > start && end < str.length())) {
         throw new RuntimeException("参数不正确");
     }
     ```
  2. `String` 不可变，所以先 `toCharArray()` 转成 `char[]`（数组元素可以交换）。
  3. 用双指针 `i = start, j = end`，`i < j` 时交换，`i++, j--`。
  4. 用 `new String(chars)` 重新构建字符串返回。
  5. 调用处用 `try-catch` 捕获异常并输出 `e.getMessage()`。

示例代码：`homework/Homework01.java`

### 作业 2：注册信息校验

- **要求**：输入用户名、密码、邮箱，正确则提示注册成功，否则抛出异常：
  1. 用户名长度为 2、3 或 4；
  2. 密码长度为 6，且全是数字；
  3. 邮箱中包含 `@` 和 `.`，并且 `@` 在 `.` 的前面。
- **思路**：
  1. 编写 `userRegister(String name, String pwd, String email)`，先判断参数不能为 `null`。
  2. 逐关校验，不满足就 `throw new RuntimeException("提示信息")`。
  3. 单独写 `isDigital(String str)`：遍历 `toCharArray()`，有字符不在 `'0'~'9'` 之间就返回 `false`。
  4. 邮箱：`int i = email.indexOf('@'); int j = email.indexOf('.');` 要求 `i > 0 && j > i`。
  5. `main` 中 `try-catch`，成功打印“恭喜你，注册成功~”，失败打印异常信息。

示例代码：`homework/Homework02.java`

### 作业 3：格式化输出人名

- **要求**：输入形如 `"Han shun Ping"` 的人名，以 `"Ping,Han .S"` 的形式打印，其中 `.S` 是中间单词的首字母（大写）。
- **思路**：
  1. 校验 `str` 不为 `null`。
  2. `str.split(" ")` 分割成 `String[]`，长度不为 3 则提示格式不对。
  3. `String.format("%s,%s .%c", names[2], names[0], names[1].toUpperCase().charAt(0))`。
- 示例：`"Willian Jefferson Clinton"` → `Clinton,Willian .J`

示例代码：`homework/Homework03.java`

### 作业 4：统计字符类型个数

- **要求**：输入字符串，统计其中有多少个大写字母、小写字母、数字（以及其他字符）。
- **思路**：遍历字符串，用 `charAt(i)` 判断：`'0'~'9'` 是数字，`'a'~'z'` 是小写，`'A'~'Z'` 是大写，其它归为其他字符；用多个计数变量记录。
- 示例：`"abcHsp U 1234"` → 数字 4、小写 5、大写 2、其他 2。

示例代码：`homework/Homework04.java`

### 作业 5：综合判断题（画内存图）

```java
String s1 = "hspedu";
Animal a = new Animal(s1);
Animal b = new Animal(s1);
System.out.println(a == b);             // F：两个不同的 Animal 对象
System.out.println(a.equals(b));        // F：Animal 没有重写 equals，比较的是地址
System.out.println(a.name == b.name);   // T：都指向常量池中的 "hspedu"

String s4 = new String("hspedu");
String s5 = "hspedu";
System.out.println(s1 == s4);           // F：s1 在池，s4 在堆
System.out.println(s4 == s5);           // F

String t1 = "hello" + s1;               // 有变量参与，t1 指向堆中对象
String t2 = "hellohspedu";              // 指向池
System.out.println(t1.intern() == t2);  // T：intern 返回池中地址
```

示例代码：`homework/Homework05.java`

---

## 面试重点

> 本模块按主题汇总本章相关的常见 Java 面试题，标注【高频】/【中频】。与上文重复的结论只做提炼，细节见对应小节。

### （一）String

### Q1：String 为什么是不可变的？不可变有什么好处？【高频】

**怎么做到不可变的**（详见上文 2.1、2.2）：

- 类被 `final` 修饰，不能被继承，子类无法改写其行为；
- 存放字符的数组 `value` 是 `private final` 的，外部无法访问，引用也不能改指向；
- `String` 没有对外提供任何修改 `value` 内容的方法，`substring`、`replace`、`concat`、`toUpperCase` 等“修改”方法都返回**新的** `String` 对象。

> `final` 只保证 `value` 引用不变，数组内容本身是可以改的；真正保证不可变的是“`private` + 不暴露修改方法 + 类不可继承”三者合力。

**好处**：

1. **字符串常量池得以实现**：多个引用可以安全地共享同一个字符串对象，节省内存；如果可变，一个引用的修改会影响所有引用。
2. **缓存 hashCode**：`String` 内部用 `hash` 字段缓存哈希值，只需计算一次，因此非常适合作为 `HashMap` 的 key。
3. **线程安全**：不可变对象天然线程安全，可以在多线程间自由共享，无需同步。
4. **安全性**：类名、文件路径、URL、数据库连接串、用户名密码等大量使用 `String` 作参数，如果可变，可能在校验之后被篡改（例如类加载、权限校验）。

### Q2：String 类为什么要设计成 final？【中频】

- 防止子类覆写方法破坏不可变性（例如子类提供修改内容的方法），从而保证 Q1 中常量池、hash 缓存、线程安全、安全性等前提成立；
- `String` 被 JVM 和核心类库大量依赖（类加载、反射、安全管理），不允许被继承也避免了被恶意子类替换。

### Q3：JDK 9 中 String 的底层为什么从 `char[]` 改成了 `byte[]`？【中频】

- 依据 **JEP 254：Compact Strings**（JDK 9）。JDK 8 及以前：`private final char value[]`，每个字符固定 2 字节（UTF-16）；JDK 9 起：`private final byte[] value` + `private final byte coder`。
- `coder` 表示编码：`LATIN1`（0）时每个字符占 1 字节，`UTF16`（1）时每个字符占 2 字节。字符串只要全部是 Latin-1 字符（大部分英文、数字场景），就用 1 字节存储。
- 好处：大多数应用堆中 `String` 占比很高，且多数只含 Latin-1 字符，可以**节省近一半内存**、减少 GC 压力。
- 可以用 `-XX:-CompactStrings` 关闭该特性。`StringBuilder`、`StringBuffer`（父类 `AbstractStringBuilder`）在 JDK 9 中也同步改为 `byte[]`。

### Q4：字符串常量池在 JVM 的哪个区域？各版本有什么变化？【高频】

| JDK 版本 | 字符串常量池（StringTable）位置 | 说明 |
| --- | --- | --- |
| JDK 6 及以前 | 方法区的实现——**永久代**（PermGen） | 永久代空间小、GC 回收效率低，大量 `intern` 易导致 `OutOfMemoryError: PermGen space` |
| JDK 7 | 移到**堆**（Java Heap） | 可以随普通对象一起被 GC 回收 |
| JDK 8 及以后 | 仍在**堆**中 | 永久代被移除，方法区改由**元空间**（Metaspace，本地内存）实现，但字符串常量池**没有**进元空间 |

> 注意区分：**class 文件常量池**（编译期，存字面量和符号引用）、**运行时常量池**（类加载后放入方法区）、**字符串常量池**（全局的 StringTable，存字符串对象引用）。上文 2.3 中的“常量池”指的是字符串常量池。

### Q5：`String s = new String("abc");` 创建了几个对象？【高频】

- **1 个或 2 个**（不计 `value` 数组）：
  - 若字符串常量池中**还没有** `"abc"`：字面量 `"abc"` 会在池中创建一个字符串对象（由 `ldc` 指令解析时创建），再加上 `new` 在堆中创建的 1 个对象，共 **2 个**；
  - 若池中**已有** `"abc"`：只在堆中 `new` 1 个对象。
- 堆中的这个对象与池中的对象 `equals` 相等，但 `==` 不相等（内存图见上文 2.3）。
- 延伸：`String s = "a" + "b";` 只创建 1 个（编译期常量折叠为 `"ab"`）；`String s = new String("a") + new String("b");` 最多会创建 `"a"`、`"b"` 两个池对象 + 两个堆 `String` + 一个 `StringBuilder` + 最终 `toString()` 生成的堆对象 `"ab"`（注意此时 `"ab"` **不会**进入常量池）。

### Q6：`intern()` 在 JDK 6 和 JDK 7+ 中有什么区别？【高频】

| | 池中已存在相等字符串 | 池中不存在 |
| --- | --- | --- |
| JDK 6 | 返回池中对象的引用 | 把该字符串**复制一份**放入永久代的常量池，返回**副本**的引用 |
| JDK 7+ | 返回池中对象的引用 | 不再复制，而是把**堆中该对象的引用**记录到常量池，返回的就是**堆中这个对象**本身 |

经典题：

```java
String s1 = new String("a") + new String("b"); // 堆中 "ab"，池中没有 "ab"
String s2 = s1.intern();
String s3 = "ab";
System.out.println(s1 == s3);   // JDK 6：false（池中是副本）；JDK 7+：true（池中记录的就是 s1）
System.out.println(s2 == s3);   // 都是 true

String s4 = new String("cd");   // 字面量 "cd" 已在池中
s4.intern();                    // 池中已有，直接返回池中引用，对 s4 无影响
System.out.println(s4 == "cd"); // false（任何版本）
```

### Q7：字符串 `+` 拼接的底层原理是什么？【高频】

- **全是编译期常量**（字面量、`final` 修饰且用常量初始化的变量）：`javac` 在编译期直接折叠，结果指向常量池。
- **有变量参与**（详见上文 2.5）：
  - JDK 5 ~ JDK 8：编译为 `new StringBuilder().append(a).append(b).toString()`，结果是堆中的新对象；
  - JDK 9+：依据 **JEP 280**，编译为 `invokedynamic` 指令，由 `StringConcatFactory.makeConcatWithConstants` 在运行时生成拼接策略，便于 JVM 后续优化，而无需重新编译代码；结果同样是堆中新对象。
- **循环中不要用 `+` 拼接**：每轮循环都会产生新的 `StringBuilder` / 临时 `String`，应在循环外创建一个 `StringBuilder` 反复 `append`。

```java
final String a = "hello";      // 编译期常量
String b = "hello";
System.out.println((a + "java") == "hellojava"); // true：常量折叠
System.out.println((b + "java") == "hellojava"); // false：运行期拼接，堆中新对象
```

### Q8：String、StringBuilder、StringBuffer 的区别？【高频】

| | `String` | `StringBuffer` | `StringBuilder` |
| --- | --- | --- | --- |
| 可变性 | 不可变 | 可变 | 可变 |
| 线程安全 | 安全（不可变） | 安全（方法用 `synchronized` 修饰） | 不安全 |
| 性能 | 修改时产生新对象，最低 | 有同步开销，中等 | 最高 |
| 版本 | 1.0 | 1.0 | 1.5 |
| 适用场景 | 少量修改、作常量/key | 多线程下大量修改 | 单线程下大量修改（最常用） |

- 后两者都继承 `AbstractStringBuilder`，默认容量 16，扩容规则为 `原容量 * 2 + 2`（不够时直接用所需长度）。
- 使用时预估长度、通过构造器指定初始容量，可以减少扩容次数。更多细节见上文 3.2、4.2、4.3。

### Q9：`==` 和 `equals()` 的区别？为什么重写 equals 必须重写 hashCode？【高频】

- `==`：基本类型比较**值**；引用类型比较**地址**（是否同一对象）。
- `equals()`：`Object` 中的默认实现就是 `==`；`String`、包装类、`Date` 等重写后比较**内容**。`String.equals` 先比地址，再比类型、长度和逐个字符。
- `hashCode` 约定：`equals` 相等的两个对象，`hashCode` 必须相等；反之不要求。如果只重写 `equals` 不重写 `hashCode`，两个“相等”的对象在 `HashMap`/`HashSet` 中会落到不同桶，导致去重和查找失效（第 14 章 8.6 有演示）。

### Q10：String 的 hashCode 是怎么计算的？为什么用 31？【中频】

```java
// s[0]*31^(n-1) + s[1]*31^(n-2) + ... + s[n-1]
int h = 0;
for (char c : value) h = 31 * h + c;
```

- 为什么选 31：
  1. 31 是**奇素数**，用它做乘数哈希分布较均匀、冲突较少（若是偶数，乘法溢出时相当于左移，会丢失信息）；
  2. `31 * i == (i << 5) - i`，可以被 JIT 优化成移位和减法，计算快；
  3. 大小适中，不会让结果过快溢出成很多重复值。
- 计算结果会缓存在 `hash` 字段中（不可变的好处之一），之后直接返回。

### （二）包装类

### Q11：自动装箱和拆箱的原理是什么？有哪些坑？【高频】

- 原理（JDK 5+，详见上文 1.2）：装箱编译为 `Integer.valueOf(int)`，拆箱编译为 `intValue()` 等 `xxxValue()` 方法。
- 坑 1：**拆箱 `null` 抛 `NullPointerException`**。

```java
Integer count = map.get("key");   // key 不存在时返回 null
int c = count;                    // NPE：实际调用 count.intValue()

// 三元运算符：一边是基本类型时，另一边会被拆箱
Integer x = flag ? map.get("k") : 0;   // map.get 返回 null 时 NPE
```

- 坑 2：`==` 比较两个包装类比较的是地址，受缓存影响（见 Q12）。
- 坑 3：循环中频繁装箱（如 `Long sum` 累加）会创建大量对象，影响性能，应使用基本类型。
- 坑 4：三元运算符的类型提升（上文 1.3）。
- 规范建议：POJO 属性用包装类型（可以表达“无值” `null`），局部变量用基本类型。

### Q12：Integer 缓存池是什么？范围可以调整吗？【高频】

- `Integer.valueOf` 对 **-128 ~ 127** 返回 `IntegerCache` 中预先创建好的同一对象，超出范围才 `new`（源码和判断题见上文 1.6）。
- **上限可调，下限固定**：通过 JVM 参数 `-XX:AutoBoxCacheMax=<size>` 或系统属性 `-Djava.lang.Integer.IntegerCache.high=<size>` 调大上限；下限始终是 -128。
- 只有 `Integer` 的缓存上限可配置，其他包装类不可配置。
- `new Integer(...)` 从 JDK 9 起被标记为 `@Deprecated`，应使用 `Integer.valueOf(...)`。

### Q13：各包装类的缓存范围分别是多少？【中频】

| 包装类 | 缓存范围 | 说明 |
| --- | --- | --- |
| `Byte` | -128 ~ 127 | 全部取值都缓存 |
| `Short` | -128 ~ 127 | |
| `Integer` | -128 ~ 127 | 上限可通过 JVM 参数调大 |
| `Long` | -128 ~ 127 | |
| `Character` | 0 ~ 127 | ASCII 范围 |
| `Boolean` | `TRUE` / `FALSE` | 两个静态常量 |
| `Float` / `Double` | **无缓存** | 区间内的小数有无穷多个，无法缓存；`valueOf` 每次都 `new` |

### Q14：包装类之间如何比较值？【高频】

- **一律用 `equals()`**，不要用 `==`（阿里巴巴 Java 开发手册的强制规约）：-128 ~ 127 内 `==` 恰好为 `true`，超出范围就是 `false`，极易埋下线上 bug。
- `equals` 会先判断类型：

```java
Long a = 127L;
System.out.println(a.equals(127));   // false：127 装箱为 Integer，类型不同
System.out.println(a.equals(127L));  // true
System.out.println(a == 127);        // true：有基本类型参与，拆箱比较值
```

- 也可以先拆箱再比较：`a.longValue() == b.longValue()`，或用 `Objects.equals(a, b)`（可以处理 `null`）。

### （三）数值计算：BigDecimal、浮点数、Math

### Q15：为什么 `0.1 + 0.2 != 0.3`？金额计算应该用什么？【高频】

- `float`/`double` 遵循 **IEEE 754** 二进制浮点数标准，`0.1` 这样的十进制小数在二进制下是无限循环小数，只能近似存储，计算会产生误差：`0.1 + 0.2` 结果为 `0.30000000000000004`。
- 浮点数比较不要用 `==`，应判断差值小于一个阈值：`Math.abs(a - b) < 1e-6`；或转成 `BigDecimal` 用 `compareTo`。
- **金额等精确计算用 `BigDecimal`**（或者用 `long` 以“分”为单位存储）。

### Q16：为什么要用字符串构造 BigDecimal，而不是 `new BigDecimal(double)`？【高频】

```java
System.out.println(new BigDecimal(0.1));
// 0.1000000000000000055511151231257827021181583404541015625（double 本身就不精确）
System.out.println(new BigDecimal("0.1"));   // 0.1
System.out.println(BigDecimal.valueOf(0.1)); // 0.1：内部用 Double.toString(0.1) 转为字符串再构造
```

- `new BigDecimal(double)` 会把 double 的**精确二进制值**原样转换过来，误差被保留；
- 推荐 `new BigDecimal("0.1")` 或 `BigDecimal.valueOf(double)`。
- 其他注意点：`divide` 除不尽且未指定舍入模式时抛 `ArithmeticException`（上文 8.3）；`BigDecimal` 不可变，`add` 等方法返回新对象，必须接收返回值。

### Q17：BigDecimal 的 `equals` 和 `compareTo` 有什么区别？【高频】

- `equals` 同时比较**数值和精度（scale）**；`compareTo` 只比较**数值**。

```java
BigDecimal a = new BigDecimal("1.0");
BigDecimal b = new BigDecimal("1.00");
System.out.println(a.equals(b));         // false：scale 分别为 1 和 2
System.out.println(a.compareTo(b) == 0); // true
```

- 比较大小、判断相等一律用 `compareTo`。
- 坑：`HashSet<BigDecimal>` 基于 `equals`/`hashCode`，`1.0` 和 `1.00` 会被当作两个元素；`TreeSet` 基于 `compareTo`，只保留一个。必要时用 `stripTrailingZeros()` 统一精度。

### Q18：`Math.round(-1.5)` 等于多少？【中频】

- `Math.round(x)` 的语义是“**加 0.5 后向下取整**”，即 `Math.floor(x + 0.5)`：
  - `Math.round(1.5)` = 2，`Math.round(-1.5)` = **-1**，`Math.round(-1.6)` = -2，`Math.round(-2.5)` = -2。
- 对比：`Math.ceil` 向上取整、`Math.floor` 向下取整，返回 `double`；`Math.rint` 取最接近的整数，`.5` 时取偶数（`rint(2.5)` = 2.0）；`round` 返回 `long`（参数为 `float` 时返回 `int`）。

### （四）日期时间

### Q19：SimpleDateFormat 为什么线程不安全？如何解决？【高频】

- 原因：`SimpleDateFormat` 继承自 `DateFormat`，`DateFormat` 中有一个成员变量 `protected Calendar calendar`。`format()` 会先调用 `calendar.setTime(date)` 再读取各字段，`parse()` 也会先清空再设置 `calendar`。多个线程共享同一个 `SimpleDateFormat`（例如定义成 `static`）时，会互相覆盖 `calendar` 的状态，导致格式化结果错乱、解析出错误日期甚至抛异常。
- 解决方案：
  1. 每次使用时在方法内 `new` 一个局部变量（简单但创建开销大）；
  2. 对共享实例加 `synchronized`（并发高时有性能瓶颈）；
  3. 使用 `ThreadLocal<SimpleDateFormat>`，每个线程一个实例；
  4. **推荐**：JDK 8+ 使用 `DateTimeFormatter`，它是不可变、线程安全的，可以定义为 `static final` 共享。

### Q20：JDK 8 的 java.time 相比 Date/Calendar 有哪些优点？【中频】

- **不可变、线程安全**：`LocalDate`、`LocalDateTime`、`DateTimeFormatter` 等都是不可变类，`plusDays` 等方法返回新对象；
- **设计清晰、职责分离**：`LocalDate`（日期）、`LocalTime`（时间）、`LocalDateTime`（日期时间，无时区）、`ZonedDateTime`（带时区）、`Instant`（时间戳）、`Duration`（基于时间的间隔）、`Period`（基于日期的间隔）；
- **API 合理**：月份就是 1 ~ 12（`Calendar` 月份从 0 开始），年份不用偏移 1900；链式调用，`plus`/`minus`/`with`/`isBefore` 等语义明确；
- **完善的时区支持**（`ZoneId`）；
- 源自 JSR 310，借鉴了 Joda-Time。三代日期类对比见上文 9.3、9.6。

### （五）Arrays 工具类

### Q21：`Arrays.asList()` 有哪些坑？【高频】

1. **返回的不是 `java.util.ArrayList`**，而是 `Arrays` 的内部类 `Arrays$ArrayList`，长度固定，`add`/`remove`/`clear` 抛 `UnsupportedOperationException`（上文 6.1）；
2. **与原数组共享存储**：`set` 修改列表会改到原数组，修改原数组也会反映到列表；
3. **不能直接传基本类型数组**：泛型不支持基本类型，`int[]` 会被当作一个整体元素。

```java
int[] arr = {1, 2, 3};
List<int[]> list = Arrays.asList(arr);  // size() == 1，元素是整个数组
Integer[] arr2 = {1, 2, 3};
List<Integer> list2 = Arrays.asList(arr2); // size() == 3
```

- 正确做法：需要可变列表时 `new ArrayList<>(Arrays.asList(...))`；基本类型数组用 `Arrays.stream(arr).boxed().collect(Collectors.toList())`；JDK 9+ 需要不可变列表可用 `List.of(...)`。

### Q22：`Arrays.sort()` 底层用的是什么排序算法？【中频】

| 排序对象 | JDK 7+ 使用的算法 | 稳定性 |
| --- | --- | --- |
| 基本类型数组（`int[]`、`double[]` 等） | **双轴快速排序**（`DualPivotQuicksort`），小数组时退化为插入排序 | 不稳定（基本类型无所谓稳定性） |
| 对象数组 / 带 `Comparator` 的排序 | **TimSort**（归并排序 + 二分插入排序的混合，利用数据中已有的有序片段） | **稳定** |

- JDK 6 及以前：基本类型用经典快速排序，对象用归并排序；JDK 7 起对象排序可通过 `-Djava.util.Arrays.useLegacyMergeSort=true` 切回旧的归并排序。
- 为什么对象用稳定排序：对象可能按多个字段先后排序，稳定性可以保持前一次排序的相对顺序；基本类型值相同就无法区分，不需要稳定。
- 坑：TimSort 会检查比较器是否满足约定，自定义 `compare` 不满足自反性/传递性/对称性时（例如写成 `return o1 > o2 ? 1 : -1;` 从不返回 0），可能抛出 `IllegalArgumentException: Comparison method violates its general contract!`。`Collections.sort`/`List.sort` 底层同样调用 `Arrays.sort`。

---

## 本章重点回顾

- [ ] 8 种包装类及继承关系；JDK 5 后自动装箱底层是 `valueOf()`，自动拆箱底层是 `xxxValue()`。
- [ ] 三元运算符是一个整体，会做类型提升（`true ? new Integer(1) : new Double(2.0)` 输出 `1.0`）。
- [ ] `Integer.valueOf` 缓存 -128 ~ 127；`new` 一定是新对象；有基本类型参与时 `==` 比较值。
- [ ] 包装类与 `String` 互转：`i + ""`、`toString()`、`String.valueOf()`；`Integer.parseInt()`、`new Integer(str)`。
- [ ] `String` 是 `final` 类，`private final char value[]`，不可变；`value` 不能指向新地址。
- [ ] 直接赋值指向常量池；`new String()` 指向堆，堆中对象的 `value` 再指向池。
- [ ] `intern()` 返回常量池中的地址。
- [ ] 拼接：常量相加看池（编译期优化），变量相加看堆（底层 `StringBuilder.append` + `toString`）。
- [ ] `String` 常用方法，尤其 `substring` 左闭右开、`replace` 不改原串、`split` 转义、`compareTo` 规则、`format` 占位符。
- [ ] `StringBuffer`：父类 `AbstractStringBuilder` 的 `char[] value` 在堆中、非 final、线程安全；默认容量 16，传字符串时为 `length + 16`。
- [ ] `append(null)` 追加 `"null"`，`new StringBuffer(null)` 抛 NPE。
- [ ] `String` / `StringBuffer` / `StringBuilder` 的区别与选择（单线程大量修改用 `StringBuilder`）。
- [ ] `Math.random()` 求 `[a, b]` 随机整数：`(int)(a + Math.random() * (b - a + 1))`。
- [ ] `Arrays.sort` 定制排序：接口编程 + 动态绑定 + 匿名内部类，`compare` 返回值决定顺序；能手写“冒泡 + Comparator”模拟实现。
- [ ] `binarySearch` 要求有序；`copyOf` 底层是 `System.arraycopy`；`asList` 返回 `Arrays$ArrayList`。
- [ ] `System.arraycopy` 五个参数的含义；`currentTimeMillis` 统计耗时。
- [ ] `BigInteger` / `BigDecimal` 用方法运算；`divide` 除不尽要指定舍入模式。
- [ ] 三代日期类：`Date` + `SimpleDateFormat`、`Calendar`（月份 +1）、`LocalDateTime` + `DateTimeFormatter`（不可变、`plus`/`minus`）。
