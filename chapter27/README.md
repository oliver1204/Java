# 第 27 章 正则表达式

本章讲解正则表达式的语法和 Java 中的正则 API，用于对字符串进行匹配、查找、替换和分割。

## 主要内容

| 文件 | 知识点 |
| --- | --- |
| `Regexp_`、`RegExp01~03` | 正则表达式的作用：从文本中快速提取英文单词、数字、IP 地址等 |
| `RegTheory` | 底层原理：`Pattern.compile` + `Matcher.find()` 时 `groups` 数组记录匹配位置，`group(0)` 为整体、`group(1)` 等为分组 |
| `RegExp04~08` | 元字符：转义符 `\\`；字符匹配符 `[]`、`[^]`、`-`、`.`、`\d`、`\w`、`\s`；`(?i)` 和 `Pattern.CASE_INSENSITIVE` 忽略大小写；选择匹配符 `\|`；限定符 `*`、`+`、`?`、`{n}`、`{n,m}`（默认贪婪匹配）；定位符 `^`、`$`、`\b`、`\B` |
| `RegExp09~10` | 分组：捕获分组、命名分组 `(?<name>...)`，非捕获分组 `(?:...)`、`(?=...)`、`(?!...)`；非贪婪匹配 `?` |
| `RegExp11` | 应用实例：验证汉字、邮政编码、QQ 号、手机号、URL |
| `PatternMethod`、`MatcherMethod` | `Pattern.matches` 整体匹配；`Matcher` 的 `start`、`end`、`matches`、`replaceAll` 等方法 |
| `RegExp12~13` | 反向引用 `\\1`（正则内部）和 `$1`（外部）：匹配 AABB、ABBA 等形式；结巴去重（“我我要学学学” → “我要学”） |
| `StringReg` | `String` 类中的正则方法：`replaceAll`、`matches`、`split` |

## 课后作业

- `Homework01`：验证电子邮件格式（只有一个 `@`，用户名和域名有字符规则）。
- `Homework02`：验证是否为整数或小数，考虑正负号。
- `Homework03`：解析 URL，得到协议、域名、端口、文件名。

## 小结

- Java 正则三大核心类：`Pattern`（正则对象）、`Matcher`（匹配器）、`PatternSyntaxException`（语法异常）。
- 写复杂正则时先写出简单版本，再根据各种情况逐步完善。
