# 第 13 章 常用类

本章介绍 JDK 中最常用的一批类，包括包装类、字符串相关类、数学与大数类、数组工具类、系统类以及日期类。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `wrapper` | 八种包装类；JDK 5 后的自动装箱/拆箱；包装类与 `String` 互相转换；`Integer` 常用方法；`Integer` 缓存（-128~127）面试题 |
| `string_` | `String` 的结构（`final`、`value` 数组不可变）；直接赋值与 `new` 的区别、常量池；字符串拼接的内存分析；常用方法：`equals`、`indexOf`、`substring`、`replace`、`split`、`compareTo`、`format` 等 |
| `stringbuffer_` | `StringBuffer`：可变字符序列、线程安全；与 `String` 互转；`append`/`delete`/`replace`/`insert` 等方法 |
| `stringbuilder_` | `StringBuilder`：与 `StringBuffer` API 相同但线程不安全、效率最高；三者效率对比 |
| `math_` | `Math` 常用方法：`abs`、`pow`、`ceil`、`floor`、`round`、`sqrt`、`random` |
| `arrays_` | `Arrays`：`toString`、`sort`（含 `Comparator` 定制排序）、`binarySearch`、`copyOf`、`fill`、`equals`、`asList`；模拟定制排序 |
| `system_` | `System`：`exit`、`arraycopy`、`currentTimeMillis`、`gc` |
| `bignum` | `BigInteger` 与 `BigDecimal`：处理超大整数和高精度小数 |
| `date_` | 三代日期类：`Date` + `SimpleDateFormat`、`Calendar`、JDK 8 的 `LocalDate`/`LocalDateTime`/`DateTimeFormatter`/`Instant` |

根目录下的 `*.uml` 为包装类类图。

## 课后作业（`homework`）

字符串指定区间反转、注册信息校验（用户名、密码、邮箱）、字符串格式化输出姓名、统计大小写字母和数字个数等。

## 小结

- `String` 适合字符串很少修改的场景；大量修改单线程用 `StringBuilder`，多线程用 `StringBuffer`。
- 新代码中处理日期优先使用 JDK 8 的 `java.time` 包。
- 涉及精确计算（如金额）时使用 `BigDecimal`，避免浮点误差。
