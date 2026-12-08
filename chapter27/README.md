# 第 27 章 正则表达式

> 正则表达式（regular expression）就是**用某种模式去匹配字符串的一个公式**。它是对字符串执行模式匹配的技术，几乎所有编程语言都支持。
> 本章路线：为什么要用正则 → 底层原理（`find` / `group`）→ 元字符语法 → 分组与反向引用 → 常用类 → 应用与作业。

Java 正则相关的类都在 `java.util.regex` 包下：

| 类 | 作用 |
| --- | --- |
| `Pattern` | 模式对象，即编译后的正则表达式对象。没有公共构造器，通过静态方法 `Pattern.compile(regex)` 创建 |
| `Matcher` | 匹配器对象，对输入字符串进行解释和匹配。没有公共构造器，通过 `pattern.matcher(content)` 获得 |
| `PatternSyntaxException` | 非强制异常类，表示正则表达式中的语法错误 |

## 目录

1. [为什么要学正则](#1-为什么要学正则)
2. [底层实现原理（重要）](#2-底层实现原理重要)
3. [元字符：转义符](#3-元字符转义符)
4. [元字符：字符匹配符与大小写忽略](#4-元字符字符匹配符与大小写忽略)
5. [元字符：选择匹配符](#5-元字符选择匹配符)
6. [元字符：限定符](#6-元字符限定符)
7. [元字符：定位符](#7-元字符定位符)
8. [分组：捕获、命名、非捕获](#8-分组捕获命名非捕获)
9. [贪婪匹配与非贪婪匹配](#9-贪婪匹配与非贪婪匹配)
10. [应用实例](#10-应用实例)
11. [Pattern 与 Matcher 常用方法](#11-pattern-与-matcher-常用方法)
12. [反向引用与结巴去重](#12-反向引用与结巴去重)
13. [String 类中使用正则](#13-string-类中使用正则)
14. [课后作业](#14-课后作业)
15. [本章重点回顾](#本章重点回顾)

---

## 1. 为什么要学正则

需求举例：从一段文本中

1. 提取所有英文单词；
2. 提取所有数字；
3. 提取所有英文单词和数字；
4. 从爬到的百度热榜 HTML 中提取标题；
5. 提取文本中的所有 IP 地址。

- **传统方法**：遍历字符串逐个判断，代码量大、效率不高。
- **正则表达式**：几行代码搞定，是处理文本的利器。

```java
String content = "...A类 10.0.0.0--10.255.255.255\nB类 172.16.0.0--172.31.255.255 ...";

// 1. 创建 Pattern 模式对象（可以理解为正则表达式对象）
Pattern pattern = Pattern.compile("\\d+\\.\\d+\\.\\d+\\.\\d+");
// 2. 创建匹配器：matcher 按照 pattern 到 content 中去匹配
Matcher matcher = pattern.matcher(content);
// 3. 循环匹配，找到返回 true，否则返回 false
int no = 0;
while (matcher.find()) {
    System.out.println("找到: " + (++no) + " " + matcher.group(0));  // 匹配到的内容放在 group(0)
}
```

源码中演示过的几个正则：

| 需求 | 正则 |
| --- | --- |
| 所有英文单词 | `[a-zA-Z]+` |
| 所有数字 | `[0-9]+` |
| 英文单词和数字 | `([0-9]+)\|([a-zA-Z]+)` |
| 百度热榜标题 | `<a target=\"_blank\" title=\"(\\S*)\"` |
| IP 地址 | `\\d+\\.\\d+\\.\\d+\\.\\d+` |

示例代码：`Regexp_.java`

---

## 2. 底层实现原理（重要）

### 标准三步

```java
String regStr = "(\\d\\d)(\\d\\d)";          // 匹配 4 个连续数字，并分成两组
Pattern pattern = Pattern.compile(regStr);   // 创建模式对象
Matcher matcher = pattern.matcher(content);  // 创建匹配器
while (matcher.find()) {
    System.out.println("找到: " + matcher.group(0));
    System.out.println("第1组()匹配到的值=" + matcher.group(1));
    System.out.println("第2组()匹配到的值=" + matcher.group(2));
}
```

以 `content = "1998年12月8日，第二代Java平台的企业版J2EE发布。1999年6月..."` 为例。

### 什么是分组

正则表达式中有 `()` 表示分组，第 1 个 `()` 表示第 1 组，第 2 个 `()` 表示第 2 组……

### `matcher.find()` 完成的任务

1. 根据指定的规则，定位满足规则的子字符串（比如 `1998`，即 `(19)(98)`）；
2. 找到后，将子字符串的**开始索引**和**结束索引 + 1** 记录到 `matcher` 对象的属性 `int[] groups` 中：
   - `groups[0] = 0`，`groups[1] = 4` —— 整个匹配 `1998` 的位置 `[0, 4)`
   - `groups[2] = 0`，`groups[3] = 2` —— 第 1 组 `19` 的位置
   - `groups[4] = 2`，`groups[5] = 4` —— 第 2 组 `98` 的位置
   - 如果有更多分组，依此类推
3. 同时记录 `oldLast` 的值为子字符串的**结束索引 + 1**（这里是 4），下次执行 `find()` 时就从这个位置开始继续匹配。

第二次 `find()` 找到 `1999`，位置是 `[31, 35)`，于是 `groups[0] = 31`、`groups[1] = 35`，`oldLast = 35`。

### `matcher.group(n)` 源码

```java
public String group(int group) {
    if (first < 0)
        throw new IllegalStateException("No match found");
    if (group < 0 || group > groupCount())
        throw new IndexOutOfBoundsException("No group " + group);
    if ((groups[group*2] == -1) || (groups[group*2+1] == -1))
        return null;
    return getSubSequence(groups[group * 2], groups[group * 2 + 1]).toString();
}
```

根据 `groups[n*2]` 和 `groups[n*2+1]` 记录的位置，从 `content` 中截取子串 `[start, end)`（**包含开始，不包含结束**，和 `substring` 一样）返回。

### 小结

| 调用 | 含义 |
| --- | --- |
| `group(0)` | 匹配到的整个子字符串 |
| `group(1)` | 匹配到的子字符串中第 1 组的内容 |
| `group(2)` | 第 2 组的内容 |
| … | 分组数不能越界，否则抛 `IndexOutOfBoundsException` |

易错点：

1. 必须先调用 `find()`（或 `matches()`）且匹配成功，才能调用 `group()`，否则抛 `IllegalStateException("No match found")`。
2. 某个分组没有参与匹配（例如 `(a)|(b)` 匹配到 b 时的第 1 组），`group(1)` 返回 `null`。

示例代码：`RegTheory.java`

---

## 3. 元字符：转义符

**在使用正则表达式去检索某些特殊字符时，需要用到转义符号 `\`，否则检索不到结果，甚至报错。**

需要转义的字符有：`.  *  +  (  )  $  /  \  ?  [  ]  ^  {  }`

**在 Java 的正则表达式中，两个 `\\` 代表其他语言中的一个 `\`**：Java 字符串字面量本身就把 `\` 当作转义符，`"\\."` 在内存中是 `\.`，交给正则引擎后才表示“匹配点号本身”。

```java
String content = "abc$(a.bc(123( )";
// 匹配 (  =>  "\\("
// 匹配 .  =>  "\\."
String regStr = "\\d{3}";   // 等价于 "\\d\\d\\d"，找到 123
```

| 想匹配 | Java 字符串写法 |
| --- | --- |
| `.` | `"\\."` |
| `(` | `"\\("` |
| `$` | `"\\$"` |
| `\` 本身 | `"\\\\"` |

示例代码：`RegExp02.java`

---

## 4. 元字符：字符匹配符与大小写忽略

### 字符匹配符

| 符号 | 含义 | 示例 | 说明 |
| --- | --- | --- | --- |
| `[ ]` | 可接收的字符列表 | `[efgh]` | e、f、g、h 中的任意 1 个字符 |
| `[^ ]` | 不接收的字符列表 | `[^abc]` | 除 a、b、c 之外的任意 1 个字符，包括数字和特殊符号 |
| `-` | 连字符 | `A-Z` | 任意单个大写字母 |
| `.` | 匹配除 `\n` 以外的任何字符 | `a..b` | 以 a 开头、b 结尾，中间包括 2 个任意字符的长度为 4 的字符串 |
| `\\d` | 匹配单个数字字符，相当于 `[0-9]` | `\\d{3}(\\d)?` | 包含 3 个或 4 个数字的字符串 |
| `\\D` | 匹配单个非数字字符，相当于 `[^0-9]` | `\\D(\\d)*` | 以单个非数字字符开头，后接任意个数字 |
| `\\w` | 匹配单个数字、大小写字母、下划线，相当于 `[0-9a-zA-Z_]` | `\\d{3}\\w{4}` | 以 3 个数字开头的长度为 7 的数字字母字符串 |
| `\\W` | 匹配单个非数字、大小写字母、下划线，相当于 `[^0-9a-zA-Z_]` | `\\W+\\d{2}` | 以至少 1 个非数字字母字符开头、2 个数字结尾 |
| `\\s` | 匹配任何空白字符（空格、制表符、换行等） | | |
| `\\S` | 匹配任何非空白字符，和 `\\s` 相反 | | |

```java
String content = "a11c8abc _ABCy @";
"[a-z]"   // a c a b c y
"[A-Z]"   // A B C
"abc"     // abc（默认区分大小写）
"(?i)abc" // abc ABC（不区分大小写）
"[0-9]"   // 1 1 8
"[^a-z]"  // 1 1 8 空格 _ A B C 空格 @
"[abcd]"  // a c a b c
"."       // 每个字符都匹配（除 \n）
```

### 大小写忽略

| 写法 | 含义 |
| --- | --- |
| `(?i)abc` | abc 都不区分大小写 |
| `a(?i)bc` | bc 不区分大小写（a 区分） |
| `a((?i)b)c` | 只有 b 不区分大小写 |
| `Pattern.compile(regStr, Pattern.CASE_INSENSITIVE)` | 整个正则不区分大小写 |

例如 `a(?i)bc` 在 `"abc aBC ABC Abc"` 中匹配到 `abc`、`aBC`；`a((?i)b)c` 在 `"abc aBc aBC"` 中匹配到 `abc`、`aBc`。

注意事项：

1. `.` 在 `[]` 外表示任意字符；**在 `[]` 里面，`.`、`?`、`*` 等就只表示字符本身**，例如 `[.?*]` 匹配的是点、问号、星号。
2. `^` 在 `[]` 的开头表示“取反”；在 `[]` 外表示“以……开头”（定位符），两者含义完全不同。
3. 每个字符匹配符只匹配**一个字符**，要匹配多个需要配合限定符。

示例代码：`RegExp03.java`

---

## 5. 元字符：选择匹配符

在匹配某个字符串时是选择性的，即既可以匹配这个，又可以匹配那个，用 `|`。

| 符号 | 含义 | 示例 | 说明 |
| --- | --- | --- | --- |
| `\|` | 匹配 `\|` 之前或之后的表达式 | `ab\|cd` | ab 或 cd |

```java
String content = "hanshunping 韩 寒冷";
String regStr = "han|韩|寒";   // 找到 han、韩、寒
```

注意：`|` 的优先级很低，`ab|cd` 是 `ab` 或 `cd`，不是 `a(b|c)d`。只想对一部分做选择时要加括号，如 `韩顺平(?:教育|老师)`。

示例代码：`RegExp04.java`

---

## 6. 元字符：限定符

用于指定其前面的字符和组合项连续出现多少次。

| 符号 | 含义 | 示例 | 说明 / 匹配输入 |
| --- | --- | --- | --- |
| `*` | 指定字符重复 0 次或 n 次（无要求），零到多 | `(abc)*` | 仅包含任意个 abc 的字符串：`abc`、`abcabcabc` |
| `+` | 指定字符重复 1 次或 n 次（至少一次），1 到多 | `m+(abc)*` | 以至少 1 个 m 开头，后接任意个 abc：`m`、`mabc`、`mabcabc` |
| `?` | 指定字符重复 0 次或 1 次（最多一次），0 到 1 | `m+abc?` | 以至少 1 个 m 开头，后接 ab 或 abc：`mab`、`mabc`、`mmmab` |
| `{n}` | 只能输入 n 个字符 | `[abcd]{3}` | 由 abcd 中字母组成的任意长度为 3 的字符串：`abc`、`dbc`、`adc` |
| `{n,}` | 指定至少 n 个匹配 | `[abcd]{3,}` | 由 abcd 中字母组成的长度不小于 3 的字符串 |
| `{n,m}` | 指定至少 n 个但不多于 m 个匹配 | `[abcd]{3,5}` | 由 abcd 中字母组成的长度为 3～5 的字符串 |

源码示例（`content = "a211111aaaaaahello"`）：

| 正则 | 结果 | 说明 |
| --- | --- | --- |
| `a{3}` | `aaa`、`aaa` | 匹配 aaa |
| `1{4}` | `1111` | 匹配 1111 |
| `\\d{2}` | `21`、`11`、`11` | 两位任意数字 |
| `a{3,4}` | `aaaa` | **贪婪**：6 个 a 先取 4 个，剩 2 个不够 3 个 |
| `1{4,5}` | `11111` | 贪婪，尽量取 5 个 |
| `\\d{2,5}` | `21111` | 贪婪，尽量取 5 个 |
| `1+` | `11111` | 一个或多个 1 |
| `\\d+` | `211111` | 一个或多个数字 |
| `a1?` | `a` × 7 | 匹配 a 或 a1（这里每个 a 后面都不是 1） |

细节：

1. **Java 匹配默认是贪婪匹配，即尽可能匹配多的。**
2. 限定符只作用于**紧挨着它的前一个字符或分组**：`abc?` 是 `ab` 加可选的 `c`；`(abc)?` 才是整个 abc 可选。
3. `*`、`?`、`{0,n}` 可以匹配 0 次，因此会产生**空字符串匹配**。例如 `1*` 在 `"a211111aa"` 中依次找到 `""`、`""`、`"11111"`、`""`……，用 `find()` 循环时要注意。

示例代码：`RegExp05.java`

---

## 7. 元字符：定位符

规定要匹配的字符串出现的位置，比如在字符串的开始还是结束的位置。

| 符号 | 含义 | 示例 | 说明 / 匹配输入 |
| --- | --- | --- | --- |
| `^` | 指定起始字符 | `^[0-9]+[a-z]*` | 以至少 1 个数字开头，后接任意个小写字母：`123`、`6aa`、`555edf` |
| `$` | 指定结束字符 | `^[0-9]\\-[a-z]+$` | 以 1 个数字开头后接 `-`，并以至少 1 个小写字母结尾：`1-a` |
| `\\b` | 匹配目标字符串的边界 | `han\\b` | 边界指子串间有空格，或者是目标字符串的结束位置：`hanshunping sphan nnhan` 中匹配 `sphan`、`nnhan` 的 han |
| `\\B` | 匹配目标字符串的非边界 | `han\\B` | 和 `\\b` 相反：只匹配 `hanshunping` 中的 han |

```java
String content = "hanshunping sphan nnhan";
"han\\b"   // 找到 2 个 han（sphan、nnhan 末尾）
"han\\B"   // 找到 1 个 han（hanshunping 开头）

String content2 = "123-abc";
"^[0-9]+[a-z]*"      // 123
"^[0-9]+\\-[a-z]+$"  // 123-abc
```

细节：

1. `^` 和 `$` 同时使用时，要求**整个字符串**都满足规则，常用于格式校验。
2. `\\b` 严格来说是“单词字符（`\w`）与非单词字符之间的位置”，字符串开头和结尾也算边界。它匹配的是一个**位置**，不消耗字符。

示例代码：`RegExp06.java`

---

## 8. 分组：捕获、命名、非捕获

### 常用分组构造

| 构造形式 | 说明 |
| --- | --- |
| `(pattern)` | **非命名捕获**。捕获匹配的子字符串，编号为 0 的第一个捕获是整个正则匹配到的文本，其他捕获结果按左括号的顺序从 1 开始自动编号 |
| `(?<name>pattern)` | **命名捕获**。将匹配的子字符串捕获到一个组名称或编号名称中。`name` 不能包含任何标点符号，并且不能以数字开头。可以用单引号替代尖括号，如 `(?'name')`（Java 只支持尖括号写法） |

```java
String content = "hanshunping s7789 nn1189han";
// 非命名分组
String regStr = "(\\d\\d)(\\d\\d)";
// 命名分组：给分组取名
String regStr = "(?<g1>\\d\\d)(?<g2>\\d\\d)";

while (matcher.find()) {
    matcher.group(0);      // 7789
    matcher.group(1);      // 77
    matcher.group("g1");   // 77 —— 通过组名
    matcher.group(2);      // 89
    matcher.group("g2");   // 89
}
```

命名分组既可以用组名取，也可以用编号取。

### 特别分组（非捕获）

| 构造形式 | 说明 |
| --- | --- |
| `(?:pattern)` | 匹配 pattern 但**不捕获**该匹配的子表达式，即它是一个非捕获匹配，不存储供以后使用的匹配。适用于用 or 字符 `\|` 组合模式部件。例如 `industr(?:y\|ies)` 是比 `industry\|industries` 更经济的表达式 |
| `(?=pattern)` | 非捕获匹配（正向预查）。例如 `Windows(?=95\|98\|NT\|2000)` 匹配 “Windows 2000” 中的 “Windows”，但不匹配 “Windows 3.1” 中的 “Windows” |
| `(?!pattern)` | 非捕获匹配（负向预查），匹配不处于 pattern 前面的位置。例如 `Windows(?!95\|98\|NT\|2000)` 匹配 “Windows 3.1” 中的 “Windows”，但不匹配 “Windows 2000” 中的 “Windows” |

源码示例：`content = "hello韩顺平教育 jack韩顺平老师 韩顺平同学hello韩顺平学生"`

| 正则 | 结果 | 说明 |
| --- | --- | --- |
| `韩顺平教育\|韩顺平老师\|韩顺平同学` | 韩顺平教育、韩顺平老师、韩顺平同学 | 普通写法 |
| `韩顺平(?:教育\|老师\|同学)` | 韩顺平教育、韩顺平老师、韩顺平同学 | 与上面等价；**不能用 `group(1)`** |
| `韩顺平(?=教育\|老师)` | 韩顺平、韩顺平 | 只找“韩顺平教育”“韩顺平老师”中的“韩顺平”，**结果不包含“教育/老师”** |
| `韩顺平(?!教育\|老师)` | 韩顺平、韩顺平 | 找**不是**“韩顺平教育”“韩顺平老师”中的“韩顺平”（即同学、学生中的） |

易错点：

1. 非捕获分组不占用分组编号，`韩顺平(?:教育|老师|同学)` 调用 `matcher.group(1)` 会抛 `IndexOutOfBoundsException`。
2. `(?=...)` 和 `(?!...)` 只做“向前看”的判断，**不消耗字符**，所以匹配结果里不包含括号中的内容。
3. 分组编号按**左括号出现的顺序**计算，嵌套分组时外层先编号：`((a)(b))` 中 1 是 `ab`，2 是 `a`，3 是 `b`。

示例代码：`RegExp07.java`、`RegExp08.java`

---

## 9. 贪婪匹配与非贪婪匹配

1. Java 默认是**贪婪匹配**：尽可能多地匹配。
2. 当 `?` 紧随任何其他限定符（`*`、`+`、`?`、`{n}`、`{n,}`、`{n,m}`）之后时，匹配模式是**非贪婪匹配**：尽可能少地匹配。

```java
String content = "hello111111 ok";
"\\d+"    // 贪婪：找到 111111（1 次）
"\\d+?"   // 非贪婪：找到 1、1、1、1、1、1（6 次）
```

| 贪婪 | 非贪婪 |
| --- | --- |
| `*` | `*?` |
| `+` | `+?` |
| `?` | `??` |
| `{n,m}` | `{n,m}?` |

易错点：`?` 有两种身份——跟在普通字符后面是限定符（0 或 1 次，如 `a1?`），跟在限定符后面才是非贪婪标记（如 `\\d+?`）。

示例代码：`RegExp09.java`

---

## 10. 应用实例

| 需求 | 正则 | 解释 |
| --- | --- | --- |
| 汉字 | `^[\u0391-\uffe5]+$` | 一个或多个落在 `\u0391`～`\uffe5` 范围内的字符 |
| 邮政编码 | `^[1-9]\\d{5}$` | 1-9 开头的六位数，如 123890 |
| QQ 号码 | `^[1-9]\\d{4,9}$` | 1-9 开头的 5～10 位数，如 12389、1345687、187698765 |
| 手机号码 | `^1[3\|4\|5\|8]\\d{9}$` | 以 13、14、15、18 开头的 11 位数，如 13588889999 |
| URL | `^((http\|https)://)?([\\w-]+\\.)+[\\w-]+(\\/[\\w-?=&/%.#]*)?$` | 见下方 |

### URL 正则分解

```text
^((http|https)://)?        协议部分 http:// 或 https://，可有可无
([\w-]+\.)+[\w-]+          域名：一个或多个 "xxx." 再接 "xxx"，如 www.bilibili.com、edu.3dsmax.tech
(\/[\w-?=&/%.#]*)?         路径和参数：以 / 开头，后面是字母数字下划线以及 - ? = & / % . # 的任意组合，可有可无
$
```

可以匹配 `https://www.bilibili.com/video/BV1fh411y7R8?from=search&seid=...` 和 `http://edu.3dsmax.tech/yg/bilibili/my6652/pc/qg/05-51/index.html#201211-1?track_id=...`。
注意：`[ ]` 中的 `.`、`?` 表示匹配字符本身。另外整体校验时，用 `Pattern.matches(regStr, content)` 比 `matcher.find()` 更简洁。

### 注意事项 / 易错点

1. 校验格式时要加 `^...$`，否则 `find()` 只要找到一部分就返回 true（例如 `"abc13588889999xyz"` 中也能 find 到手机号）。
2. 手机号正则 `[3|4|5|8]` 中的 `|` 在 `[]` 内**只是一个普通字符**，所以 `"1|123456789"` 也能匹配成功。更严谨的写法是 `^1[3458]\\d{9}$`，在 `[]` 中列出字符就已经是“或”的关系了。
3. 汉字正则中的 `\u0391` 写在 Java 字符串里，会在编译期被转成对应的 Unicode 字符。`\u0391`～`\uffe5` 范围很宽，还包含希腊字母、全角符号等；更常见的常用汉字范围是 `[\u4e00-\u9fa5]`。
4. 写复杂正则的思路：**先写出简单的正则，再根据各种情况逐步完善**。

示例代码：`RegExp10.java`、`RegExp11.java`

---

## 11. Pattern 与 Matcher 常用方法

### Pattern

| 方法 | 说明 |
| --- | --- |
| `static Pattern compile(String regex)` | 编译正则，得到模式对象 |
| `static Pattern compile(String regex, int flags)` | 带匹配标志，如 `Pattern.CASE_INSENSITIVE` |
| `Matcher matcher(CharSequence input)` | 创建匹配器 |
| `static boolean matches(String regex, CharSequence input)` | **整体匹配**，用于验证输入字符串是否满足条件 |

```java
String content = "hello abc hello, 韩顺平教育";
Pattern.matches("hello", content);    // false：要求整个字符串都匹配
Pattern.matches("hello.*", content);  // true
```

`Pattern.matches` 的源码就是 `Pattern.compile(regex).matcher(input).matches()`。

### Matcher

| 方法 | 说明 |
| --- | --- |
| `boolean find()` | 尝试查找下一个匹配的子序列 |
| `boolean find(int start)` | 重置匹配器，从指定索引开始查找 |
| `String group()` / `group(int)` / `group(String name)` | 返回匹配到的内容 / 指定分组内容 |
| `int start()` | 返回本次匹配的开始索引 |
| `int end()` | 返回本次匹配最后一个字符的索引 **+ 1** |
| `boolean matches()` | 整个区域与模式**整体匹配** |
| `boolean lookingAt()` | 从区域**开头**开始匹配，但不要求匹配整个区域 |
| `String replaceAll(String replacement)` | 替换所有匹配的子序列，**返回新字符串** |
| `String replaceFirst(String replacement)` | 替换第一个匹配的子序列 |

```java
String content = "hello edu jack hspedutom hello smith hello hspedu hspedu";
Matcher matcher = Pattern.compile("hello").matcher(content);
while (matcher.find()) {
    System.out.println(matcher.start() + " " + matcher.end());           // 0 5 / 25 30 / 37 42
    System.out.println(content.substring(matcher.start(), matcher.end())); // hello
}
System.out.println(matcher.matches());   // false：整体匹配，常用于校验字符串是否满足规则

matcher = Pattern.compile("hspedu").matcher(content);
String newContent = matcher.replaceAll("韩顺平教育");
// 注意：返回的字符串才是替换后的字符串，原来的 content 不变化
```

细节：

1. `start()` / `end()` 正好可以配合 `substring(start, end)` 取出匹配内容，与 `group(0)` 等价。
2. `String` 是不可变的，`replaceAll` 不会修改原字符串，一定要接收返回值。
3. 三种匹配的区别：`find()` 找子串；`lookingAt()` 要求从开头匹配；`matches()` 要求整体匹配。

示例代码：`PatternMethod.java`、`MatcherMethod.java`

---

## 12. 反向引用与结巴去重

### 概念

1. **分组**：用圆括号组成一个比较复杂的匹配模式，一个圆括号的部分可以看作一个子表达式 / 一个分组。
2. **捕获**：把正则表达式中子表达式 / 分组匹配的内容，保存到内存中以数字编号或显式命名的组里，方便后面引用。从左向右，以分组的左括号为标志，第一个出现的分组组号为 1，第二个为 2，依此类推。组 0 代表的是整个正则式。
3. **反向引用**：圆括号的内容被捕获后，可以在这个括号后被使用，从而写出一个比较实用的匹配模式。
   - 在**正则表达式内部**引用：`\\分组号`
   - 在**正则表达式外部**（如替换字符串）引用：`$分组号`

### 内部反向引用示例

`content = "h1234el9876lo33333 j12324-333999111a1551ck14 tom11 jack22 yyy12345 xxx"`

| 需求 | 正则 | 结果 |
| --- | --- | --- |
| 两个连续的相同数字 | `(\\d)\\1` | 33、33、33、99、11、55、11、22 |
| 五个连续的相同数字 | `(\\d)\\1{4}` | 33333 |
| 个位与千位相同、十位与百位相同（如 5225、1551） | `(\\d)(\\d)\\2\\1` | 3333、1551 |
| 商品编号：五位数-九位数，九位数中连续每三位相同，如 12321-333999111 | `\\d{5}-(\\d)\\1{2}(\\d)\\2{2}(\\d)\\3{2}` | 12324-333999111 |

理解：`(\\d)\\1` 的意思是“先匹配一个数字并记住它，接下来必须再出现**同一个**数字”。`\\1` 引用的是第 1 组**实际匹配到的值**，不是第 1 组的规则。

### 结巴去重（外部反向引用）

把 `"我....我要....学学学学....编程java!"` 变成 `"我要学编程java!"`：

```java
String content = "我....我要....学学学学....编程java!";

// 1. 去掉所有的 .
Pattern pattern = Pattern.compile("\\.");
Matcher matcher = pattern.matcher(content);
content = matcher.replaceAll("");          // 我我要学学学学编程java!

// 2. 去掉重复的字
//   (1) 用 (.)\\1+ 匹配连续重复的字：找到 "我我"、"学学学学"
//   (2) 用反向引用 $1 来替换匹配到的内容（$1 就是那个被重复的字）
//   注意：因为正则表达式变化，所以需要重置 matcher
pattern = Pattern.compile("(.)\\1+");
matcher = pattern.matcher(content);
content = matcher.replaceAll("$1");        // 我要学编程java!

// 3. 一条语句完成
content = Pattern.compile("(.)\\1+").matcher(content).replaceAll("$1");
```

易错点：

1. 内部用 `\\1`，外部用 `$1`，不要混用。
2. 替换字符串中的 `$` 和 `\` 有特殊含义，如果要替换成字面量的 `$`，需要写 `\\$`，或者使用 `Matcher.quoteReplacement()`。
3. 正则变化后必须重新 `compile` 并重新获取 `matcher`。

示例代码：`RegExp12.java`、`RegExp13.java`

---

## 13. String 类中使用正则

| 方法 | 说明 |
| --- | --- |
| `public String replaceAll(String regex, String replacement)` | 用正则替换 |
| `public boolean matches(String regex)` | 判断是否**整体匹配** |
| `public String[] split(String regex)` | 用正则分割 |

```java
// 1. 替换：将 JDK1.3 和 JDK1.4 替换成 JDK
content = content.replaceAll("JDK1\\.3|JDK1\\.4", "JDK");

// 2. 验证：手机号必须以 138、139 开头
"13888889999".matches("1(38|39)\\d{8}");   // true

// 3. 分割：按 # 或 - 或 ~ 或数字来分割
String[] split = "hello#abc-jack12smith~北京".split("#|-|~|\\d+");
// hello  abc  jack  smith  北京
```

细节：

1. `String.matches` 底层就是 `Pattern.matches(regex, this)` → `Matcher.matches()`，是**整体匹配**，所以正则不写 `^`、`$` 也必须整串匹配。
2. `split(".")` 是常见坑：`.` 是元字符表示任意字符，结果会是空数组，应写 `split("\\.")`。`replace(char/CharSequence)` 不是正则，`replaceAll` 才是。

示例代码：`StringReg.java`

---

## 14. 课后作业

### 作业 1：验证电子邮件（`Homework01.java`）

**规则**：

1. 只能有一个 `@`；
2. `@` 前面是用户名，可以是 `a-z A-Z 0-9 _ -` 字符；
3. `@` 后面是域名，域名只能是英文字母，比如 `sohu.com` 或者 `tsinghua.org.cn`。

```java
String regStr = "^[\\w-]+@([a-zA-Z]+\\.)+[a-zA-Z]+$";
```

| 部分 | 解释 |
| --- | --- |
| `^[\\w-]+` | 用户名：一个或多个字母、数字、下划线或 `-`（`[\w-]` 里的 `-` 放在末尾，表示字符本身） |
| `@` | 只有一个 @（前后的字符集都不包含 @，所以保证了只有一个） |
| `([a-zA-Z]+\\.)+` | 一个或多个“字母串加点”，如 `tsinghua.`、`org.` |
| `[a-zA-Z]+$` | 最后的顶级域名，如 `cn`、`com` |

说明：

1. `String.matches` 是整体匹配（底层 `Pattern.matches` → `Matcher.matches()`，“Attempts to match the entire region against the pattern”）。
2. 源码中 `content = "hsp@tsinghua.org.cn kkk"`，因为后面有 ` kkk`，**匹配失败**；去掉后 `"hsp@tsinghua.org.cn"` 匹配成功。

### 作业 2：验证整数或小数（`Homework02.java`）

**要求**：验证是不是整数或者小数，要考虑正数和负数，比如 `123`、`-345`、`34.89`、`-87.9`、`-0.01`、`0.45`。

**思路**：先写出简单的正则，再根据各种情况逐步完善。

```java
String regStr = "^[-+]?([1-9]\\d*|0)(\\.\\d+)?$";
```

| 部分 | 解释 |
| --- | --- |
| `[-+]?` | 可选的正负号 |
| `([1-9]\\d*\|0)` | 整数部分：非 0 开头的数字串，或者单独一个 0（排除 `012` 这种以 0 开头的多位数） |
| `(\\.\\d+)?` | 可选的小数部分：点后至少一位数字（排除 `1.`） |

验证：`123`、`-345`、`34.89`、`-0.01`、`0.45`、`+1`、`-0.89` 都匹配；`012`、`1.` 不匹配。

### 作业 3：解析 URL（`Homework03.java`）

**要求**：对 `http://www.sohu.com:8080/abc/xxx/yyy/////inde@#$%x.htm` 进行解析，得到协议、域名、端口、文件名。

```java
String regStr = "^([a-zA-Z]+)://([a-zA-Z.]+):(\\d+)[\\w-/]*/([\\w.@#$%]+)$";
Matcher matcher = Pattern.compile(regStr).matcher(content);
if (matcher.matches()) {   // 整体匹配成功后，可以通过 group(x) 获取对应分组的内容
    matcher.group(1);      // 协议: http
    matcher.group(2);      // 域名: www.sohu.com
    matcher.group(3);      // 端口: 8080
    matcher.group(4);      // 文件: inde@#$%x.htm
}
```

| 部分 | 解释 |
| --- | --- |
| `^([a-zA-Z]+)://` | 第 1 组：协议 |
| `([a-zA-Z.]+)` | 第 2 组：域名（字母和点） |
| `:(\\d+)` | 第 3 组：端口 |
| `[\\w-/]*` | 中间的路径 `/abc/xxx/yyy////`，由字母数字下划线、`-`、`/` 组成（不分组） |
| `/([\\w.@#$%]+)$` | 最后一个 `/` 之后的第 4 组：文件名 |

关键点：

1. `[\\w-/]*` 是贪婪的，会先吃到末尾，再**回溯**到最后一个 `/`，让 `/([\\w.@#$%]+)$` 能匹配上文件名，所以第 4 组拿到的是最后一段。
2. 用 `matcher.matches()` 做整体匹配，成功后再用 `group(n)` 取分组。
3. 正则表达式是根据需求编写的，如果需求变化（如端口可选），可以继续改进。

---

## 本章重点回顾

- [ ] 三个类：`Pattern`（`compile`）、`Matcher`（`find` / `group` / `matches` / `replaceAll`）、`PatternSyntaxException`。
- [ ] 底层原理：`find()` 把匹配的开始索引和结束索引+1 记录到 `groups` 数组（`groups[0..1]` 整体，`groups[2..3]` 第 1 组……），并用 `oldLast` 记录下次开始位置；`group(n)` 按 `groups[2n]`、`groups[2n+1]` 截取。
- [ ] Java 中 `\\` 表示正则中的 `\`；需要转义的字符：`. * + ( ) $ / \ ? [ ] ^ { }`。
- [ ] 字符匹配符：`[]`、`[^]`、`-`、`.`、`\\d \\D \\w \\W \\s \\S`；`[]` 内的 `.`、`?`、`*`、`|` 都是普通字符。
- [ ] 忽略大小写：`(?i)`（可作用于局部）或 `Pattern.CASE_INSENSITIVE`。
- [ ] 选择 `|`；限定符 `* + ? {n} {n,} {n,m}`，默认贪婪；限定符后加 `?` 变非贪婪。
- [ ] 定位符 `^ $ \\b \\B`；校验格式时用 `^...$` 或整体匹配方法。
- [ ] 分组：`(pattern)` 捕获、`(?<name>pattern)` 命名捕获、`(?:pattern)` 非捕获、`(?=pattern)` 正向预查、`(?!pattern)` 负向预查；非捕获分组不能 `group(1)`。
- [ ] 反向引用：内部 `\\n`，外部 `$n`；结巴去重 `(.)\\1+` → `$1`。
- [ ] 整体匹配：`Pattern.matches`、`Matcher.matches()`、`String.matches`；`find()` 是子串查找。
- [ ] `String` 的 `replaceAll`、`matches`、`split` 都支持正则；`replaceAll` 返回新字符串。
- [ ] 常用正则：邮编 `^[1-9]\\d{5}$`、QQ `^[1-9]\\d{4,9}$`、手机号、URL、邮箱、整数或小数。
