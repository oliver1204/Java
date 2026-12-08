# 第 24 章 零基础学 MySQL

> 本章从“数据为什么要放进数据库”讲起，介绍 MySQL 的安装、连接和图形化工具，然后系统学习 SQL：**库、表的 DDL → 数据类型 → 增删改查（CRUD）→ 常用函数 → 查询加强（分页、分组）→ 多表查询、子查询、合并查询、外连接 → 约束与自增长**。第 25 章 JDBC 会在本章基础上用 Java 操作 MySQL。
>
> 说明：本笔记根据《韩顺平 循序渐进学 Java 零基础》完整笔记 PDF 第 956～1082 页整理。其中第 956～988 页是第 23 章反射的后半部分（Class 类、类加载、通过反射获取类结构/创建对象/访问成员），已在 `chapter23/README.md` 中总结，这里不再重复；本文覆盖第 989～1082 页，即第 24 章的 24.1～24.36 节（到“自增长”为止，索引、事务等后续内容不在这个页码范围内）。
>
> 课程使用的是 **MySQL 5.7**，涉及 MySQL 8.0 行为差异的地方会单独注明。示例表 `emp`（员工）、`dept`（部门）、`salgrade`（工资级别）是贯穿全章的测试数据。

---

## 目录

1. [为什么需要数据库、MySQL 安装与连接](#1-为什么需要数据库mysql-安装与连接)
2. [图形化工具：Navicat 与 SQLyog](#2-图形化工具navicat-与-sqlyog)
3. [数据库三层结构与 SQL 分类](#3-数据库三层结构与-sql-分类)
4. [数据库的创建、查看、删除、备份与恢复](#4-数据库的创建查看删除备份与恢复)
5. [创建表](#5-创建表)
6. [MySQL 常用数据类型](#6-mysql-常用数据类型)
7. [修改表](#7-修改表)
8. [INSERT 语句](#8-insert-语句)
9. [UPDATE 语句](#9-update-语句)
10. [DELETE 语句](#10-delete-语句)
11. [SELECT 基础查询](#11-select-基础查询)
12. [合计/统计函数与分组](#12-合计统计函数与分组)
13. [字符串、数学、日期、加密与流程控制函数](#13-字符串数学日期加密与流程控制函数)
14. [查询加强：模糊查询、排序、分页、分组综合](#14-查询加强模糊查询排序分页分组综合)
15. [多表查询与自连接](#15-多表查询与自连接)
16. [子查询](#16-子查询)
17. [表复制与去重](#17-表复制与去重)
18. [合并查询 UNION](#18-合并查询-union)
19. [外连接](#19-外连接)
20. [约束](#20-约束)
21. [自增长](#21-自增长)
- [面试重点](#面试重点)
- [本章重点回顾](#本章重点回顾)

---

## 1. 为什么需要数据库、MySQL 安装与连接

1. **问题**：程序中的数据如果只保存在内存里，程序结束就没了；保存到普通文件里（第 19 章 IO 流），又不方便查询、修改、并发访问和管理。
2. **解决之道**：使用**数据库**专门存储和管理数据。MySQL 是最流行的开源关系型数据库之一。
3. 安装：课程演示的是 MySQL 5.7 的解压版安装（配置环境变量、`my.ini`、安装服务、初始化、修改 root 密码），具体步骤参考老师的安装笔记。
4. 命令行连接：

```bash
mysql -h 主机IP -P 端口 -u 用户名 -p密码
# 例：mysql -h 127.0.0.1 -P 3306 -u root -p
```

- `-p` 与密码之间**不能有空格**；只写 `-p` 不写密码则回车后再输入（更安全）。
- 不写 `-h` 默认连本机，不写 `-P` 默认端口 **3306**。
- 连接前要先启动 MySQL 服务（Windows：`net start mysql`）。

操作示意：客户端（命令行 / Navicat / SQLyog / Java 程序）→ 通过 3306 端口 → MySQL 服务（DBMS）→ 数据库 → 表。

---

## 2. 图形化工具：Navicat 与 SQLyog

| 工具 | 说明 |
| --- | --- |
| Navicat | 图形化 MySQL 管理软件（商业软件），可以可视化地建库、建表、编辑数据、执行 SQL |
| SQLyog | 另一款图形化 MySQL 管理软件，课程后续主要用它写 SQL |

课程练习：分别用 Navicat、SQLyog 和命令行创建数据库 `db01`，在其中创建表 `users` 并保存 3 个用户。图形化工具的本质也是**向 MySQL 发送 SQL 语句**，所以必须掌握 SQL 指令本身。

> SQLyog 中常用快捷键：注释 `Shift+Ctrl+C`，取消注释 `Shift+Ctrl+R`。

---

## 3. 数据库三层结构与 SQL 分类

### 3.1 三层结构（破除 MySQL 神秘）

1. 所谓“安装 MySQL 数据库”，就是在主机上安装了一个**数据库管理系统（DBMS）**，这个管理程序可以管理**多个数据库**。
2. 一个数据库中可以创建**多张表**，表用来保存数据（记录）。
3. 关系：**DBMS → 数据库（database）→ 表（table）→ 行（记录）/ 列（字段）**。
4. 数据库其实就是数据目录下的文件夹，表对应其中的数据文件（具体文件形式与存储引擎有关）。

### 3.2 数据在数据库中的存储方式

表本质上仍然是**行和列**：一行称为一条**记录**，一列称为一个**字段**；在 Java 中通常用一个对象表示一行记录。

### 3.3 SQL 语句分类

| 分类 | 全称 | 作用 | 代表语句 |
| --- | --- | --- | --- |
| DDL | 数据定义语言 | 定义库、表结构 | `CREATE`、`ALTER`、`DROP` |
| DML | 数据操作语言 | 增删改表中数据 | `INSERT`、`UPDATE`、`DELETE` |
| DQL | 数据查询语言 | 查询数据 | `SELECT` |
| DCL | 数据控制语言 | 管理数据库用户和权限 | `GRANT`、`REVOKE` |

---

## 4. 数据库的创建、查看、删除、备份与恢复

### 4.1 创建数据库

```sql
CREATE DATABASE [IF NOT EXISTS] db_name
    [CHARACTER SET charset_name]
    [COLLATE collation_name];

CREATE DATABASE hsp_db01;
CREATE DATABASE hsp_db02 CHARACTER SET utf8;
CREATE DATABASE hsp_db03 CHARACTER SET utf8 COLLATE utf8_bin;
```

- `CHARACTER SET`：指定字符集，不指定则使用服务器默认字符集（MySQL 5.7 默认 `latin1`，课程环境配置成了 `utf8`；MySQL 8.0 默认 `utf8mb4`）。
- `COLLATE`：校对规则。`utf8_bin` **区分大小写**；默认的 `utf8_general_ci` **不区分大小写**（`ci` = case insensitive）。区别会体现在查询上：`WHERE name = 'tom'` 在 `utf8_bin` 下查不到 `'Tom'`。

### 4.2 查看、删除数据库

```sql
SHOW DATABASES;                    -- 显示所有数据库
SHOW CREATE DATABASE `hsp_db01`;   -- 显示建库语句
DROP DATABASE [IF EXISTS] hsp_db01; -- 删除数据库（慎用）
USE hsp_db02;                      -- 切换当前数据库
```

> 创建数据库、表时，如果名字与关键字冲突，可以用**反引号** `` ` `` 括起来规避。

### 4.3 备份与恢复

```bash
# 备份数据库（在 DOS/终端下执行，mysqldump 在 MySQL 安装目录\bin 下）
mysqldump -u root -p -B hsp_db02 hsp_db03 > d:\\bak.sql

# 备份某个库中的表（不加 -B）
mysqldump -u root -p 数据库名 表1 表2 > d:\\tables.sql
```

```sql
-- 恢复（进入 mysql 命令行后执行）
source d:\\bak.sql
```

- 备份文件本质上就是一组 **SQL 语句**（`-B` 时还包含 `CREATE DATABASE`、`USE` 语句）。
- 另一种恢复方式：把备份文件的内容复制到查询编辑器中直接执行。
- 课程练习：导入 `ecshop` 商城数据库，再备份到 `d:\\ecshop.sql`，删除后用 `source` 恢复。后面子查询会用到其中的 `ecs_goods` 表。

---

## 5. 创建表

```sql
CREATE TABLE table_name (
    field1 datatype,
    field2 datatype,
    field3 datatype
) CHARACTER SET 字符集 COLLATE 校对规则 ENGINE 存储引擎;

CREATE TABLE `user` (
    id INT,
    `name` VARCHAR(255),
    `password` VARCHAR(255),
    `birthday` DATE
) CHARACTER SET utf8 COLLATE utf8_bin ENGINE INNODB;
```

- 根据要保存的数据设计列，并为每列选择合适的数据类型。
- 表的字符集、校对规则不指定时使用**所在数据库**的设置；存储引擎常用 `InnoDB`（MySQL 5.5 起的默认引擎）。

创建表练习（`emp`）：

```sql
CREATE TABLE `emp` (
    id INT,
    `name` VARCHAR(32),
    sex CHAR(1),
    brithday DATE,
    entry_date DATETIME,
    job VARCHAR(32),
    salary DOUBLE,
    `resume` TEXT
) CHARSET utf8 COLLATE utf8_bin ENGINE INNODB;

INSERT INTO `emp` VALUES (100, '小妖怪', '男', '2000-11-11',
    '2010-11-10 11:11:11', '巡山的', 3000, '大王叫我来巡山');
```

---

## 6. MySQL 常用数据类型

### 6.1 总览

| 类别 | 类型 | 说明 |
| --- | --- | --- |
| 整数 | `TINYINT`(1 字节)、`SMALLINT`(2)、`MEDIUMINT`(3)、`INT`(4)、`BIGINT`(8) | 默认有符号，可加 `UNSIGNED` |
| 位 | `BIT(M)` | M 取 1～64 |
| 小数 | `FLOAT`(单精度 4 字节)、`DOUBLE`(双精度 8 字节)、`DECIMAL(M,D)` | `DECIMAL` 为精确小数 |
| 字符串 | `CHAR(size)`、`VARCHAR(size)` | 定长 / 变长 |
| 文本/二进制 | `TEXT`、`MEDIUMTEXT`、`LONGTEXT`、`BLOB`、`LONGBLOB` | 大文本 / 二进制数据 |
| 日期时间 | `DATE`、`TIME`、`DATETIME`、`TIMESTAMP`、`YEAR` | 日期、时间、日期+时间、时间戳、年 |

**选择原则**：在满足需求的前提下，尽量选择占用空间小的类型。

### 6.2 整数

```sql
CREATE TABLE t3 (id TINYINT);          -- 有符号：-128 ~ 127
CREATE TABLE t4 (id TINYINT UNSIGNED); -- 无符号：0 ~ 255
INSERT INTO t3 VALUES (127);
INSERT INTO t4 VALUES (255);
```

1. 不指定 `UNSIGNED` 就是有符号；指定后为无符号。
2. 定义无符号整数：`字段名 类型 UNSIGNED`。
3. 超出范围的值会报错（严格 SQL 模式下）。课程演示：把一个超大数插入 `BIGINT UNSIGNED` 列会失败，而 `DECIMAL(65)` 可以存下。

### 6.3 BIT

```sql
CREATE TABLE t05 (num BIT(8));
INSERT INTO t05 VALUES (255);
SELECT * FROM t05;              -- 按位显示
SELECT * FROM t05 WHERE num = 1; -- 查询时仍然可以按数字查询
```

- `BIT(m)` 中 m 在 1～64；m=8 表示 1 个字节，可存 0～255。
- 显示时按二进制位显示；用得较少，适合存放只有 0/1 的状态。

### 6.4 小数

```sql
CREATE TABLE t06 (num1 FLOAT, num2 DOUBLE, num3 DECIMAL(30, 20));
INSERT INTO t06 VALUES (88.12345678912345, 88.12345678912345, 88.12345678912345);
-- num1 精度最差，num2 较好，num3 按 20 位小数精确保存

CREATE TABLE t07 (num DECIMAL(65));
INSERT INTO t07 VALUES (8999999933338388388383838838383009338388383838383838383); -- 能存下
```

- `DECIMAL(M,D)`：M 是总位数（最大 65），D 是小数点后位数（最大 30）；D 省略默认 0，M 省略默认 10。
- 需要**高精度**（如金额）用 `DECIMAL`；`FLOAT`/`DOUBLE` 是近似值。

### 6.5 字符串

| 类型 | 说明 |
| --- | --- |
| `CHAR(size)` | **固定长度**字符串，最大 **255 字符** |
| `VARCHAR(size)` | **可变长度**字符串，最大 **65535 字节**，需要额外 1～2 字节记录长度（课程按“1～3 字节用于记录大小”计算，所以说最大 65532 字节） |

`VARCHAR` 能定义的最大字符数取决于编码：

- `utf8`（一个字符最多 3 字节）：`(65535 - 3) / 3 = 21844`；
- `gbk`（一个字符最多 2 字节）：`(65535 - 3) / 2 = 32766`。

```sql
CREATE TABLE t09 (`name` CHAR(255));
CREATE TABLE t10 (`name` VARCHAR(32766)) CHARSET gbk;
```

使用细节：

1. `CHAR(4)`、`VARCHAR(4)` 中的 4 表示**字符数**，不是字节数，不区分汉字还是字母：`'韩顺平好'`、`'ab北京'` 都能存入。
2. `CHAR` 是定长，不管实际存几个字符都占用 size 个字符的空间；`VARCHAR` 按实际长度占用空间（再加记录长度的字节）。
3. 什么时候用 `CHAR`：数据**定长**时，如手机号、身份证号、邮编、MD5 密码（32 位），查询速度更快；不定长（如留言、文章）用 `VARCHAR`。
4. `VARCHAR` 不够用时，可以使用 `MEDIUMTEXT` 或 `LONGTEXT`，简单起见可以直接用 `TEXT`（最大 65535 字节）：

```sql
CREATE TABLE t13 (content TEXT, content2 MEDIUMTEXT, content3 LONGTEXT);
```

> 补充：65535 字节其实是 MySQL **一行**中所有列的总长度上限（`TEXT`/`BLOB` 除外），所以一张表里有多个 `VARCHAR` 列时，单列实际能定义的长度会更小。

### 6.6 日期时间

```sql
CREATE TABLE t14 (
    birthday DATE,           -- 年月日
    job_time DATETIME,       -- 年月日 时分秒
    login_time TIMESTAMP NOT NULL
        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP  -- 时间戳
);
INSERT INTO t14 (birthday, job_time) VALUES ('2022-11-11', '2022-11-11 10:10:10');
```

- `TIMESTAMP` 配置 `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` 后，插入时自动填当前时间，**更新该行记录时自动更新为当前时间**，常用于“最后登录时间”“修改时间”。

---

## 7. 修改表

```sql
ALTER TABLE 表名 ADD    列名 类型 [DEFAULT expr] [AFTER 某列]; -- 添加列
ALTER TABLE 表名 MODIFY 列名 新类型 [DEFAULT expr];             -- 修改列类型/属性
ALTER TABLE 表名 DROP   列名;                                  -- 删除列
ALTER TABLE 表名 CHANGE 旧列名 新列名 类型;                      -- 修改列名（同时要写类型）
RENAME TABLE 旧表名 TO 新表名;                                  -- 修改表名
ALTER TABLE 表名 CHARACTER SET 字符集;                          -- 修改表字符集
DESC 表名;                                                    -- 查看表结构
```

课堂练习：

```sql
ALTER TABLE emp ADD image VARCHAR(32) NOT NULL DEFAULT '' AFTER `resume`; -- 在 resume 后加 image 列
ALTER TABLE emp MODIFY job VARCHAR(60) NOT NULL DEFAULT '';               -- job 长度改为 60
ALTER TABLE emp DROP sex;                                                 -- 删除 sex 列
RENAME TABLE emp TO employee;                                             -- 表名改为 employee
ALTER TABLE employee CHARACTER SET utf8;                                  -- 修改字符集
ALTER TABLE employee CHANGE `name` `user_name` VARCHAR(64) NOT NULL DEFAULT ''; -- 列改名
```

---

## 8. INSERT 语句

CRUD：Create（`INSERT`）、Read（`SELECT`）、Update（`UPDATE`）、Delete（`DELETE`）。

```sql
INSERT INTO table_name [(column [, column...])] VALUES (value [, value...]);

CREATE TABLE `goods` (
    id INT,
    goods_name VARCHAR(10),
    price DOUBLE NOT NULL DEFAULT 100
);
INSERT INTO `goods` (id, goods_name, price) VALUES (10, '华为手机', 2000);
```

细节（`insertdetail.sql`）：

1. 插入的数据应与字段的**数据类型相同**，如把 `'abc'` 插入 `INT` 列会报错（`'30'` 这种能转换成数字的字符串 MySQL 会自动转换）。
2. 数据的**长度**应在列的规定范围内，不能把长度 80 的字符串放进长度 40 的列。
3. `VALUES` 中数据的**位置**必须与列的排列位置对应。
4. 字符和日期型数据应包含在**单引号**中。
5. 列可以插入空值，前提是该字段允许为空：`VALUES (40, 'vovo手机', NULL)`。
6. 一次添加多条记录：`INSERT INTO tab (列...) VALUES (), (), ()`。
7. 给表中**所有字段**添加数据时，可以不写字段名称。
8. 默认值：不给某个字段赋值时，有默认值就用默认值；没有指定 `NOT NULL` 的列默认值为 `NULL`；指定了 `NOT NULL` 又没有默认值时报错。可以在建表时用 `DEFAULT` 指定默认值。

---

## 9. UPDATE 语句

```sql
UPDATE tbl_name SET col_name1 = expr1 [, col_name2 = expr2 ...] [WHERE where_definition];

UPDATE employee SET salary = 5000;                                    -- 没有 WHERE：修改所有记录，要小心！
UPDATE employee SET salary = 3000 WHERE user_name = '小妖怪';
UPDATE employee SET salary = salary + 1000 WHERE user_name = '老妖怪'; -- 在原有基础上增加
UPDATE employee SET salary = salary + 1000, job = '出主意的' WHERE user_name = '老妖怪'; -- 改多列
```

细节：

1. `UPDATE` 可以用新值更新原有表行中的各列。
2. `SET` 子句指示要修改哪些列和要给予哪些值，多个列用逗号分隔。
3. `WHERE` 子句指定应更新哪些行；**没有 `WHERE` 则更新所有行**。

---

## 10. DELETE 语句

```sql
DELETE FROM tbl_name [WHERE where_definition];

DELETE FROM employee WHERE user_name = '老妖怪';
DELETE FROM employee;                               -- 删除表中所有记录，一定要小心
UPDATE employee SET job = '' WHERE user_name = '老妖怪'; -- 想“删除”某列的值，用 UPDATE 设为 NULL 或 ''
DROP TABLE employee;                                -- 删除整张表
```

细节：

1. 不使用 `WHERE` 子句将删除表中**所有数据**。
2. `DELETE` 语句**不能删除某一列的值**（可用 `UPDATE` 设为 `NULL` 或 `''`）。
3. `DELETE` 只删除记录，**不删除表本身**；删除表用 `DROP TABLE 表名`。

---

## 11. SELECT 基础查询

### 11.1 基本语法

```sql
SELECT [DISTINCT] * | {column1, column2, ...} FROM tablename;
```

- `*` 表示查询所有列；`FROM` 指定查询哪张表；`DISTINCT` 可选，表示显示结果时去掉重复数据。
- **只有查询的所有字段都相同时才会去重**：`SELECT DISTINCT name, english` 要求两列都一样才算重复。

测试表 `student`（id、name、chinese、english、math），插入了韩顺平、张飞、宋江、关羽、赵云、欧阳锋、黄蓉、韩信 8 条记录。

```sql
SELECT * FROM student;
SELECT `name`, english FROM student;
SELECT DISTINCT english FROM student;
```

### 11.2 表达式运算与别名

```sql
SELECT `name`, (chinese + english + math) FROM student;                  -- 统计总分
SELECT `name` AS '名字', (chinese + english + math + 10) AS total_score FROM student; -- 别名
```

- `SELECT` 中可以对列进行运算（`+ - * /`）。
- `AS 别名` 给列取别名，`AS` 可以省略。

### 11.3 WHERE 子句常用运算符

| 类别 | 运算符 | 说明 |
| --- | --- | --- |
| 比较 | `>`、`<`、`>=`、`<=`、`=`、`<>`、`!=` | 大于、小于、等于、不等于 |
| | `BETWEEN ... AND ...` | 在某区间内，**闭区间** |
| | `IN (set)` | 在列表中，如 `IN (100, 200)` |
| | `LIKE 'pattern'`、`NOT LIKE` | 模糊查询，`%` 表示 0 到多个任意字符，`_` 表示单个任意字符 |
| | `IS NULL`、`IS NOT NULL` | 判断是否为空（不能用 `= NULL`） |
| 逻辑 | `AND`、`OR`、`NOT` | 与、或、非 |

```sql
SELECT * FROM student WHERE `name` = '赵云';
SELECT * FROM student WHERE (chinese + english + math) > 200;
SELECT * FROM student WHERE math > 60 AND id > 4;
SELECT * FROM student WHERE english > chinese;
SELECT * FROM student WHERE (chinese + english + math) > 200 AND math < chinese AND `name` LIKE '赵%';
SELECT * FROM student WHERE english BETWEEN 80 AND 90;   -- 等价于 english >= 80 AND english <= 90
SELECT * FROM student WHERE math IN (89, 90, 91);        -- 等价于多个 OR
SELECT * FROM student WHERE `name` LIKE '韩%';
```

### 11.4 ORDER BY 排序

```sql
SELECT column1, column2, ... FROM table ORDER BY column ASC|DESC, ...;

SELECT * FROM student ORDER BY math;  -- 默认升序 ASC
SELECT `name`, (chinese + english + math) AS total_score FROM student ORDER BY total_score DESC; -- 用别名排序
SELECT `name`, (chinese + english + math) AS total_score FROM student
WHERE `name` LIKE '韩%' ORDER BY total_score;  -- WHERE + ORDER BY
```

- `ORDER BY` 指定排序的列，可以是表中的列名，也可以是 `SELECT` 中的别名。
- `ASC` 升序（默认），`DESC` 降序。
- `ORDER BY` 子句应位于 `SELECT` 语句的结尾（`LIMIT` 之前）。

---

## 12. 合计/统计函数与分组

### 12.1 COUNT / SUM / AVG / MAX / MIN

```sql
SELECT COUNT(*) FROM student;                              -- 学生总数
SELECT COUNT(*) FROM student WHERE math > 90;
SELECT SUM(math) AS math_total_score, SUM(english), SUM(chinese) FROM student;
SELECT SUM(chinese) / COUNT(*) FROM student;               -- 语文平均分
SELECT AVG(math + english + chinese) FROM student;         -- 总分平均分
SELECT MAX(math) AS math_high_score, MIN(math) AS math_low_score FROM student;
```

**`COUNT(*)` 和 `COUNT(列)` 的区别**：

- `COUNT(*)`：返回满足条件的记录**行数**；
- `COUNT(列)`：统计满足条件的某列有多少个，**会排除值为 `NULL` 的情况**。

```sql
-- t15 中 name 为 'tom'、'jack'、'mary'、NULL
SELECT COUNT(*) FROM t15;      -- 4
SELECT COUNT(`name`) FROM t15; -- 3
```

- `SUM`、`AVG` 一般只对数值列有意义；对字符串列 `SUM` 没有实际意义（MySQL 会把字符串当作 0 计算并给出警告）。

### 12.2 GROUP BY 分组与 HAVING 过滤

```sql
SELECT column1, column2, ... FROM table GROUP BY column HAVING ...;
```

- `GROUP BY` 用于对查询的结果**分组统计**；
- `HAVING` 子句用于**限制分组显示结果**（对分组后的结果进行过滤）。

```sql
-- 每个部门的平均工资和最高工资
SELECT AVG(sal), MAX(sal), deptno FROM emp GROUP BY deptno;
SELECT FORMAT(AVG(sal), 2), MAX(sal), deptno FROM emp GROUP BY deptno; -- 保留 2 位小数

-- 每个部门的每种岗位的平均工资和最低工资（按多列分组）
SELECT AVG(sal), MIN(sal), deptno, job FROM emp GROUP BY deptno, job;

-- 平均工资低于 2000 的部门号和平均工资
SELECT AVG(sal) AS avg_sal, deptno FROM emp GROUP BY deptno HAVING avg_sal < 2000;
```

写 SQL 的思路：**化繁为简，各个击破**。先写出“各部门的平均工资”，再在此基础上用 `HAVING` 过滤。

---

## 13. 字符串、数学、日期、加密与流程控制函数

> `DUAL` 是亚元表（系统表），可以作为测试表使用：`SELECT 函数(...) FROM DUAL;`。

### 13.1 字符串函数

| 函数 | 作用 |
| --- | --- |
| `CHARSET(str)` | 返回字符串的字符集 |
| `CONCAT(str1, str2, ...)` | 拼接字符串，可以把多列拼成一列 |
| `INSTR(str, substr)` | 返回 substr 在 str 中出现的位置（从 1 开始），没有返回 0 |
| `UCASE(str)` / `LCASE(str)` | 转大写 / 转小写 |
| `LEFT(str, len)` / `RIGHT(str, len)` | 从左边 / 右边取 len 个字符 |
| `LENGTH(str)` | 字符串长度，**按字节**计算（utf8 下一个汉字 3 字节） |
| `REPLACE(str, search, replace)` | 在 str 中用 replace 替换 search |
| `STRCMP(s1, s2)` | 逐字符比较两字符串大小，相等返回 0 |
| `SUBSTRING(str, pos [, len])` | 从 pos 开始（**从 1 开始计算**）取 len 个字符 |
| `LTRIM` / `RTRIM` / `TRIM` | 去除前端 / 后端 / 两端空格 |

```sql
SELECT CONCAT(ename, ' 工作是 ', job) FROM emp;
SELECT ename, REPLACE(job, 'MANAGER', '经理') FROM emp;
-- 练习：以首字母小写的方式显示所有员工的姓名
SELECT CONCAT(LCASE(SUBSTRING(ename, 1, 1)), SUBSTRING(ename, 2)) AS new_name FROM emp;
SELECT CONCAT(LCASE(LEFT(ename, 1)), SUBSTRING(ename, 2)) AS new_name FROM emp;
```

### 13.2 数学函数

| 函数 | 作用 |
| --- | --- |
| `ABS(num)` | 绝对值 |
| `BIN(n)` / `HEX(n)` | 十进制转二进制 / 十六进制 |
| `CONV(num, from_base, to_base)` | 进制转换，如 `CONV(8, 10, 2)` 把十进制 8 转成二进制 |
| `CEILING(n)` | 向上取整，得到不小于 n 的最小整数，`CEILING(-1.1)` = -1 |
| `FLOOR(n)` | 向下取整，得到不大于 n 的最大整数，`FLOOR(-1.1)` = -2 |
| `FORMAT(n, d)` | 保留 d 位小数（四舍五入），`FORMAT(78.125458, 2)` = 78.13 |
| `LEAST(n1, n2, ...)` | 求最小值 |
| `MOD(a, b)` | 求余 |
| `RAND([seed])` | 返回 `[0, 1.0)` 范围的随机数；不带种子每次不同，带固定种子则结果固定 |

### 13.3 日期时间函数

| 函数 | 作用 |
| --- | --- |
| `CURRENT_DATE()` / `CURRENT_TIME()` / `CURRENT_TIMESTAMP()` | 当前日期 / 时间 / 时间戳 |
| `NOW()` | 当前日期时间 |
| `DATE(datetime)` | 取日期部分 |
| `DATE_ADD(date, INTERVAL n 单位)` / `DATE_SUB(...)` | 日期加 / 减，单位可以是 `YEAR`、`MONTH`、`DAY`、`HOUR`、`MINUTE`、`SECOND` 等 |
| `DATEDIFF(d1, d2)` | 两个日期相差的**天数**（d1 - d2） |
| `TIMEDIFF(t1, t2)` | 两个时间相差多长时间 |
| `YEAR()` / `MONTH()` / `DAY()` | 取年 / 月 / 日 |
| `UNIX_TIMESTAMP()` | 返回 1970-01-01 到现在的秒数 |
| `FROM_UNIXTIME(秒数, 格式)` | 把时间戳秒数转成指定格式的日期，如 `'%Y-%m-%d %H:%i:%s'` |

```sql
-- 显示所有新闻，发布日期只显示日期
SELECT id, content, DATE(send_time) FROM mes;
-- 查询 10 分钟内发布的新闻（两种写法）
SELECT * FROM mes WHERE DATE_ADD(send_time, INTERVAL 10 MINUTE) >= NOW();
SELECT * FROM mes WHERE send_time >= DATE_SUB(NOW(), INTERVAL 10 MINUTE);
-- 2011-11-11 和 1990-1-1 相差多少天
SELECT DATEDIFF('2011-11-11', '1990-01-01') FROM DUAL;
-- 1986-11-11 出生，能活 80 岁，还能活多少天
SELECT DATEDIFF(DATE_ADD('1986-11-11', INTERVAL 80 YEAR), NOW()) FROM DUAL;
SELECT FROM_UNIXTIME(1618483484, '%Y-%m-%d') FROM DUAL;
```

- 开发中有时会用一个整数存放时间（Unix 时间戳），再通过 `FROM_UNIXTIME` 转换显示。
- 日期类型可以直接比较大小（注意格式）。

### 13.4 加密和系统函数

| 函数 | 作用 |
| --- | --- |
| `USER()` | 查询当前用户，格式为 `用户@IP地址` |
| `DATABASE()` | 查询当前使用的数据库名称 |
| `MD5(str)` | 计算字符串的 MD5，得到 **32 位**十六进制字符串，课程中用于存放用户密码 |
| `PASSWORD(str)` | 加密函数，MySQL 5.7 及以前的用户密码就是用它加密的（**MySQL 8.0 已移除该函数**） |

```sql
CREATE TABLE hsp_user (
    id INT,
    `name` VARCHAR(32) NOT NULL DEFAULT '',
    pwd CHAR(32) NOT NULL DEFAULT ''   -- MD5 固定 32 位，用 CHAR(32)
);
INSERT INTO hsp_user VALUES (100, '韩顺平', MD5('hsp'));
SELECT * FROM hsp_user WHERE `name` = '韩顺平' AND pwd = MD5('hsp');
SELECT * FROM mysql.user \G   -- 查看 mysql 库中的用户表（数据库.表）
```

> 老师在这里提到了“SQL 注入问题”，详见第 25 章 `PreparedStatement`。另外，现在 MD5 已不适合直接存密码，见“面试重点”。

### 13.5 流程控制函数

| 函数 | 作用 |
| --- | --- |
| `IF(expr1, expr2, expr3)` | expr1 为真返回 expr2，否则返回 expr3 |
| `IFNULL(expr1, expr2)` | expr1 不为 `NULL` 返回 expr1，否则返回 expr2 |
| `CASE WHEN expr1 THEN expr2 WHEN expr3 THEN expr4 ELSE expr5 END` | 类似多重分支 |

```sql
-- comm 为 NULL 则显示 0.0（判断 NULL 要用 IS NULL / IS NOT NULL）
SELECT ename, IF(comm IS NULL, 0.0, comm) FROM emp;
SELECT ename, IFNULL(comm, 0.0) FROM emp;

-- job 是 CLERK 显示职员，MANAGER 显示经理，SALESMAN 显示销售人员，其他正常显示
SELECT ename, (SELECT CASE
        WHEN job = 'CLERK' THEN '职员'
        WHEN job = 'MANAGER' THEN '经理'
        WHEN job = 'SALESMAN' THEN '销售人员'
        ELSE job END) AS 'job'
FROM emp;
```

---

## 14. 查询加强：模糊查询、排序、分页、分组综合

### 14.1 WHERE、LIKE、IS NULL、多列排序

```sql
SELECT * FROM emp WHERE hiredate > '1992-01-01';        -- 日期可以直接比较
SELECT ename, sal FROM emp WHERE ename LIKE 'S%';       -- 首字符为 S
SELECT ename, sal FROM emp WHERE ename LIKE '__O%';     -- 第三个字符为大写 O
SELECT * FROM emp WHERE mgr IS NULL;                    -- 没有上级的雇员
DESC emp;                                               -- 查询表结构
SELECT * FROM emp ORDER BY deptno ASC, sal DESC;        -- 部门号升序，工资降序
```

### 14.2 分页查询 LIMIT

```sql
SELECT ... LIMIT start, rows;  -- 从第 start+1 行开始，取 rows 行（start 从 0 开始）

SELECT * FROM emp ORDER BY empno LIMIT 0, 3; -- 第 1 页
SELECT * FROM emp ORDER BY empno LIMIT 3, 3; -- 第 2 页
SELECT * FROM emp ORDER BY empno LIMIT 6, 3; -- 第 3 页
```

公式：`LIMIT 每页显示记录数 * (第几页 - 1), 每页显示记录数`。

### 14.3 分组函数与分组子句综合

```sql
SELECT COUNT(*), AVG(sal), job FROM emp GROUP BY job;          -- 每种岗位的人数、平均工资
SELECT COUNT(*), COUNT(comm) FROM emp;                         -- 雇员总数、获得补助的雇员数
SELECT COUNT(*), COUNT(IF(comm IS NULL, 1, NULL)) FROM emp;    -- 没有获得补助的雇员数
SELECT COUNT(*), COUNT(*) - COUNT(comm) FROM emp;              -- 同上
SELECT COUNT(DISTINCT mgr) FROM emp;                           -- 管理者总人数
SELECT MAX(sal) - MIN(sal) FROM emp;                           -- 工资最大差额
```

### 14.4 数据分组的总结：子句顺序

如果 `SELECT` 语句同时包含 `GROUP BY`、`HAVING`、`ORDER BY`、`LIMIT`，**顺序必须是**：

```sql
SELECT column1, column2, ...
FROM table_name
[WHERE condition]
[GROUP BY column]
[HAVING condition]
[ORDER BY column]
[LIMIT start, rows];

-- 各部门平均工资，大于 1000 的，按平均工资从高到低排序，取前两行
SELECT deptno, AVG(sal) AS avg_sal
FROM emp
GROUP BY deptno
HAVING avg_sal > 1000
ORDER BY avg_sal DESC
LIMIT 0, 2;
```

---

## 15. 多表查询与自连接

### 15.1 笛卡尔集

多表查询是指基于两个或两个以上的表查询。默认情况下 `SELECT * FROM emp, dept` 会返回两张表行数的乘积（13 × 4 = 52 行），称为**笛卡尔集**，其中大部分是无意义的组合，需要用 `WHERE` 条件过滤。

```sql
-- 显示雇员名、雇员工资及所在部门的名字
SELECT ename, sal, dname, emp.deptno
FROM emp, dept
WHERE emp.deptno = dept.deptno;

-- 部门号为 10 的部门名、员工名和工资
SELECT ename, sal, dname, emp.deptno
FROM emp, dept
WHERE emp.deptno = dept.deptno AND emp.deptno = 10;

-- 各个员工的姓名、工资及其工资级别（非等值连接）
SELECT ename, sal, grade
FROM emp, salgrade
WHERE sal BETWEEN losal AND hisal;
```

要点：

1. 需要指定显示某个表的列时，用 `表.列名`（两张表都有 `deptno`，不指定会报“列名不明确”）。
2. **多表查询的条件不能少于“表的个数 - 1”**，否则会出现笛卡尔集。
3. 写复杂 SQL 的技巧：先写一个简单的，再逐步加入过滤条件。

### 15.2 自连接

自连接是指在**同一张表**上的连接查询（把同一张表当作两张表使用）。

```sql
-- 显示公司员工名字和他的上级的名字
SELECT worker.ename AS '职员名', boss.ename AS '上级名'
FROM emp worker, emp boss
WHERE worker.mgr = boss.empno;
```

特点：

1. 把同一张表当作两张表使用；
2. 需要给表取别名：`表名 表别名`；
3. 列名不明确时，可以指定列的别名：`列名 AS 列的别名`。

---

## 16. 子查询

子查询是指**嵌入在其他 SQL 语句中的 `SELECT` 语句**，也叫嵌套查询。

### 16.1 单行子查询

只返回**一行**数据的子查询。

```sql
-- 显示与 SMITH 同一部门的所有员工
SELECT * FROM emp
WHERE deptno = (SELECT deptno FROM emp WHERE ename = 'SMITH');
```

### 16.2 多行子查询：IN、ALL、ANY

返回**多行**数据的子查询，使用关键字 `IN`。

```sql
-- 和部门 10 的工作相同的雇员的名字、岗位、工资、部门号，但不含 10 号部门自己的雇员
SELECT ename, job, sal, deptno FROM emp
WHERE job IN (SELECT DISTINCT job FROM emp WHERE deptno = 10)
  AND deptno <> 10;

-- ALL：工资比部门 30 的所有员工都高
SELECT ename, sal, deptno FROM emp
WHERE sal > ALL (SELECT sal FROM emp WHERE deptno = 30);
-- 等价写法
SELECT ename, sal, deptno FROM emp
WHERE sal > (SELECT MAX(sal) FROM emp WHERE deptno = 30);

-- ANY：工资比部门 30 的其中一个员工高
SELECT ename, sal, deptno FROM emp
WHERE sal > ANY (SELECT sal FROM emp WHERE deptno = 30);
-- 等价写法
SELECT ename, sal, deptno FROM emp
WHERE sal > (SELECT MIN(sal) FROM emp WHERE deptno = 30);
```

### 16.3 多列子查询

返回**多个列**数据的子查询，语法：`(字段1, 字段2, ...) = (SELECT 字段1, 字段2 FROM ...)`。

```sql
-- 与 ALLEN 的部门和岗位完全相同的所有雇员（不含 ALLEN 本人）
SELECT * FROM emp
WHERE (deptno, job) = (SELECT deptno, job FROM emp WHERE ename = 'ALLEN')
  AND ename != 'ALLEN';

-- 和宋江数学、英语、语文成绩完全相同的学生
SELECT * FROM student
WHERE (math, english, chinese) = (SELECT math, english, chinese FROM student WHERE `name` = '宋江');
```

### 16.4 子查询当作临时表（在 FROM 子句中使用）

**把子查询当作一张临时表**可以解决很多复杂的查询。

```sql
-- ecshop 中各个类别中价格最高的商品
SELECT goods_id, ecs_goods.cat_id, goods_name, shop_price
FROM (SELECT cat_id, MAX(shop_price) AS max_price FROM ecs_goods GROUP BY cat_id) temp, ecs_goods
WHERE temp.cat_id = ecs_goods.cat_id AND temp.max_price = ecs_goods.shop_price;

-- 每个部门工资高于本部门平均工资的人
SELECT ename, sal, temp.avg_sal, emp.deptno
FROM emp, (SELECT deptno, AVG(sal) AS avg_sal FROM emp GROUP BY deptno) temp
WHERE emp.deptno = temp.deptno AND emp.sal > temp.avg_sal;

-- 每个部门工资最高的人
SELECT ename, sal, temp.max_sal, emp.deptno
FROM emp, (SELECT deptno, MAX(sal) AS max_sal FROM emp GROUP BY deptno) temp
WHERE emp.deptno = temp.deptno AND emp.sal = temp.max_sal;

-- 每个部门的信息（部门名、编号、地址）和人员数量
SELECT tmp.*, dname, loc
FROM dept, (SELECT COUNT(*) AS per_num, deptno FROM emp GROUP BY deptno) tmp
WHERE tmp.deptno = dept.deptno;
```

- `表.*` 表示显示该表所有列，可以简化 SQL。
- 多表查询中，只有当多个表的列名**不重复**时，才可以直接写列名。

---

## 17. 表复制与去重

### 17.1 自我复制（蠕虫复制）

为了对某个 SQL 语句进行效率测试，需要海量数据时，可以用此法为表创建海量数据。

```sql
-- 1. 先把 emp 表的记录复制到 my_tab01
INSERT INTO my_tab01 (id, `name`, sal, job, deptno)
SELECT empno, ename, sal, job, deptno FROM emp;

-- 2. 自我复制，每执行一次数据量翻倍
INSERT INTO my_tab01 SELECT * FROM my_tab01;
```

### 17.2 删除表中的重复记录

```sql
CREATE TABLE my_tab02 LIKE emp;          -- 把 emp 表的结构（列）复制到 my_tab02
INSERT INTO my_tab02 SELECT * FROM emp;  -- 执行多次，制造重复记录

-- 去重思路
CREATE TABLE my_tmp LIKE my_tab02;                -- (1) 创建结构相同的临时表
INSERT INTO my_tmp SELECT DISTINCT * FROM my_tab02; -- (2) DISTINCT 处理后复制到临时表
DELETE FROM my_tab02;                             -- (3) 清除原表记录
INSERT INTO my_tab02 SELECT * FROM my_tmp;        -- (4) 把临时表的记录复制回来
DROP TABLE my_tmp;                                -- (5) 删除临时表
```

---

## 18. 合并查询 UNION

有时为了合并多个 `SELECT` 语句的结果，可以使用集合操作符 `UNION`、`UNION ALL`。

```sql
SELECT ename, sal, job FROM emp WHERE sal > 2500       -- 5 条
UNION ALL
SELECT ename, sal, job FROM emp WHERE job = 'MANAGER'; -- 3 条，合并后 8 条，不去重

SELECT ename, sal, job FROM emp WHERE sal > 2500
UNION
SELECT ename, sal, job FROM emp WHERE job = 'MANAGER'; -- 合并后去重
```

| 操作符 | 说明 |
| --- | --- |
| `UNION ALL` | 将两个查询结果合并，**不会去重** |
| `UNION` | 将两个查询结果合并，**会自动去掉重复行** |

---

## 19. 外连接

### 19.1 问题

用前面的多表查询（`WHERE emp.deptno = dept.deptno`）列出部门名称和这些部门的员工，**没有员工的部门（40 号 OPERATIONS）不会显示**。因为前面学的多表查询是根据关联条件显示匹配的记录（内连接），匹配不上的不显示。

### 19.2 左外连接与右外连接

| 类型 | 语法 | 含义 |
| --- | --- | --- |
| 左外连接 | `SELECT ... FROM 表1 LEFT JOIN 表2 ON 条件` | **左侧的表完全显示**，右表没有匹配的显示为 `NULL` |
| 右外连接 | `SELECT ... FROM 表1 RIGHT JOIN 表2 ON 条件` | **右侧的表完全显示**，左表没有匹配的显示为 `NULL` |

```sql
-- stu: (1,jack) (2,tom) (3,kity) (4,nono)；exam: (1,56) (2,76) (11,8)

-- 显示所有人的成绩，没有成绩也要显示姓名和 id，成绩为空
SELECT `name`, stu.id, grade FROM stu LEFT JOIN exam ON stu.id = exam.id;

-- 显示所有成绩，没有名字匹配的显示为空
SELECT `name`, stu.id, grade FROM stu RIGHT JOIN exam ON stu.id = exam.id;

-- 列出部门名称和员工信息，同时列出没有员工的部门
SELECT dname, ename, job FROM dept LEFT JOIN emp ON dept.deptno = emp.deptno;
SELECT dname, ename, job FROM emp RIGHT JOIN dept ON dept.deptno = emp.deptno;
```

左外连接和右外连接可以互相改写（交换两张表的位置即可）。实际开发中，绝大多数使用前面学习的内连接（等值连接）。

---

## 20. 约束

约束用于确保数据库中的数据满足特定的商业规则。MySQL 中的约束包括：`NOT NULL`、`UNIQUE`、`PRIMARY KEY`、`FOREIGN KEY`、`CHECK` 五种。

### 20.1 PRIMARY KEY（主键）

```sql
字段名 字段类型 PRIMARY KEY
```

用于唯一地标识表行的数据，定义主键约束后，该列不能重复。

```sql
CREATE TABLE t17 (
    id INT PRIMARY KEY,   -- id 列是主键
    `name` VARCHAR(32),
    email VARCHAR(32)
);
INSERT INTO t17 VALUES (1, 'jack', 'jack@sohu.com');
INSERT INTO t17 VALUES (1, 'hsp', 'hsp@sohu.com');  -- 失败：主键重复
INSERT INTO t17 VALUES (NULL, 'hsp', 'hsp@sohu.com'); -- 失败：主键不能为 NULL

-- 复合主键（id + name）
CREATE TABLE t18 (
    id INT,
    `name` VARCHAR(32),
    email VARCHAR(32),
    PRIMARY KEY (id, `name`)
);
INSERT INTO t18 VALUES (1, 'tom', 'tom@sohu.com');
INSERT INTO t18 VALUES (1, 'jack', 'jack@sohu.com'); -- 可以
INSERT INTO t18 VALUES (1, 'tom', 'xx@sohu.com');    -- 失败：违反复合主键
```

细节：

1. `PRIMARY KEY` **不能重复，而且不能为 `NULL`**。
2. 一张表**最多只能有一个主键**，但可以是**复合主键**（多列共同组成）。
3. 主键的指定方式有两种：直接在字段名后指定 `字段名 PRIMARY KEY`；在表定义最后写 `PRIMARY KEY(列名)`。
4. 使用 `DESC 表名` 可以看到主键的情况。
5. 在实际开发中，每个表往往都会设计一个主键。

### 20.2 NOT NULL（非空）

```sql
字段名 字段类型 NOT NULL
```

在列上定义 `NOT NULL` 后，插入数据时必须为该列提供数据。

### 20.3 UNIQUE（唯一）

```sql
字段名 字段类型 UNIQUE
```

定义唯一约束后，该列值不能重复。

```sql
CREATE TABLE t21 (id INT UNIQUE, `name` VARCHAR(32), email VARCHAR(32));
INSERT INTO t21 VALUES (1, 'jack', 'jack@sohu.com');
INSERT INTO t21 VALUES (1, 'tom', 'tom@sohu.com');     -- 失败：id 重复
INSERT INTO t21 VALUES (NULL, 'tom', 'tom@sohu.com');  -- 可以，并且可以插入多个 NULL
```

细节：

1. 如果没有指定 `NOT NULL`，则 `UNIQUE` 字段可以有**多个 `NULL`**。
2. 一个列如果是 `UNIQUE NOT NULL`，使用效果类似 `PRIMARY KEY`。
3. 一张表可以有**多个** `UNIQUE` 字段。

### 20.4 FOREIGN KEY（外键）

用于定义**主表和从表之间的关系**：外键约束定义在从表上，主表必须有主键约束或 `UNIQUE` 约束。定义外键约束后，要求外键列数据必须在主表的主键列存在或是为 `NULL`。

```sql
FOREIGN KEY (本表字段名) REFERENCES 主表名(主键名或 UNIQUE 字段名)
```

```sql
-- 主表：班级
CREATE TABLE my_class (
    id INT PRIMARY KEY,
    `name` VARCHAR(32) NOT NULL DEFAULT ''
);
-- 从表：学生
CREATE TABLE my_stu (
    id INT PRIMARY KEY,
    `name` VARCHAR(32) NOT NULL DEFAULT '',
    class_id INT,
    FOREIGN KEY (class_id) REFERENCES my_class(id)
);
INSERT INTO my_class VALUES (100, 'java'), (200, 'web'), (300, 'php');
INSERT INTO my_stu VALUES (1, 'tom', 100);
INSERT INTO my_stu VALUES (4, 'mary', 400);  -- 失败：400 班级不存在
INSERT INTO my_stu VALUES (5, 'king', NULL); -- 可以：外键列没有写 NOT NULL
DELETE FROM my_class WHERE id = 100;         -- 失败：有学生引用该班级，不能随意删除
```

细节：

1. 外键指向的主表的字段，要求是 `PRIMARY KEY` 或者是 `UNIQUE`。
2. 表的存储引擎必须是 **InnoDB**，这样的表才支持外键。
3. 外键字段的类型要和主键字段的类型一致（长度可以不同）。
4. 外键字段的值必须在主键字段中出现过，或者为 `NULL`（前提是外键字段允许为 `NULL`）。
5. 一旦建立主外键的关系，数据就不能随意删除了：主表中被引用的记录不能直接删除，要先删除从表中相关记录。

### 20.5 CHECK

用于强制行数据必须满足的条件。

```sql
CREATE TABLE t23 (
    id INT PRIMARY KEY,
    `name` VARCHAR(32),
    sex VARCHAR(6) CHECK (sex IN ('man', 'woman')),
    sal DOUBLE CHECK (sal > 1000 AND sal < 2000)
);
INSERT INTO t23 VALUES (1, 'jack', 'mid', 1); -- MySQL 5.7 中可以插入成功
```

- 课程中的 **MySQL 5.7 不支持 `CHECK`，只做语法校验，但不会生效**；Oracle、SQL Server 中是真正生效的。
- 版本补充：**MySQL 8.0.16 起 `CHECK` 约束真正生效**，上面这条插入在 8.0.16+ 会报错。
- 在 5.7 中想限制取值，可以使用 `ENUM` 类型（会生效），或者在程序中校验。

### 20.6 商店售货系统表设计案例

商店数据库 `shop_db` 包含三张表，要求：每个表的主外键；客户姓名不能为空；电邮不能重复；客户性别只能是“男”或“女”；单价在 1.0～9999.99 之间。

```sql
CREATE TABLE goods (
    goods_id INT PRIMARY KEY,
    goods_name VARCHAR(64) NOT NULL DEFAULT '',
    unitprice DECIMAL(10, 2) NOT NULL DEFAULT 0
        CHECK (unitprice >= 1.0 AND unitprice <= 9999.99),
    category INT NOT NULL DEFAULT 0,
    provider VARCHAR(64) NOT NULL DEFAULT ''
);

CREATE TABLE customer (
    customer_id CHAR(8) PRIMARY KEY,       -- 由程序员决定
    `name` VARCHAR(64) NOT NULL DEFAULT '',
    address VARCHAR(64) NOT NULL DEFAULT '',
    email VARCHAR(64) UNIQUE NOT NULL,
    sex ENUM('男', '女') NOT NULL,          -- 使用枚举类型，是生效的
    card_Id CHAR(18)
);

CREATE TABLE purchase (
    order_id INT UNSIGNED PRIMARY KEY,
    customer_id CHAR(8) NOT NULL DEFAULT '',
    goods_id INT NOT NULL DEFAULT 0,
    nums INT NOT NULL DEFAULT 0,
    FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    FOREIGN KEY (goods_id) REFERENCES goods(goods_id)
);
```

---

## 21. 自增长

### 21.1 基本介绍

问题：希望添加记录时，某一列（如 id）从 1 开始自动增长，不用手动维护。

```sql
字段名 整型 PRIMARY KEY AUTO_INCREMENT
```

添加自增长字段的方式：

```sql
INSERT INTO xxx (字段1, 字段2, ...) VALUES (NULL, '值', ...); -- 自增列给 NULL
INSERT INTO xxx (字段2, ...) VALUES ('值1', '值2', ...);     -- 不写自增列
INSERT INTO xxx VALUES (NULL, '值1', ...);                  -- 所有列都写，自增列给 NULL
```

### 21.2 使用细节

```sql
CREATE TABLE t24 (
    id INT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(32) NOT NULL DEFAULT '',
    `name` VARCHAR(32) NOT NULL DEFAULT ''
);
INSERT INTO t24 VALUES (NULL, 'tom@qq.com', 'tom');            -- id = 1
INSERT INTO t24 (email, `name`) VALUES ('hsp@sohu.com', 'hsp'); -- id = 2

-- 修改默认的自增长开始值
CREATE TABLE t25 (
    id INT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(32) NOT NULL DEFAULT '',
    `name` VARCHAR(32) NOT NULL DEFAULT ''
);
ALTER TABLE t25 AUTO_INCREMENT = 100;
INSERT INTO t25 VALUES (NULL, 'mary@qq.com', 'mary'); -- id = 100
INSERT INTO t25 VALUES (666, 'hsp@qq.com', 'hsp');    -- 指定值 666，下一次自增从 667 开始
```

1. 一般来说自增长是和 `PRIMARY KEY` 配合使用的。
2. 自增长也可以单独使用，但需要配合 `UNIQUE`（自增列必须是索引列）。
3. 自增长修饰的字段一般为整数型（虽然小数也可以，但非常少这样使用）。
4. 自增长默认从 1 开始，也可以通过 `ALTER TABLE 表名 AUTO_INCREMENT = 新的开始值;` 修改。
5. 如果添加数据时给自增长字段（列）**指定了值，则以指定的值为准**；之后的自增从当前最大值 + 1 开始。一般来说，如果指定了自增长，就按照自增长的规则来添加数据。

---

## 面试重点

> 本节按主题汇总 MySQL 基础部分（SQL 语法、数据类型、查询、约束）的常见面试题，范围不局限于课程代码。【高频】表示几乎必问，【中频】表示经常出现或作为追问。索引、事务、锁、MVCC 等进阶内容不在本章页码范围内，这里只在相关题目中点到为止。

### 一、SQL 基础与数据类型

### Q1：SQL 语句分为哪几类？【中频】

- **DDL**（`CREATE`、`ALTER`、`DROP`、`TRUNCATE`）：定义结构；
- **DML**（`INSERT`、`UPDATE`、`DELETE`）：操作数据；
- **DQL**（`SELECT`）：查询数据；
- **DCL**（`GRANT`、`REVOKE`）：权限控制；
- 有的资料还单独列出 **TCL**（`COMMIT`、`ROLLBACK`、`SAVEPOINT`）：事务控制。

注意：DDL 在 MySQL 中会**隐式提交**当前事务，不能回滚（详见上文第 3.3 节）。

### Q2：CHAR 和 VARCHAR 的区别？【高频】

| 对比 | `CHAR(n)` | `VARCHAR(n)` |
| --- | --- | --- |
| 长度 | 定长，不足用空格补齐 | 变长，按实际长度存储 |
| 最大长度 | 255 字符 | 65535 字节（受编码和行长度限制） |
| 额外开销 | 无 | 1～2 字节记录长度 |
| 尾部空格 | 读取时会去掉尾部空格 | 保留尾部空格 |
| 适用 | 定长数据：手机号、身份证、MD5 值、状态码 | 长度变化较大的数据：姓名、地址、描述 |

- 两者括号中的 n 都是**字符数**，不是字节数（MySQL 5.0 之后），详见上文第 6.5 节。
- `VARCHAR(50)` 和 `VARCHAR(200)` 存 `'hello'` 占用的磁盘空间相同，但定义过长会让排序、临时表等操作按最大长度分配内存，所以长度应按需设置。

### Q3：金额应该用什么类型存储？DECIMAL 和 FLOAT/DOUBLE 有什么区别？【高频】

- `FLOAT`/`DOUBLE` 是二进制浮点数，**近似值**，存在精度丢失（如 `0.1 + 0.2` 不等于 `0.3`），详见上文第 6.4 节的演示。
- `DECIMAL(M,D)` 以十进制方式**精确存储**，适合金额等对精度要求高的场景。
- 另一种常见做法是用 `BIGINT` 存“分”为单位的整数，计算和比较都更快。
- 对应到 Java：`DECIMAL` 映射为 `BigDecimal`，不要用 `double` 接收金额。

### Q4：DATETIME 和 TIMESTAMP 有什么区别？【高频】

| 对比 | `DATETIME` | `TIMESTAMP` |
| --- | --- | --- |
| 范围 | `1000-01-01 00:00:00` ～ `9999-12-31 23:59:59` | `1970-01-01 00:00:01` UTC ～ `2038-01-19 03:14:07` UTC |
| 存储空间 | 8 字节（MySQL 5.6.4 之后为 5 字节 + 小数秒部分） | 4 字节（+ 小数秒部分） |
| 时区 | 与时区无关，存什么取什么 | 存储时转换为 UTC，读取时按当前会话时区转换回来 |
| 自动更新 | 5.6.5 起也支持 `DEFAULT CURRENT_TIMESTAMP` / `ON UPDATE` | 支持（详见上文第 6.6 节） |

- `TIMESTAMP` 有 **2038 年问题**，新系统中对长期数据更推荐 `DATETIME`。
- 涉及多时区的系统，常见做法是统一存 UTC，或用 `BIGINT` 存时间戳。

### Q5：`INT(11)` 中的 11 是什么意思？【中频】

- 它是**显示宽度**，不影响存储范围和占用空间，`INT` 永远是 4 字节、范围 -2^31～2^31-1。显示宽度只在配合 `ZEROFILL` 时有效果（不足宽度左侧补 0）。
- 与 `CHAR(11)`、`VARCHAR(11)` 中表示长度的数字含义完全不同。
- 版本差异：**MySQL 8.0.17 起整数类型的显示宽度和 `ZEROFILL` 已被废弃**，`SHOW CREATE TABLE` 中也不再显示 `INT(11)`。

### Q6：MySQL 中的 utf8 和 utf8mb4 有什么区别？【高频】

1. MySQL 的 `utf8` 实际上是 **`utf8mb3`**，每个字符最多 3 字节，**无法存储 4 字节字符**，如 emoji（😀）和部分生僻汉字，插入时会报错或被截断。
2. `utf8mb4` 才是完整的 UTF-8，每个字符最多 4 字节。**新项目应统一使用 `utf8mb4`**。
3. 版本差异：MySQL 5.7 默认字符集为 `latin1`；**MySQL 8.0 默认字符集改为 `utf8mb4`，默认校对规则为 `utf8mb4_0900_ai_ci`**。
4. 校对规则后缀：`_ci` 不区分大小写，`_cs` 区分大小写，`_bin` 按二进制比较（区分大小写），详见上文第 4.1 节。
5. JDBC 连接也要配置对应的编码（`characterEncoding=utf8` 时驱动会根据服务器配置使用 `utf8mb4`，具体行为与驱动版本有关）。

### 二、增删改查

### Q7：DELETE、TRUNCATE、DROP 有什么区别？【高频】

| 对比 | `DELETE` | `TRUNCATE` | `DROP` |
| --- | --- | --- | --- |
| 类型 | DML | DDL | DDL |
| 删除内容 | 删除数据（可带 `WHERE` 删除部分行） | 删除表中**全部数据**，保留表结构 | 删除**整张表**（结构 + 数据 + 索引） |
| 能否回滚 | 在事务中可以回滚 | 不能回滚（隐式提交） | 不能回滚 |
| 速度 | 逐行删除，最慢，会记录 undo log | 快，相当于重建表 | 最快 |
| 自增值 | 不重置 | **重置**为初始值 | 表都没了 |
| 触发器 | 会触发 `DELETE` 触发器 | 不会触发 | 不会触发 |

记忆：要删部分数据用 `DELETE`；清空表用 `TRUNCATE`；表不要了用 `DROP`。生产环境执行 `DELETE`/`UPDATE` 前务必确认 `WHERE` 条件（详见上文第 9、10 节）。

### Q8：WHERE 和 HAVING 有什么区别？【高频】

| 对比 | `WHERE` | `HAVING` |
| --- | --- | --- |
| 作用时机 | **分组前**过滤行 | **分组后**过滤组 |
| 能否使用聚合函数 | 不能（如 `WHERE AVG(sal) > 2000` 报错） | 可以 |
| 使用位置 | `GROUP BY` 之前 | `GROUP BY` 之后 |

- 能用 `WHERE` 过滤的条件尽量写在 `WHERE` 中，先减少参与分组的数据量，效率更高。
- `HAVING` 中使用 `SELECT` 别名（如上文第 12.2 节的 `HAVING avg_sal < 2000`）是 **MySQL 的扩展**，标准 SQL 和部分数据库不支持。

### Q9：一条 SELECT 语句各子句的执行顺序是怎样的？【高频】

书写顺序：`SELECT → FROM → WHERE → GROUP BY → HAVING → ORDER BY → LIMIT`（详见上文第 14.4 节）。

逻辑执行顺序：

```
FROM / JOIN ... ON   确定数据来源，多表时先做连接
→ WHERE              过滤行
→ GROUP BY           分组
→ 聚合函数计算
→ HAVING             过滤分组
→ SELECT             选出列、计算表达式、起别名
→ DISTINCT           去重
→ ORDER BY           排序（因此可以使用 SELECT 中的别名）
→ LIMIT              取指定行
```

由此可以解释：为什么 `WHERE` 中不能用 `SELECT` 别名和聚合函数，而 `ORDER BY` 中可以用别名。（这是逻辑顺序，优化器实际执行时可能调整。）

### Q10：`COUNT(*)`、`COUNT(1)`、`COUNT(列)` 有什么区别？【高频】

1. `COUNT(*)` 和 `COUNT(1)`：统计**行数**，包括值为 `NULL` 的行。在 InnoDB 中两者执行方式相同，没有性能差别（MySQL 官方文档说明 InnoDB 对 `SELECT COUNT(*)` 和 `SELECT COUNT(1)` 的处理方式一样）。
2. `COUNT(列)`：统计该列**非 `NULL`** 值的个数，详见上文第 12.1 节的 `t15` 例子和第 14.3 节“获得补助的雇员数”。
3. `COUNT(DISTINCT 列)`：统计去重后的非 `NULL` 值个数。
4. 补充：InnoDB 因为 MVCC，不保存表的精确行数，`COUNT(*)` 需要扫描（优化器会选择最小的索引来扫描）；MyISAM 会保存总行数，不带 `WHERE` 的 `COUNT(*)` 很快。

### Q11：SQL 中 NULL 有哪些需要注意的地方？【中频】

1. 判断 `NULL` 必须用 `IS NULL` / `IS NOT NULL`，`= NULL` 的结果是 `UNKNOWN`，查不到任何数据（详见上文第 13.5 节）。
2. `NULL` 参与算术运算结果为 `NULL`，如 `sal + comm` 在 `comm` 为 `NULL` 时为 `NULL`，需要用 `IFNULL(comm, 0)` 处理。
3. 聚合函数（`COUNT(列)`、`SUM`、`AVG`、`MAX`、`MIN`）会**忽略 `NULL`**，`AVG` 的分母不包括 `NULL` 行。
4. **`NOT IN` 的陷阱**：如果子查询结果中含有 `NULL`，`x NOT IN (子查询)` 对所有行都不为真，结果为空。可以改写为 `NOT EXISTS` 或在子查询中过滤 `IS NOT NULL`。
5. `UNIQUE` 列允许多个 `NULL`（详见上文第 20.3 节）。
6. 设计上建议字段尽量 `NOT NULL DEFAULT ...`（课程中的建表语句就是这样写的），减少 `NULL` 带来的判断复杂度。

### Q12：LIMIT 深分页为什么慢？怎么优化？【高频】

1. `LIMIT 1000000, 10` 并不是直接跳到第 1000000 行，而是要先**读取前 1000010 行再丢弃前 1000000 行**，偏移量越大越慢；如果还需要回表，代价更大。
2. 优化方案：
   - **基于上一页最大 ID 查询**（游标/书签法）：`SELECT * FROM emp WHERE empno > 上一页最后的empno ORDER BY empno LIMIT 10;`，利用主键索引直接定位，适合“下一页”式的翻页；
   - **延迟关联（子查询先查主键）**：`SELECT e.* FROM emp e JOIN (SELECT empno FROM emp ORDER BY empno LIMIT 1000000, 10) t ON e.empno = t.empno;`，子查询只扫描索引（覆盖索引），减少回表；
   - 业务上限制最大页数，或者改用搜索引擎（如 Elasticsearch）。
3. 分页公式详见上文第 14.2 节。

### 三、多表查询

### Q13：内连接、左连接、右连接有什么区别？什么是笛卡尔积？【高频】

| 连接 | 写法 | 结果 |
| --- | --- | --- |
| 交叉连接（笛卡尔积） | `FROM a, b`（无条件）或 `a CROSS JOIN b` | 行数 = a 的行数 × b 的行数 |
| 内连接 | `FROM a, b WHERE 条件` 或 `a [INNER] JOIN b ON 条件` | 只返回两边都匹配的行 |
| 左外连接 | `a LEFT JOIN b ON 条件` | 左表全部 + 右表匹配的行，右表无匹配填 `NULL` |
| 右外连接 | `a RIGHT JOIN b ON 条件` | 右表全部 + 左表匹配的行，左表无匹配填 `NULL` |
| 全外连接 | `FULL JOIN` | 两边全部；**MySQL 不支持**，可用 `LEFT JOIN ... UNION ... RIGHT JOIN` 模拟 |

- 多表查询条件少于“表数 - 1”就会产生笛卡尔积（详见上文第 15.1 节）。
- 外连接中 `ON` 和 `WHERE` 的区别：`ON` 是连接条件，左连接时左表的行无论 `ON` 是否满足都会保留；`WHERE` 是连接后的过滤，把右表的条件写进 `WHERE` 会过滤掉 `NULL` 行，左连接实际上就变成了内连接。
- 自连接（详见上文第 15.2 节）是把同一张表起两个别名做连接，常用于员工-上级、分类-父分类这类层级关系。

### Q14：UNION 和 UNION ALL 的区别？【中频】

- `UNION` 合并后**去重**（还会产生排序/临时表的开销），`UNION ALL` **不去重**，直接拼接，效率更高（详见上文第 18 节）。
- 确定没有重复或不需要去重时，优先用 `UNION ALL`。
- 要求：各 `SELECT` 的**列数相同**，对应列类型兼容；结果的列名以第一个 `SELECT` 为准；`ORDER BY` 放在最后对整体结果排序。

### Q15：IN 和 EXISTS 有什么区别？子查询有哪几种？【中频】

1. 子查询分类（详见上文第 16 节）：单行子查询（`=`、`>` 等比较）、多行子查询（`IN`、`ALL`、`ANY`）、多列子查询、`FROM` 中的子查询（派生表/临时表）。
2. `IN`：先执行子查询得到结果集，再判断外层的值是否在其中；`EXISTS`：对外层的每一行，执行子查询判断**是否存在**满足条件的行（相关子查询），返回 `TRUE`/`FALSE`，子查询中写 `SELECT 1` 即可。
3. 经验规则：**子查询结果集小、外表大，用 `IN`；外表小、子查询表大，用 `EXISTS`**。不过 MySQL 5.6 起优化器会把很多 `IN` 子查询转换为半连接（semi-join），8.0 对 `EXISTS` 也做了类似优化，实际以 `EXPLAIN` 为准。
4. `NOT IN` 遇到 `NULL` 的陷阱见 Q11，`NOT EXISTS` 没有这个问题。
5. `> ALL (子查询)` 等价于 `> (SELECT MAX(...))`，`> ANY` 等价于 `> (SELECT MIN(...))`，后者通常更直观。

### Q16：如何删除表中的重复数据？【中频】

1. 课程方法（详见上文第 17.2 节）：建临时表 → `INSERT ... SELECT DISTINCT *` → 清空原表 → 复制回来 → 删除临时表。适合完全重复的行。
2. 有主键、按某些列判断重复时，保留 id 最小的一条：

```sql
DELETE t1 FROM my_tab t1
JOIN my_tab t2 ON t1.ename = t2.ename AND t1.id > t2.id;
```

3. MySQL 8.0 可以使用窗口函数 `ROW_NUMBER() OVER (PARTITION BY 重复列 ORDER BY id)` 找出序号大于 1 的行再删除。
4. 防止产生重复：在业务唯一的列上建 `UNIQUE` 约束，插入时可配合 `INSERT IGNORE` 或 `INSERT ... ON DUPLICATE KEY UPDATE`。

### 四、约束与表设计

### Q17：主键和唯一约束有什么区别？【高频】

| 对比 | `PRIMARY KEY` | `UNIQUE` |
| --- | --- | --- |
| 是否允许 `NULL` | 不允许 | 允许，且可以有多个 `NULL` |
| 每张表数量 | 最多 1 个（可以是复合主键） | 可以有多个 |
| 索引 | 自动创建主键索引；InnoDB 中就是**聚簇索引**，数据按主键组织 | 自动创建唯一索引（二级索引） |

- `UNIQUE NOT NULL` 效果上类似主键（详见上文第 20.3 节）；InnoDB 表如果没有定义主键，会选第一个非空唯一索引作为聚簇索引，都没有则生成隐藏的 row_id。
- 主键选择：推荐使用**无业务含义、单调递增**的整数（自增 ID 或雪花算法 ID），避免用身份证号、UUID 等长且无序的值作为 InnoDB 主键（随机插入会导致页分裂、索引变大）。

### Q18：外键有什么作用？为什么很多公司不建议使用物理外键？【中频】

1. 作用：保证**参照完整性**，从表的外键值必须在主表中存在或为 `NULL`，主表被引用的记录不能随意删除（详见上文第 20.4 节）；还可以配置 `ON DELETE CASCADE` / `SET NULL` 等级联操作。
2. 不建议使用物理外键的原因（《阿里巴巴 Java 开发手册》明确“不得使用外键与级联，一切外键概念必须在应用层解决”）：
   - 每次增删改都要检查关联表，影响性能，高并发下可能增加锁竞争；
   - 级联更新/删除不可控，可能一条语句影响大量数据；
   - 不利于**分库分表**和数据迁移；
   - 表之间耦合紧，测试造数据、修数据麻烦。
3. 实践：保留逻辑上的外键字段（如 `class_id`），在应用层保证一致性；小型项目、内部系统使用物理外键也是可以的。

### Q19：自增主键有哪些需要注意的问题？【中频】

1. **自增值不连续**是正常的：插入失败（如唯一键冲突）、事务回滚、批量插入预分配等都会“消耗”自增值而不回退。
2. 手动指定一个更大的值后，后续从该值 + 1 开始（详见上文第 21.2 节）；`TRUNCATE` 会重置自增值，`DELETE` 不会。
3. **版本差异**：MySQL 5.7 及以前，InnoDB 的自增计数器只保存在内存中，重启后会重新取 `MAX(id) + 1`，可能导致删除的最大 ID 被重新使用；**MySQL 8.0 起自增计数器会持久化**，重启后不会回退。
4. 自增主键的优点：有序插入，B+ 树页分裂少，占用空间小；缺点：分库分表时会冲突、容易被猜测数据量，分布式场景常用雪花算法、号段模式等全局 ID 方案。
5. `innodb_autoinc_lock_mode` 控制自增锁模式，MySQL 8.0 默认为 2（交错模式），批量插入时自增值可能不连续。

### Q20：数据库里如何安全地存储用户密码？只用 MD5 可以吗？【中频】

1. 课程中用 `MD5('hsp')` 存密码（详见上文第 13.4 节），只是演示函数用法。**直接 MD5 已经不安全**：MD5 计算速度快，存在大量彩虹表，常见密码可以被直接反查。
2. 推荐做法：使用**加盐的慢哈希算法**，如 **BCrypt**、SCrypt、Argon2、PBKDF2，每个用户使用随机盐；Spring Security 中的 `BCryptPasswordEncoder` 就是 BCrypt 的实现。
3. 哈希应该在**应用层**计算，而不是把明文密码通过 SQL 传给数据库（明文可能出现在日志、慢查询记录中）。
4. 查询时用 `PreparedStatement` 防止 **SQL 注入**（详见第 25 章）。
5. MySQL 自身的 `PASSWORD()` 函数在 8.0 已被移除，MySQL 8.0 默认的用户认证插件是 `caching_sha2_password`（5.7 为 `mysql_native_password`）。

---

## 本章重点回顾

- [ ] MySQL 的本质：DBMS → 数据库 → 表 → 行/列；默认端口 3306；`mysql -h -P -u -p` 连接，`-p` 和密码之间不能有空格。
- [ ] SQL 分类：DDL（`CREATE`/`ALTER`/`DROP`）、DML（`INSERT`/`UPDATE`/`DELETE`）、DQL（`SELECT`）、DCL（`GRANT`/`REVOKE`）。
- [ ] 建库可指定字符集和校对规则：`utf8_bin` 区分大小写，`utf8_general_ci` 不区分；名字冲突关键字时用反引号。
- [ ] 备份：`mysqldump -u root -p -B 库1 库2 > 文件`（备份表不加 `-B`）；恢复：在 mysql 命令行中 `source 文件`。
- [ ] 整数默认有符号，`UNSIGNED` 无符号；`BIT(m)` m 为 1～64；金额等精确小数用 `DECIMAL(M,D)`（M ≤ 65，D ≤ 30）。
- [ ] `CHAR` 定长最大 255 字符，`VARCHAR` 变长最大 65535 字节（utf8 最多 21844 字符，gbk 最多 32766 字符）；括号中的数字是字符数；定长数据用 `CHAR`；更长用 `TEXT`/`MEDIUMTEXT`/`LONGTEXT`。
- [ ] `TIMESTAMP` 配置 `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` 可自动更新时间。
- [ ] 修改表：`ADD`、`MODIFY`、`DROP`、`CHANGE`（改列名）、`RENAME TABLE`、`CHARACTER SET`；`DESC` 查看表结构。
- [ ] `INSERT`：类型、长度、位置要对应；字符和日期加单引号；多行 `VALUES (),()`；所有列可省略字段名；不给值时用默认值或 `NULL`。
- [ ] `UPDATE`/`DELETE` 不带 `WHERE` 会影响所有行；`DELETE` 不能删除某一列的值，也不能删除表（用 `DROP TABLE`）。
- [ ] `DISTINCT` 要求查询的所有列都相同才去重；`BETWEEN ... AND ...` 是闭区间；`LIKE` 中 `%` 匹配 0～多个字符，`_` 匹配单个字符；判断空值用 `IS NULL`。
- [ ] `COUNT(*)` 统计行数，`COUNT(列)` 排除 `NULL`；`GROUP BY` 分组，`HAVING` 过滤分组结果。
- [ ] 子句顺序：`SELECT → FROM → WHERE → GROUP BY → HAVING → ORDER BY → LIMIT`；分页公式 `LIMIT 每页条数 * (页码 - 1), 每页条数`。
- [ ] 常用函数：`CONCAT`、`SUBSTRING`（从 1 开始）、`LENGTH`（按字节）、`REPLACE`、`FORMAT`、`CEILING`/`FLOOR`、`NOW`、`DATE_ADD`/`DATE_SUB`、`DATEDIFF`、`FROM_UNIXTIME`、`MD5`、`IF`、`IFNULL`、`CASE WHEN`；测试函数可以用 `DUAL` 表。
- [ ] 多表查询的条件不能少于“表数 - 1”，否则产生笛卡尔集；列名冲突时用 `表.列`；自连接要给表取别名。
- [ ] 子查询：单行（`=`）、多行（`IN`、`ALL`、`ANY`）、多列（`(a, b) = (SELECT a, b ...)`）、在 `FROM` 中当临时表使用。
- [ ] 蠕虫复制 `INSERT INTO t SELECT * FROM t`；`CREATE TABLE 新表 LIKE 旧表` 复制结构；去重借助临时表 + `DISTINCT`。
- [ ] `UNION ALL` 合并不去重，`UNION` 合并并去重。
- [ ] 外连接：`LEFT JOIN` 左表全显示，`RIGHT JOIN` 右表全显示，匹配不上的显示 `NULL`。
- [ ] 约束：主键不能重复、不能为 `NULL`、每表最多一个（可复合）；`UNIQUE` 可以有多个、可以有多个 `NULL`；外键要求主表字段为主键或唯一、引擎为 InnoDB、类型一致；MySQL 5.7 的 `CHECK` 不生效（8.0.16 起生效），可用 `ENUM` 替代。
- [ ] 自增长一般配合主键使用，默认从 1 开始，`ALTER TABLE 表 AUTO_INCREMENT = n` 修改起始值；手动指定值则以指定值为准。
