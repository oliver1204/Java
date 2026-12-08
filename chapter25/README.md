# 第 25 章 JDBC 和数据库连接池

> 本章主线：**JDBC 基本操作 → 封装 JDBCUtils → 事务、批处理 → 连接池（C3P0 / Druid）→ Apache DBUtils → BasicDAO 分层**。
> 每一步都是为了解决上一步的问题：代码重复、SQL 注入、连接开销大、结果集难用、DAO 代码重复。

依赖 jar（放在 `libs` 目录并 Add as Library）：`mysql-connector-java-5.1.37-bin.jar`、`c3p0-0.9.1.2.jar`、`druid-1.1.10.jar`、`commons-dbutils-1.3.jar`。
配置文件放在 `src` 下：`mysql.properties`、`c3p0-config.xml`、`druid.properties`。

## 目录

1. [JDBC 原理与接口规范模拟](#1-jdbc-原理与接口规范模拟)
2. [JDBC 程序编写步骤](#2-jdbc-程序编写步骤)
3. [获取数据库连接的五种方式](#3-获取数据库连接的五种方式)
4. [ResultSet 结果集](#4-resultset-结果集)
5. [Statement 与 SQL 注入](#5-statement-与-sql-注入)
6. [PreparedStatement 预处理](#6-preparedstatement-预处理)
7. [JDBC API 小结](#7-jdbc-api-小结)
8. [封装 JDBCUtils 工具类](#8-封装-jdbcutils-工具类)
9. [事务](#9-事务)
10. [批处理](#10-批处理)
11. [传统获取连接的问题](#11-传统获取连接的问题)
12. [数据库连接池原理](#12-数据库连接池原理)
13. [C3P0 连接池](#13-c3p0-连接池)
14. [Druid（德鲁伊）连接池与 JDBCUtilsByDruid](#14-druid德鲁伊连接池与-jdbcutilsbydruid)
15. [ResultSet 的问题与封装到 ArrayList](#15-resultset-的问题与封装到-arraylist)
16. [Apache DBUtils](#16-apache-dbutils)
17. [BasicDAO 与分层设计](#17-basicdao-与分层设计)
18. [面试重点](#面试重点)
19. [本章重点回顾](#本章重点回顾)

---

## 1. JDBC 原理与接口规范模拟

### 概念

1. JDBC（Java Database Connectivity）为访问**不同的数据库**提供了**统一的接口**，为使用者屏蔽了细节问题。
2. Java 程序员使用 JDBC，可以连接任何**提供了 JDBC 驱动程序**的数据库系统，从而完成对数据库的各种操作。
3. JDBC 的 API 是一系列接口，统一和规范了应用程序与数据库的连接、执行 SQL 语句、得到返回结果等操作，相关类和接口在 `java.sql` 与 `javax.sql` 包中。

```text
              Java 程序
                 │  调用
                 v
       JDBC API（java.sql 接口规范）
         │            │            │
   MySQL 驱动     Oracle 驱动    SQL Server 驱动   ← 各数据库厂商实现接口（打成 jar 包）
         │            │            │
       MySQL       Oracle       SQL Server
```

### 模拟：接口规范 + 厂商实现

```java
// Java 规定的 jdbc 接口
public interface JdbcInterface {
    Object getConnection();  // 连接
    void crud();             // 增删改查
    void close();            // 关闭连接
}
// MySQL 厂商实现
public class MysqlJdbcImpl implements JdbcInterface { ... }
// Oracle 厂商实现
public class OracleJdbcImpl implements JdbcInterface { ... }

// 程序员面向接口编程
JdbcInterface jdbcInterface = new MysqlJdbcImpl();
jdbcInterface.getConnection();   // 通过接口调用实现类 [动态绑定]
jdbcInterface.crud();
jdbcInterface.close();

jdbcInterface = new OracleJdbcImpl();  // 换数据库，调用代码不变
```

要点：

1. **接口由 Java 定义，实现由厂商提供**。程序员只需要面向接口编程，换数据库时调用代码基本不用改。
2. 这里用到的是面向对象中的**接口 + 多态（动态绑定）**。

示例代码：`jdbc/myjdbc/`

---

## 2. JDBC 程序编写步骤

1. **注册驱动**：加载 `Driver` 类
2. **获取连接**：得到 `Connection`
3. **执行增删改查**：发送 SQL 给 MySQL 执行
4. **释放资源**：关闭相关连接

前置工作：在项目下创建 `libs` 文件夹，把 `mysql.jar` 拷贝进去，右键 *Add as Library* 加入项目。

```java
// 1. 注册驱动
Driver driver = new Driver();    // com.mysql.jdbc.Driver

// 2. 得到连接
String url = "jdbc:mysql://localhost:3306/hsp_db02";
Properties properties = new Properties();
properties.setProperty("user", "root");     // user 和 password 这两个 key 是规定好的
properties.setProperty("password", "hsp");
Connection connect = driver.connect(url, properties);

// 3. 执行 sql
String sql = "delete from actor where id = 1";
Statement statement = connect.createStatement();  // 用于执行静态 SQL 并返回结果的对象
int rows = statement.executeUpdate(sql);          // dml 语句返回影响的行数
System.out.println(rows > 0 ? "成功" : "失败");

// 4. 关闭连接资源
statement.close();
connect.close();
```

### URL 解读：`jdbc:mysql://localhost:3306/hsp_db02`

| 部分 | 含义 |
| --- | --- |
| `jdbc:mysql://` | 规定好的协议，表示通过 jdbc 的方式连接 mysql |
| `localhost` | 主机，可以是 IP 地址 |
| `3306` | mysql 监听的端口 |
| `hsp_db02` | 连接到 mysql DBMS 的哪个数据库 |

注意事项：

1. **mysql 的连接本质就是前面学过的 socket 连接**，所以连接是宝贵资源，用完一定要关闭。
2. 关闭顺序与打开顺序相反：先 `ResultSet`，再 `Statement`，最后 `Connection`。
3. `executeUpdate` 用于 DML（insert / update / delete），返回影响行数；返回 0 不代表出错，可能只是没有匹配的行。

示例代码：`jdbc/Jdbc01.java`

---

## 3. 获取数据库连接的五种方式

| 方式 | 关键代码 | 特点 / 问题 |
| --- | --- | --- |
| 1 | `new com.mysql.jdbc.Driver()` + `driver.connect(url, props)` | 静态加载，直接依赖第三方 `Driver` 类，**灵活性差、依赖性强** |
| 2 | `Class.forName("com.mysql.jdbc.Driver").newInstance()` + `driver.connect` | 用反射**动态加载**，更灵活，减少依赖 |
| 3 | 反射得到 driver + `DriverManager.registerDriver(driver)` + `DriverManager.getConnection(url, user, pwd)` | 用 `DriverManager` 替代 `Driver` 进行统一管理 |
| 4 | `Class.forName("com.mysql.jdbc.Driver")` + `DriverManager.getConnection(...)` | **加载 Driver 类时自动完成注册**，代码最简；使用最多 |
| 5 | 方式 4 + 从 `mysql.properties` 读取 user/password/url/driver | **推荐**：连接信息写在配置文件，更灵活 |

### 方式 4 为什么不用手动注册？—— 看 Driver 源码

```java
public class Driver extends NonRegisteringDriver implements java.sql.Driver {
    static {
        try {
            DriverManager.registerDriver(new Driver());
        } catch (SQLException var1) {
            throw new RuntimeException("Can't register driver!");
        }
    }
}
```

1. 静态代码块在**类加载（初始化）时会执行一次**；
2. 其中执行了 `DriverManager.registerDriver(new Driver())`；
3. 所以 `Class.forName("com.mysql.jdbc.Driver")` 加载类时，注册 driver 的工作就已经完成了。

### 方式 5：配置文件

`src/mysql.properties`：

```properties
user=root
password=hsp
url=jdbc:mysql://localhost:3306/hsp_db02?rewriteBatchedStatements=true
driver=com.mysql.jdbc.Driver
```

```java
Properties properties = new Properties();
properties.load(new FileInputStream("src\\mysql.properties"));
String user = properties.getProperty("user");
String password = properties.getProperty("password");
String driver = properties.getProperty("driver");
String url = properties.getProperty("url");

Class.forName(driver);   // 建议写上
Connection connection = DriverManager.getConnection(url, user, password);
```

### 细节

1. **mysql 驱动 5.1.6 之后可以不写 `Class.forName("com.mysql.jdbc.Driver")`**。原因：从 JDK 1.5 以后使用了 JDBC4，不再需要显式调用 `Class.forName()` 注册驱动，而是由 `DriverManager` 自动读取驱动 jar 包下 `META-INF/services/java.sql.Driver` 文本中的类名去注册（SPI 机制）。
2. **建议还是写上 `Class.forName`**，更加明确。
3. 为什么推荐配置文件方式：换数据库、改密码、改地址时**只改配置文件不改代码**，不用重新编译（与第 23 章反射的开闭原则一致）。
4. 驱动 8.x 的驱动类名是 `com.mysql.cj.jdbc.Driver`，本课程使用的是 5.1.37，类名为 `com.mysql.jdbc.Driver`。

示例代码：`jdbc/JdbcConn.java`（`connect01` ~ `connect05`）

---

## 4. ResultSet 结果集

### 概念

1. 表示数据库结果集的数据表，通常通过执行**查询数据库的语句**生成。
2. `ResultSet` 对象保持一个**光标**指向当前的数据行，**最初光标位于第一行之前**。
3. `next()` 方法将光标移动到下一行；当没有更多行时返回 `false`，因此可以在 `while` 循环中遍历结果集。

```java
Statement statement = connection.createStatement();
String sql = "select id, name , sex, borndate from actor";
ResultSet resultSet = statement.executeQuery(sql);   // 返回单个 ResultSet 对象

while (resultSet.next()) {            // 光标后移，没有更多行则返回 false
    int id = resultSet.getInt(1);     // 获取该行第 1 列
    // int id1 = resultSet.getInt("id");  通过列名获取，推荐
    String name = resultSet.getString(2);
    String sex = resultSet.getString(3);
    Date date = resultSet.getDate(4);
    System.out.println(id + "\t" + name + "\t" + sex + "\t" + date);
}
resultSet.close();
statement.close();
connection.close();
```

```text
初始光标 →  (第一行之前)
            | 4 | 刘德华 | 男 | 1970-12-12 |   ← 第 1 次 next() 后
            | 5 | jack   | 男 | 1990-11-11 |   ← 第 2 次 next() 后
                                              ← 第 3 次 next() 返回 false
```

细节：

1. **列索引从 1 开始**，不是 0。
2. 按列名取值（`getInt("id")`）可读性更好、不依赖列顺序，推荐使用；列名是查询结果中的列名（有别名时用别名）。
3. `getXxx` 的类型要和列类型对应：`int` 列用 `getInt`，`varchar` 用 `getString`，`date` 用 `getDate`（返回 `java.sql.Date`）；也可以用 `getObject` 通用获取。
4. 老师 debug 观察：`ResultSet` 的实现类对象中有 `rowData` 属性，里面的 `rows` 是一个 `ArrayList`，每一行数据以 `byte[]` 形式存放。
5. 默认的 `ResultSet` 只能向前移动（`TYPE_FORWARD_ONLY`）。

示例代码：`jdbc/resultset_/ResultSet_.java`

---

## 5. Statement 与 SQL 注入

### 概念

1. `Statement` 对象用于执行**静态 SQL 语句**并返回其生成的结果。
2. 建立连接后，访问数据库执行命令有三种对象：
   - `Statement`：**存在 SQL 注入问题**
   - `PreparedStatement`：预处理
   - `CallableStatement`：执行数据库存储过程
3. **SQL 注入**：利用某些系统没有对用户输入的数据进行充分检查，在用户输入数据中注入非法的 SQL 语句段或命令，恶意攻击数据库。
4. 防范 SQL 注入：用 `PreparedStatement`（从 `Statement` 扩展而来）取代 `Statement`。

### 注入原理示例：管理员登录

```java
String sql = "select name , pwd  from admin where name ='"
        + admin_name + "' and pwd = '" + admin_pwd + "'";
ResultSet resultSet = statement.executeQuery(sql);
if (resultSet.next()) { System.out.println("恭喜， 登录成功"); }
```

输入：

```text
请输入管理员的名字: 1' or
请输入管理员的密码: or '1'= '1
```

拼接后的 SQL：

```sql
select name , pwd from admin where name ='1' or' and pwd = 'or '1'= '1'
```

MySQL 解析为：`name = '1'` **OR** `' and pwd = '`（一个字符串常量）**OR** `'1' = '1'`。最后一个条件恒为真，所以 where 条件恒成立，**不知道用户名和密码也能登录成功**。

细节：

1. 演示时读取输入要用 `scanner.nextLine()`，因为 `next()` 遇到空格就结束，无法输入带空格的注入串。
2. 根本原因：**用户输入被当成了 SQL 语法的一部分**，而不是单纯的数据。

示例代码：`jdbc/statement_/Statement_.java`

---

## 6. PreparedStatement 预处理

### 语法与规则

1. `PreparedStatement` 执行的 SQL 语句中的参数用问号 `?` 表示（占位符）。
2. 调用 `setXxx(int parameterIndex, Xxx value)` 设置参数：**第一个参数是 `?` 的索引，从 1 开始**；第二个参数是值。
3. 执行：
   - `executeQuery()`：执行查询，返回 `ResultSet`
   - `executeUpdate()`：执行增、删、改（DML），返回影响行数

```java
// 3.1 组织 SQL，? 相当于占位符
String sql = "select name , pwd  from admin where name =? and pwd = ?";
// 3.2 preparedStatement 是实现了 PreparedStatement 接口的实现类的对象
PreparedStatement preparedStatement = connection.prepareStatement(sql);
// 3.3 给 ? 赋值
preparedStatement.setString(1, admin_name);
preparedStatement.setString(2, admin_pwd);
// 4. 执行 select 使用 executeQuery()，不要再写 sql
ResultSet resultSet = preparedStatement.executeQuery();
```

DML：

```java
// String sql = "insert into admin values(?, ?)";
// String sql = "update admin set pwd = ? where name = ?";
String sql = "delete from admin where name = ?";
PreparedStatement preparedStatement = connection.prepareStatement(sql);
preparedStatement.setString(1, admin_name);
int rows = preparedStatement.executeUpdate();   // dml 使用 executeUpdate
```

### 好处

1. 不再使用 `+` 拼接 SQL 语句，减少语法错误；
2. **有效解决了 SQL 注入问题**：参数只作为数据传入，输入 `1' or` 这样的内容也只会被当成普通字符串；
3. 大大减少了编译次数，效率较高（SQL 先预编译，之后只替换参数）。

### Statement 与 PreparedStatement 对比

| | `Statement` | `PreparedStatement` |
| --- | --- | --- |
| 获取 | `connection.createStatement()` | `connection.prepareStatement(sql)`（创建时就绑定 SQL） |
| SQL 写法 | 字符串拼接 | `?` 占位 + `setXxx` |
| 执行 | `executeQuery(sql)` / `executeUpdate(sql)` | `executeQuery()` / `executeUpdate()`（**无参**） |
| SQL 注入 | 有 | 无 |
| 效率 | 每次都要编译 | 预编译，可复用 |

易错点：

1. **`PreparedStatement` 执行时不要再传 sql**。源码 `PreparedStatement_.java` 中写成了 `preparedStatement.executeQuery(sql)`，这是错误用法（注释里老师也提醒“不要再写 sql”）：调用的是从 `Statement` 继承来的方法，会把带 `?` 的原始 SQL 直接发送或者直接报错，应改为无参的 `executeQuery()`。
2. `?` 只能代替**值**，不能代替表名、列名、SQL 关键字。
3. `setString` 设置的值会自动加引号，SQL 里不要再写 `'?'`。

示例代码：`jdbc/preparedstatement_/PreparedStatement_.java`、`PreparedStatementDML_.java`

---

## 7. JDBC API 小结

| 类 / 接口 | 方法 | 说明 |
| --- | --- | --- |
| `DriverManager` 驱动管理类 | `getConnection(url, user, pwd)` | 获取连接 |
| `Connection` 接口 | `createStatement()` | 创建 `Statement` 对象 |
| | `prepareStatement(sql)` | 生成预处理对象 |
| | `setAutoCommit(false)` / `commit()` / `rollback()` | 事务控制 |
| `Statement` 接口 | `executeUpdate(sql)` | 执行 DML，返回影响行数 |
| | `executeQuery(sql)` | 执行查询，返回 `ResultSet` |
| | `execute(sql)` | 执行任意 SQL，返回布尔值（结果是 `ResultSet` 为 true） |
| `PreparedStatement` 接口 | `executeUpdate()` / `executeQuery()` / `execute()` | 同上，无参 |
| | `setXxx(占位符索引, 值)` | 解决 SQL 注入 |
| | `setObject(占位符索引, 值)` | 通用设置 |
| `ResultSet` 结果集 | `next()` | 向下移动一行，没有下一行返回 false |
| | `previous()` | 向上移动一行（需要可滚动的结果集） |
| | `getXxx(列索引 \| 列名)` | 返回对应列的值，接收类型是 Xxx |
| | `getObject(列索引 \| 列名)` | 返回对应列的值，接收类型为 `Object` |

---

## 8. 封装 JDBCUtils 工具类

### 作用

在 JDBC 操作中，**获取连接**和**释放资源**是经常用到的，可以将其封装到工具类 `JDBCUtils` 中。

```java
public class JDBCUtils {
    // 相关属性只需要一份，因此做成 static
    private static String user;
    private static String password;
    private static String url;
    private static String driver;

    // 在 static 代码块中初始化（类加载时只执行一次）
    static {
        try {
            Properties properties = new Properties();
            properties.load(new FileInputStream("src\\mysql.properties"));
            user = properties.getProperty("user");
            password = properties.getProperty("password");
            url = properties.getProperty("url");
            driver = properties.getProperty("driver");
        } catch (IOException e) {
            throw new RuntimeException(e);   // 编译异常 → 运行异常
        }
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // 需要关闭哪个资源就传入对象，否则传 null
    public static void close(ResultSet set, Statement statement, Connection connection) {
        try {
            if (set != null) set.close();
            if (statement != null) statement.close();
            if (connection != null) connection.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
```

使用模板：

```java
Connection connection = null;
PreparedStatement preparedStatement = null;
ResultSet set = null;
try {
    connection = JDBCUtils.getConnection();
    preparedStatement = connection.prepareStatement("select * from actor where id = ?");
    preparedStatement.setInt(1, 5);
    set = preparedStatement.executeQuery();
    while (set.next()) { ... }
} catch (SQLException e) {
    e.printStackTrace();
} finally {
    JDBCUtils.close(set, preparedStatement, connection);  // 一定放在 finally
}
```

细节：

1. **为什么把编译异常转成运行异常**：调用者可以选择捕获该异常，也可以选择默认处理（不用强制 try-catch 或 throws），比较方便。
2. `close` 的参数类型用 `Statement`，因为 `PreparedStatement` 是它的子接口，两者都能传入（多态）。
3. 释放资源要放在 `finally` 中，保证出现异常也能关闭。
4. `JDBCUtils.getConnection()` 得到的连接运行类型是 `com.mysql.jdbc.JDBC4Connection`（真正的物理连接）。

示例代码：`jdbc/utils/JDBCUtils.java`、`JDBCUtils_Use.java`

---

## 9. 事务

### 概念与规则

1. JDBC 程序中当一个 `Connection` 对象创建时，**默认情况下是自动提交事务**：每次执行一个 SQL 语句时，如果执行成功，就会向数据库自动提交，而不能回滚。
2. JDBC 程序中为了让**多个 SQL 语句作为一个整体执行**，需要使用事务。
3. 调用 `Connection` 的 `setAutoCommit(false)` 可以取消自动提交事务（即开启事务）。
4. 在所有 SQL 语句都成功执行后，调用 `commit()` 提交事务。
5. 在其中某个操作失败或出现异常时，调用 `rollback()` 回滚事务（默认回滚到事务开始的状态）。

### 转账示例

`account` 表中 id=1 的账户向 id=2 的账户转账 100。

**不使用事务**：

```java
connection = JDBCUtils.getConnection();       // 默认自动提交
preparedStatement = connection.prepareStatement("update account set balance = balance - 100 where id = 1");
preparedStatement.executeUpdate();            // 第 1 条执行后立即提交
int i = 1 / 0;                                // 抛出异常
preparedStatement = connection.prepareStatement("update account set balance = balance + 100 where id = 2");
preparedStatement.executeUpdate();            // 不会执行
```

结果：id=1 的账户少了 100，id=2 的账户却没有增加——**数据不一致**。

**使用事务**：

```java
try {
    connection = JDBCUtils.getConnection();
    connection.setAutoCommit(false);          // 开启事务
    ps = connection.prepareStatement(sql);  ps.executeUpdate();
    int i = 1 / 0;
    ps = connection.prepareStatement(sql2); ps.executeUpdate();
    connection.commit();                      // 全部成功才提交
} catch (SQLException e) {
    connection.rollback();                    // 出现异常，撤销执行的 SQL
} finally {
    JDBCUtils.close(null, ps, connection);
}
```

注意事项 / 易错点：

1. 事务是**绑定在 `Connection` 上的**：同一事务中的多条 SQL 必须使用同一个连接。
2. `commit()` 要放在 try 块最后，`rollback()` 放在 catch 中。
3. 源码中的小问题：`1 / 0` 抛出的是 `ArithmeticException`，**不是 `SQLException`，不会进入 `catch (SQLException e)`**，所以 `rollback()` 实际不会执行。数据之所以没有被改，是因为事务一直没有 `commit`，连接关闭时未提交的修改不会生效。实际开发中建议 `catch (Exception e)` 后回滚，保证任何异常都能回滚。
4. 使用连接池时连接会被复用，事务结束后最好把 `autoCommit` 恢复为 `true`，避免影响下一个使用者。

示例代码：`jdbc/transaction_/Transaction_.java`

---

## 10. 批处理

### 概念

1. 当需要成批插入或者更新记录时，可以采用 Java 的批量更新机制，允许多条语句**一次性提交给数据库**批量处理，通常比单独提交更有效率。
2. JDBC 批处理相关方法：
   - `addBatch()`：添加需要批量处理的 SQL 语句或参数
   - `executeBatch()`：执行批量处理语句
   - `clearBatch()`：清空批处理包的语句
3. JDBC 连接 MySQL 时，如果要使用批处理功能，**请在 url 中加参数 `?rewriteBatchedStatements=true`**。
4. 批处理往往和 `PreparedStatement` 一起搭配使用，既可以减少编译次数，又能减少运行次数，效率大大提高。

```java
String sql = "insert into admin2 values(null, ?, ?)";
PreparedStatement preparedStatement = connection.prepareStatement(sql);
for (int i = 0; i < 5000; i++) {
    preparedStatement.setString(1, "jack" + i);
    preparedStatement.setString(2, "666");
    preparedStatement.addBatch();             // 将 sql 加入批处理包
    if ((i + 1) % 1000 == 0) {                // 满 1000 条执行一次
        preparedStatement.executeBatch();
        preparedStatement.clearBatch();       // 清空一把
    }
}
```

### 效率对比（课程实测，插入 5000 条）

| 方式 | 耗时 |
| --- | --- |
| 传统方式，逐条 `executeUpdate()` | 约 10702 ms |
| 批处理 | 约 108 ms |

### addBatch 源码思路

```java
public void addBatch() throws SQLException {
    synchronized (this.checkClosed().getConnectionMutex()) {
        if (this.batchedArgs == null) {
            this.batchedArgs = new ArrayList();      // 第一次创建 ArrayList
        }
        ...
        this.batchedArgs.add(new BatchParams(this.parameterValues, ...));
    }
}
```

1. 第一次就创建 `ArrayList`，内部是 `elementData => Object[]`；
2. `elementData` 存放预处理的 SQL 参数；
3. 当 `elementData` 满后，按 1.5 倍扩容；
4. 达到指定数量后，执行 `executeBatch`；
5. 批量处理**减少了发送 SQL 的网络开销，而且减少编译次数**，因此效率提高。

细节 / 易错点：

1. 不加 `rewriteBatchedStatements=true`，MySQL 驱动仍会把语句一条条发给服务器，批处理效果不明显。加了之后驱动会把多条 insert 改写成一条 `insert ... values (...), (...), ...`。
2. 执行后要 `clearBatch()`，否则下一次 `executeBatch` 会把旧的语句再执行一遍。
3. 如果总条数不是批大小的整数倍（例如 5500 条、每 1000 条一批），循环结束后要**再调用一次 `executeBatch()`**，把剩余的 500 条执行掉。
4. 批处理和事务可以结合：先 `setAutoCommit(false)`，全部执行完再 `commit()`，效率更高。

示例代码：`jdbc/batch_/Batch_.java`

---

## 11. 传统获取连接的问题

`ConQuestion.java`：用 `JDBCUtils` 连接-关闭 MySQL 5000 次，课程实测耗时约 **7099 ms**。

1. 传统的 JDBC 数据库连接使用 `DriverManager` 来获取，**每次向数据库建立连接时都要将 `Connection` 加载到内存中，再验证 IP 地址、用户名和密码**（0.05s～1s 的时间）。需要连接时就向数据库要求一个，频繁地进行连接操作将占用很多系统资源，容易造成服务器崩溃。
2. 每一次数据库连接，使用完后都得断开。如果程序出现异常而未能关闭，将导致**数据库内存泄漏**，最终导致重启数据库。
3. 传统获取连接的方式**不能控制创建的连接数量**，如果连接过多，也可能导致内存泄漏、MySQL 崩溃（如报 `Too many connections`）。
4. 解决办法：使用**数据库连接池技术（connection pool）**。

---

## 12. 数据库连接池原理

### 概念

1. **预先在缓冲池中放入一定数量的连接**，当需要建立数据库连接时，只需从“缓冲池”中取出一个，使用完毕之后再放回去。
2. 数据库连接池负责分配、管理和释放数据库连接，它允许应用程序**重复使用**一个现有的数据库连接，而不是重新建立一个。
3. 当应用程序向连接池请求的连接数**超过最大连接数量**时，这些请求将被加入到**等待队列**中（等待超时则报错）。

```text
  Java 程序 ──取连接──>  ┌───────── 连接池 ─────────┐
  Java 程序 <─放回连接──  │ conn conn conn conn conn │ ── 与 MySQL 保持的连接
  Java 程序 ──等待...──>  └──────────────────────────┘
               （超过最大连接数，进入等待队列）
```

### 连接池种类

1. JDBC 的数据库连接池使用 `javax.sql.DataSource` 来表示，**`DataSource` 只是一个接口**，该接口通常由第三方提供实现（提供相应的 jar 包）。

| 连接池 | 课程中的评价 |
| --- | --- |
| C3P0 | 速度相对较慢，稳定性不错（Hibernate、Spring 曾使用） |
| DBCP | 速度相对 C3P0 较快，但不稳定 |
| Proxool | 有监控连接池状态的功能，稳定性较 C3P0 差一点 |
| BoneCP | 速度快 |
| **Druid（德鲁伊）** | 阿里提供，集 DBCP、C3P0、Proxool 优点于一身，**推荐使用** |

---

## 13. C3P0 连接池

### 方式 1：在程序中设置相关参数

```java
// 1. 创建数据源对象
ComboPooledDataSource comboPooledDataSource = new ComboPooledDataSource();
// 2. 通过配置文件 mysql.properties 获取连接信息
Properties properties = new Properties();
properties.load(new FileInputStream("src\\mysql.properties"));
// 3. 给数据源设置参数（连接管理由 comboPooledDataSource 来管理）
comboPooledDataSource.setDriverClass(properties.getProperty("driver"));
comboPooledDataSource.setJdbcUrl(properties.getProperty("url"));
comboPooledDataSource.setUser(properties.getProperty("user"));
comboPooledDataSource.setPassword(properties.getProperty("password"));
comboPooledDataSource.setInitialPoolSize(10);  // 初始化连接数
comboPooledDataSource.setMaxPoolSize(50);      // 最大连接数

Connection connection = comboPooledDataSource.getConnection(); // 这个方法是从 DataSource 接口实现的
connection.close();
```

课程实测：连接-关闭 5000 次耗时约 391 ms（传统方式约 7099 ms）。

### 方式 2：使用配置文件模板（推荐）

1. 将 c3p0 提供的 `c3p0-config.xml` 拷贝到 `src` 目录下（文件名固定）；
2. 该文件指定了连接数据库和连接池的相关参数。

```xml
<c3p0-config>
  <!-- 数据源名称代表连接池 -->
  <named-config name="hsp_edu">
    <property name="driverClass">com.mysql.jdbc.Driver</property>
    <property name="jdbcUrl">jdbc:mysql://127.0.0.1:3306/hsp_db02</property>
    <property name="user">root</property>
    <property name="password">hsp</property>
    <property name="acquireIncrement">5</property>   <!-- 每次增长的连接数 -->
    <property name="initialPoolSize">10</property>   <!-- 初始的连接数 -->
    <property name="minPoolSize">5</property>        <!-- 最小连接数 -->
    <property name="maxPoolSize">50</property>       <!-- 最大连接数 -->
    <property name="maxStatements">5</property>      <!-- 可连接的最多的命令对象数 -->
    <property name="maxStatementsPerConnection">2</property> <!-- 每个连接对象可连接的最多的命令对象数 -->
  </named-config>
</c3p0-config>
```

```java
ComboPooledDataSource comboPooledDataSource = new ComboPooledDataSource("hsp_edu"); // 传入 named-config 的名字
Connection connection = comboPooledDataSource.getConnection();
connection.close();
```

课程实测：5000 次约 413 ms；500000 次约 1917 ms。

细节：

1. 构造器参数 `"hsp_edu"` 必须和 xml 中 `<named-config name="hsp_edu">` 一致。
2. `c3p0-config.xml` 要放在类路径（`src`）下，C3P0 会自动读取。
3. 方式 2 把连接参数从代码中移出，修改连接池配置不用改代码。

示例代码：`jdbc/datasource/C3P0_.java`

---

## 14. Druid（德鲁伊）连接池与 JDBCUtilsByDruid

### 使用步骤

1. 加入 Druid jar 包；
2. 加入配置文件 `druid.properties`，拷贝到项目 `src` 目录；
3. 创建 `Properties` 对象，读取配置文件；
4. 通过 `DruidDataSourceFactory.createDataSource(properties)` 创建指定参数的连接池。

```properties
#key=value
driverClassName=com.mysql.jdbc.Driver
url=jdbc:mysql://localhost:3306/hsp_db02?rewriteBatchedStatements=true
username=root
password=hsp
#initial connection Size
initialSize=10
#min idle connecton size
minIdle=5
#max active connection size
maxActive=50
#max wait time (5000 mil seconds)
maxWait=5000
```

```java
Properties properties = new Properties();
properties.load(new FileInputStream("src\\druid.properties"));
DataSource dataSource = DruidDataSourceFactory.createDataSource(properties);
Connection connection = dataSource.getConnection();
connection.close();
```

课程实测：500000 次约 539 ms（C3P0 约 1917 ms）。

配置项说明：

| key | 含义 |
| --- | --- |
| `driverClassName` / `url` / `username` / `password` | 连接信息（注意 key 名与 `mysql.properties`、C3P0 都不同） |
| `initialSize` | 初始连接数 |
| `minIdle` | 最小空闲连接数 |
| `maxActive` | 最大活动连接数 |
| `maxWait` | 获取连接的最大等待时间（毫秒），超时抛异常 |

### JDBCUtilsByDruid 工具类

```java
public class JDBCUtilsByDruid {
    private static DataSource ds;

    static {   // 在静态代码块完成 ds 初始化，连接池只创建一次
        Properties properties = new Properties();
        try {
            properties.load(new FileInputStream("src\\druid.properties"));
            ds = DruidDataSourceFactory.createDataSource(properties);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return ds.getConnection();
    }

    // 在数据库连接池技术中，close 不是真的断掉连接，而是把使用的 Connection 对象放回连接池
    public static void close(ResultSet resultSet, Statement statement, Connection connection) { ... }
}
```

### 重点：close 是归还连接

| | `JDBCUtils.getConnection()` | `JDBCUtilsByDruid.getConnection()` |
| --- | --- | --- |
| 运行类型 | `com.mysql.jdbc.JDBC4Connection` | `com.alibaba.druid.pool.DruidPooledConnection` |
| `close()` 的效果 | 真正断开与 MySQL 的连接 | **把连接放回连接池**，物理连接仍然保持 |

两者都实现了 `Connection` 接口，**同一个 `close()` 方法，不同实现类的行为不同**——这就是多态。所以使用连接池时仍然要调用 `close()`，否则连接不会被归还，池中连接会被耗尽。

注意：连接池对象要**全局只创建一份**（放在 static 代码块中），如果每次获取连接都新建连接池，就失去了复用的意义。

示例代码：`jdbc/datasource/Druid_.java`、`JDBCUtilsByDruid.java`、`JDBCUtilsByDruid_USE.java`

---

## 15. ResultSet 的问题与封装到 ArrayList

### ResultSet 的问题

1. **关闭 connection 后，resultSet 结果集无法使用**；
2. resultSet 不利于数据的管理（只能用一次）；
3. 使用返回信息也不方便：`set.getString("name")` 不如 `actor.getName()` 直观。

### 解决：JavaBean + 集合

**一条记录对应一个 JavaBean 对象，多条记录放入 `ArrayList`**：

```text
actor 表                              Java
| id | name | sex | borndate | phone |     Actor 对象 (id, name, sex, borndate, phone)
|----|------|-----|----------|-------|  →  ArrayList<Actor> ←──── 与 connection 无关，可以复用
```

```java
public class Actor {          // JavaBean / POJO / Domain 对象，和 actor 表的记录对应
    private Integer id;
    private String name;
    private String sex;
    private Date borndate;    // java.util.Date
    private String phone;
    public Actor() {}         // 一定要给一个无参构造器 [反射需要]
    // 全参构造器、getter / setter、toString
}

ArrayList<Actor> list = new ArrayList<>();
while (set.next()) {
    int id = set.getInt("id");
    String name = set.getString("name");
    String sex = set.getString("sex");
    Date borndate = set.getDate("borndate");
    String phone = set.getString("phone");
    list.add(new Actor(id, name, sex, borndate, phone));   // 记录 → Actor 对象 → list
}
// finally 中关闭资源
return list;   // ArrayList 和 connection 没有任何关联，所以该集合可以复用
```

细节：

1. 无参构造器是给后面 DBUtils 用反射创建对象准备的。
2. 属性用包装类型（`Integer` 而不是 `int`），因为数据库字段可能为 `NULL`，基本类型无法表示 `null`。
3. 小问题：源码 `testSelectToArrayList()` 标注了 `@Test` 却有返回值，JUnit 5 要求测试方法返回 `void`，这样写不会被当作测试执行；它只是用来说明思路的“土方法”。

示例代码：`jdbc/datasource/JDBCUtilsByDruid_USE.java`、`jdbc/datasource/Actor.java`

---

## 16. Apache DBUtils

### 概念

`commons-dbutils` 是 Apache 提供的开源 JDBC 工具类库，它是对 JDBC 的封装，使用 dbutils 能极大简化 JDBC 编码的工作量。上一节“土方法”的封装工作由它用反射自动完成。

1. **`QueryRunner` 类**：封装了 SQL 的执行，是线程安全的，可以实现增、删、改、查、批处理。
2. **`ResultSetHandler` 接口**：用于处理 `java.sql.ResultSet`，将数据按要求转换为另一种形式。

### 常用 Handler

| Handler | 作用 |
| --- | --- |
| `ArrayHandler` | 把结果集中的第一行数据转成对象数组 |
| `ArrayListHandler` | 把结果集中的每一行数据都转成一个数组，再存放到 List 中 |
| **`BeanHandler`** | 将结果集中的第一行数据封装到一个对应的 JavaBean 实例中（**单行**） |
| **`BeanListHandler`** | 将结果集中的每一行数据都封装到一个对应的 JavaBean 实例中，存放到 List 里（**多行**） |
| `ColumnListHandler` | 将结果集中某一列的数据存放到 List 中 |
| `KeyedHandler(name)` | 将结果集中的每行数据都封装到 Map 里，再把这些 map 存到一个 map 里，其 key 为指定的列 |
| `MapHandler` | 将结果集中的第一行数据封装到一个 Map 里，key 是列名，value 是对应的值 |
| `MapListHandler` | 将结果集中的每一行数据都封装到一个 Map 里，然后再存放到 List |
| **`ScalarHandler`** | 返回**单行单列**的值（`Object`） |

### 使用示例（DBUtils + Druid）

```java
Connection connection = JDBCUtilsByDruid.getConnection();
QueryRunner queryRunner = new QueryRunner();

// 1. 多行 → List<Actor>
String sql = "select id, name from actor where id >= ?";   // 也可以只查部分列
List<Actor> list = queryRunner.query(connection, sql, new BeanListHandler<>(Actor.class), 1);

// 2. 单行 → Actor
Actor actor = queryRunner.query(connection, "select * from actor where id = ?",
                                new BeanHandler<>(Actor.class), 10);

// 3. 单行单列 → Object
Object obj = queryRunner.query(connection, "select name from actor where id = ?",
                               new ScalarHandler(), 4);

// 4. DML → 受影响的行数
int affectedRow = queryRunner.update(connection, "delete from actor where id = ?", 1000);
System.out.println(affectedRow > 0 ? "执行成功" : "执行没有影响到表");

JDBCUtilsByDruid.close(null, null, connection);   // 只需关闭 connection
```

`query(connection, sql, handler, params...)` 参数解读：

1. `query` 方法执行 SQL，得到 `ResultSet`，**封装到 ArrayList** 等集合中并返回；
2. `connection`：连接；
3. `sql`：执行的 SQL 语句；
4. `new BeanListHandler<>(Actor.class)`：把 resultset → Actor 对象 → 封装到 ArrayList，**底层使用反射机制获取 Actor 类的属性**，然后进行封装；
5. 最后的 `1` 是给 SQL 中的 `?` 赋值，可以有多个值，因为是可变参数 `Object... params`；
6. **底层得到的 resultset 会在 query 中关闭，`PreparedStatement` 也会关闭**，所以我们只需要关闭 connection。

### query 源码分析

```java
public <T> T query(Connection conn, String sql, ResultSetHandler<T> rsh, Object... params) throws SQLException {
    PreparedStatement stmt = null;   // 定义 PreparedStatement
    ResultSet rs = null;             // 接收返回的 ResultSet
    Object result = null;            // 返回 ArrayList
    try {
        stmt = this.prepareStatement(conn, sql);  // 创建 PreparedStatement
        this.fillStatement(stmt, params);         // 对 sql 的 ? 赋值
        rs = this.wrap(stmt.executeQuery());      // 执行 sql，返回 resultset
        result = rsh.handle(rs);                  // resultset → arrayList [使用反射，对传入的 class 对象处理]
    } catch (SQLException var33) {
        this.rethrow(var33, sql, params);
    } finally {
        try {
            this.close(rs);                       // 关闭 resultset
        } finally {
            this.close((Statement) stmt);         // 关闭 preparedstatement
        }
    }
    return result;
}
```

### 表字段与 JavaBean 属性的类型映射

| MySQL 类型 | JavaBean 属性类型 |
| --- | --- |
| `int`、`integer` | `Integer` |
| `bigint` | `Long` |
| `double` | `Double` |
| `decimal` | `BigDecimal`（精确） |
| `char`、`varchar`、`text` | `String` |
| `date`、`datetime`、`timestamp` | `java.util.Date`（JDBC 实际返回 `java.sql.Date` / `Timestamp`，它们是 `java.util.Date` 的子类） |

**JavaBean 中数值类型一律使用包装类**，因为 MySQL 中所有类型都可能是 `NULL`，而 Java 只有引用类型才能表示 `null`。

细节 / 易错点：

1. JavaBean **必须有无参构造器**和 **setter**：`BeanHandler` 先反射调用无参构造器创建对象，再按“列名 ↔ 属性名”调用 setter 赋值。
2. **列名要和属性名对应**（不区分大小写）。不对应的列不会被赋值，属性保持 `null`；例如只查 `id, name` 时，其他属性都是 `null`。表字段名和属性名不同时，可以在 SQL 中用别名 `select borndate as birthday ...`。
3. `BeanHandler` 查不到记录时返回 `null`；`BeanListHandler` 查不到时返回空集合。
4. 执行 DML 用 `queryRunner.update()`，insert / update / delete 都用它，返回受影响的行数。

示例代码：`jdbc/datasource/DBUtils_USE.java`

---

## 17. BasicDAO 与分层设计

### 问题

DBUtils + Druid 简化了 JDBC 开发，但还有不足：

1. SQL 语句是固定的，不能通过参数传入，通用性不好，需要改进，更方便执行增删改查；
2. 对于 select 操作，返回类型不确定，需要使用**泛型**；
3. 将来的表很多、业务需求复杂，不可能只靠一个 Java 类完成。

### DAO 设计

1. **DAO**：Data Access Object，数据访问对象，专门和数据库交互，完成对数据库（表）的 CRUD 操作。
2. 在 BasicDAO 的基础上，实现**一张表对应一个 DAO**，更好地完成功能。比如 `Customer` 表 → `Customer.java`（JavaBean）→ `CustomerDAO.java`。
3. **BasicDAO**：将所有 DAO 共同的操作抽取到父类中，子类继承即可。

```text
  AppView（界面层） ──> XxxService（业务层） ──> XxxDAO extends BasicDAO<Xxx> ──> JDBCUtilsByDruid ──> MySQL
                                                       │
                                                       └── 返回 Xxx（domain / JavaBean）
```

### 包结构

| 包 | 内容 |
| --- | --- |
| `dao_.utils` | 工具类 `JDBCUtilsByDruid` |
| `dao_.domain` | JavaBean `Actor`（与 actor 表对应） |
| `dao_.dao` | `BasicDAO<T>` 和 `ActorDAO` |
| `dao_.test` | 测试类 `TestDAO`（实际项目中还有 `service`、`view` 层） |

### BasicDAO 代码

```java
public class BasicDAO<T> {        // 泛型指定具体类型
    private QueryRunner qr = new QueryRunner();

    // 通用的 dml 方法，针对任意表
    public int update(String sql, Object... parameters) {
        Connection connection = null;
        try {
            connection = JDBCUtilsByDruid.getConnection();
            return qr.update(connection, sql, parameters);
        } catch (SQLException e) {
            throw new RuntimeException(e);   // 将编译异常 → 运行异常抛出
        } finally {
            JDBCUtilsByDruid.close(null, null, connection);
        }
    }

    // 返回多个对象（多行），clazz 传入如 Actor.class
    public List<T> queryMulti(String sql, Class<T> clazz, Object... parameters) {
        ... return qr.query(connection, sql, new BeanListHandler<T>(clazz), parameters); ...
    }

    // 查询单行
    public T querySingle(String sql, Class<T> clazz, Object... parameters) {
        ... return qr.query(connection, sql, new BeanHandler<T>(clazz), parameters); ...
    }

    // 查询单行单列，返回单值
    public Object queryScalar(String sql, Object... parameters) {
        ... return qr.query(connection, sql, new ScalarHandler(), parameters); ...
    }
}

public class ActorDAO extends BasicDAO<Actor> {
    // 1. 自动拥有 BasicDAO 的方法
    // 2. 根据业务需求，可以编写特有的方法
}
```

使用：

```java
ActorDAO actorDAO = new ActorDAO();
List<Actor> actors = actorDAO.queryMulti("select * from actor where id >= ?", Actor.class, 1);
Actor actor = actorDAO.querySingle("select * from actor where id = ?", Actor.class, 6);
Object o = actorDAO.queryScalar("select name from actor where id = ?", 6);
int update = actorDAO.update("insert into actor values(null, ?, ?, ?, ?)", "张无忌", "男", "2000-11-11", "999");
System.out.println(update > 0 ? "执行成功" : "执行没有影响表");
```

细节：

1. 为什么要传 `Class<T> clazz`：由于泛型擦除，运行时拿不到 `T` 的实际类型，而 `BeanHandler` / `BeanListHandler` 需要 `Class` 对象来反射创建 JavaBean。
2. 每个方法都在 `finally` 中关闭（归还）连接；`ResultSet` 和 `PreparedStatement` 已由 `QueryRunner` 关闭，所以只传 connection。
3. 把 `SQLException` 转成 `RuntimeException`，调用者无需强制处理异常，代码更简洁。
4. 日期可以直接传字符串 `"2000-11-11"`，由 MySQL 转换成 date 类型。

示例代码：`dao_/`

---

## 面试重点

> 本节按主题整理 JDBC、事务、连接池、DAO/ORM 相关的常见面试题。【高频】表示几乎必问，【中频】表示常作为追问出现。正文已讲透的内容只给结论并注明“详见上文第 X 节”。
> 说明：课程使用的是 `mysql-connector-java 5.1.37`，驱动类为 `com.mysql.jdbc.Driver`；**Connector/J 8.x** 起驱动类为 `com.mysql.cj.jdbc.Driver`（旧类名仍可用但已废弃），面试中按新版本回答更稳妥。

### 一、JDBC 基础

### Q1：JDBC 操作数据库的基本步骤？【高频】

1. 加载/注册驱动（JDBC 4.0 起可省略，见 Q2）；
2. `DriverManager.getConnection(url, user, pwd)` 或 `dataSource.getConnection()` 获取连接；
3. 创建 `PreparedStatement`，设置参数；
4. `executeQuery()` / `executeUpdate()` 执行，处理 `ResultSet`；
5. **反序关闭资源**：`ResultSet` → `Statement` → `Connection`。

推荐用 JDK 7 的 try-with-resources，自动按声明的**相反顺序**关闭：

```java
String sql = "select id, name from actor where id = ?";
try (Connection conn = dataSource.getConnection();
     PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setInt(1, 1);
    try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
            System.out.println(rs.getInt("id") + " " + rs.getString("name"));
        }
    }
}
```

详见上文第 2 节。

### Q2：为什么现在不写 `Class.forName` 也能连上数据库？【高频】

- **JDBC 4.0（JDK 6）** 引入了基于 **SPI** 的驱动自动加载：驱动 jar 中有文件 `META-INF/services/java.sql.Driver`，内容是驱动实现类名（如 `com.mysql.cj.jdbc.Driver`）。
- `DriverManager` 初始化时用 `ServiceLoader.load(Driver.class)` 扫描所有该文件，逐个加载实现类 → 触发驱动类的 static 块 → `DriverManager.registerDriver(new Driver())`。
- 这正是**打破双亲委派**的经典案例：`DriverManager` 由 Bootstrap（JDK 9+ 为 Platform）类加载器加载，看不到 classpath 中的驱动，`ServiceLoader` 借助**线程上下文类加载器**完成加载（见第 23 章面试重点 Q17）。
- 课程中“5.1.6 之后可以不写 `Class.forName`”的原因就在这里（详见上文第 3 节）。

### Q3：`Statement`、`PreparedStatement`、`CallableStatement` 的区别？【高频】

| | `Statement` | `PreparedStatement` | `CallableStatement` |
| --- | --- | --- | --- |
| 继承关系 | 父接口 | `extends Statement` | `extends PreparedStatement` |
| SQL 形式 | 字符串拼接的静态 SQL | 带 `?` 占位符的参数化 SQL | 调用存储过程 `{call proc(?, ?)}` |
| SQL 注入 | **有风险** | 参数值部分可防注入 | 同 `PreparedStatement` |
| 性能 | 每次都要解析 SQL | 可复用执行计划（取决于驱动/服务端配置，见 Q6）；适合批处理 | 存储过程在服务端执行 |
| 可读性 | 引号拼接混乱 | 清晰 | — |
| 适用 | 执行 DDL、一次性的固定 SQL | **业务 SQL 的首选** | 调用存储过程，支持 `OUT` 参数（`registerOutParameter`） |

详见上文第 5、6 节。

### Q4：什么是 SQL 注入？如何防范？【高频】

- **原理**：把用户输入**直接拼接**进 SQL，输入中的 `'`、`or`、`--`、`;` 等被数据库当成 SQL 语法执行，改变了原 SQL 的语义。课程中的例子：密码输入 `' or '1'='1` 使 where 条件恒真（详见上文第 5 节）。
- **防范**：
  1. **参数化查询**：`PreparedStatement` + `?`，参数只会被当作“值”而不是 SQL 语法；MyBatis 用 `#{}`；
  2. 无法参数化的部分（表名、列名、排序方向）用**白名单**校验；
  3. **最小权限原则**：应用账号不给 `DROP`、`GRANT` 等权限；
  4. 输入校验（类型、长度、格式），不把数据库原始报错信息直接返回给前端；
  5. 使用 Druid 的 `WallFilter`（SQL 防火墙）等作为兜底。

### Q5：用了 `PreparedStatement` 就一定能防住所有 SQL 注入吗？【高频】

**不能**。`?` 只能代替**值**，不能代替 SQL 的结构部分：

| 场景 | 问题 | 正确做法 |
| --- | --- | --- |
| `ORDER BY ?`、动态列名、表名 | 用 `setString` 会变成 `order by 'name'`（按常量排序，排序失效）；于是很多人改回拼接，就产生注入 | 用**白名单**映射：前端传 `sortKey`，后端 `Map` 中查出真实列名，`ASC/DESC` 也只允许两个值 |
| `LIKE` 模糊查询 | `"like '%" + kw + "%'"` 拼接有注入；用 `like ?` + `setString(1, "%" + kw + "%")` 能防注入，但用户输入的 `%`、`_` 仍会被当作**通配符** | `like ?` 参数化，并对 `%`、`_`、`\` 转义（例如 `kw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")`） |
| `IN (...)` 列表 | 把 `"1,2,3"` 整体 `setString` 不生效，于是拼接 | 按元素个数动态生成 `?, ?, ?` 再逐个 `setXxx`；MyBatis 用 `<foreach>` |
| 存储过程内部拼接动态 SQL | Java 端参数化了，过程内部 `CONCAT` 后 `EXECUTE` 仍会注入 | 存储过程内部也使用参数化的 `PREPARE ... USING` |

### Q6：`PreparedStatement` 的“预编译”原理是什么？MySQL 中真的预编译了吗？【中频】

- 概念上：SQL 模板先发给数据库解析、生成执行计划，之后只传参数，可以复用执行计划，并且参数不参与语法解析，所以能防注入。
- **MySQL Connector/J 的实际情况**：默认 `useServerPrepStmts=false`，使用的是**客户端预处理**：驱动在本地把参数**转义**后替换 `?`，拼成完整 SQL 发送（普通的 `COM_QUERY`）。此时**没有服务端预编译**，但因为做了转义，依然能防注入。
- 开启服务端预编译：URL 加 `useServerPrepStmts=true`，驱动用 `COM_STMT_PREPARE` / `COM_STMT_EXECUTE` 协议；再加 `cachePrepStmts=true`（配合 `prepStmtCacheSize`、`prepStmtCacheSqlLimit`）缓存 `PreparedStatement`，否则每次 `prepareStatement` 都会重新 prepare，反而多一次网络往返。
- 结论：是否真的提升性能取决于驱动配置；**防注入是 `PreparedStatement` 最确定的收益**。

### Q7：`ResultSet` 有哪些类型？【中频】

`conn.createStatement(resultSetType, resultSetConcurrency)` / `prepareStatement(sql, type, concurrency)`：

| 参数 | 取值 | 含义 |
| --- | --- | --- |
| 类型 | `TYPE_FORWARD_ONLY`（默认） | 只能 `next()` 向前移动 |
| | `TYPE_SCROLL_INSENSITIVE` | 可滚动（`previous`、`absolute`、`last`），对其他事务的修改不敏感 |
| | `TYPE_SCROLL_SENSITIVE` | 可滚动，理论上能反映数据库的修改（取决于驱动支持） |
| 并发性 | `CONCUR_READ_ONLY`（默认） | 只读 |
| | `CONCUR_UPDATABLE` | 可通过 `rs.updateXxx()` + `rs.updateRow()` 修改数据 |

另外：`ResultSet` 依赖连接，**连接关闭后不能再使用**，所以要先封装到 JavaBean 集合（详见上文第 4、15 节）。

### Q8：大数据量查询如何避免 OOM？深分页怎么优化？【高频】

**问题**：MySQL Connector/J 默认会把**整个结果集一次性读入客户端内存**，查询百万行数据容易 OOM。

| 方案 | 写法 | 说明 |
| --- | --- | --- |
| **流式读取** | `conn.prepareStatement(sql, TYPE_FORWARD_ONLY, CONCUR_READ_ONLY)` + `ps.setFetchSize(Integer.MIN_VALUE)` | 驱动逐行从网络读取。读取期间这个连接**不能执行其他 SQL**，必须读完或关闭 `ResultSet` |
| **游标读取** | URL 加 `useCursorFetch=true` + `ps.setFetchSize(1000)` | 服务端游标，每次取 N 行（基于服务端预处理） |
| **分页** | `limit offset, size` | 简单，但**深分页**时 `limit 1000000, 10` 要扫描并丢弃前 100 万行，越翻越慢 |

**深分页优化**：

```sql
-- 1. 游标/键集分页（推荐）：记住上一页最后一条的 id
select * from orders where id > #{lastId} order by id limit 10;

-- 2. 延迟关联：先在覆盖索引上找 id，再回表
select o.* from orders o
join (select id from orders order by id limit 1000000, 10) t on o.id = t.id;
```

### Q9：资源为什么要按 `ResultSet → Statement → Connection` 的顺序关闭？【中频】

- 依赖关系：`ResultSet` 依赖 `Statement`，`Statement` 依赖 `Connection`，先关“下游”再关“上游”。
- 规范规定：关闭 `Statement` 会自动关闭它的 `ResultSet`；关闭 `Connection` 会释放其上的资源。
- **但在连接池中**，`conn.close()` 只是归还连接，物理连接没断，未关闭的 `Statement`/`ResultSet` 可能一直占用客户端和服务端资源（游标、内存）。因此**每个资源都要显式关闭**，推荐 try-with-resources；手动关闭时每个 `close` 要单独 try-catch，避免前一个抛异常导致后面的不关闭。

### 二、事务

### Q10：什么是事务？ACID 分别是什么？InnoDB 如何保证？【高频】

| 特性 | 含义 | InnoDB 的实现手段 |
| --- | --- | --- |
| **A** 原子性 | 事务中的操作要么全部成功，要么全部回滚 | **undo log**（记录修改前的数据，用于回滚） |
| **C** 一致性 | 事务前后数据满足完整性约束（如转账前后总额不变） | 由 A、I、D 共同保证，加上应用层的业务逻辑 |
| **I** 隔离性 | 并发事务之间互不干扰 | **锁**（行锁、间隙锁、临键锁）+ **MVCC** |
| **D** 持久性 | 提交后的修改永久保存，宕机也不丢 | **redo log**（WAL，先写日志再刷盘）+ 双写缓冲 |

一致性是目的，原子性、隔离性、持久性是手段。课程中的转账示例详见上文第 9 节。

### Q11：事务隔离级别有哪些？分别解决什么问题？MySQL 默认是哪个？【高频】

| 隔离级别 | 脏读 | 不可重复读 | 幻读 | JDBC 常量 |
| --- | --- | --- | --- | --- |
| 读未提交 READ UNCOMMITTED | 可能 | 可能 | 可能 | `TRANSACTION_READ_UNCOMMITTED` |
| 读已提交 READ COMMITTED | 解决 | 可能 | 可能 | `TRANSACTION_READ_COMMITTED` |
| **可重复读 REPEATABLE READ** | 解决 | 解决 | 可能（InnoDB 大部分情况可避免） | `TRANSACTION_REPEATABLE_READ` |
| 串行化 SERIALIZABLE | 解决 | 解决 | 解决 | `TRANSACTION_SERIALIZABLE` |

- **脏读**：读到其他事务**未提交**的数据；
- **不可重复读**：同一事务内两次读**同一行**，结果不同（被别的事务**修改**并提交）；
- **幻读**：同一事务内两次按**同一条件**查询，记录**条数**不同（被别的事务**插入/删除**并提交）。
- **默认级别**：MySQL InnoDB 默认 **REPEATABLE READ**；Oracle、SQL Server、PostgreSQL 默认 READ COMMITTED。
- InnoDB 在 RR 下：**快照读**（普通 select）靠 MVCC 的一致性视图避免幻读；**当前读**（`select ... for update`、update、delete）靠**临键锁（Next-Key Lock）**避免幻读。但并不是绝对的：事务 A 快照读后，B 插入并提交，A 再 `update` 这些新行（当前读）后再快照读，就会看到它们。
- JDBC 中设置：`conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED)`，要在事务开始前调用。

### Q12：JDBC 如何控制事务？`Savepoint` 是什么？【中频】

```java
Connection conn = dataSource.getConnection();
Savepoint sp = null;
try {
    conn.setAutoCommit(false);                 // 1. 关闭自动提交 = 开启事务
    insertOrder(conn);
    sp = conn.setSavepoint("afterOrder");      // 2. 设置保存点
    deductPoints(conn);                        // 积分扣减失败不影响下单
    conn.commit();                             // 3. 提交
} catch (Exception e) {                        // 注意捕获 Exception，而不仅是 SQLException
    if (sp != null) {
        conn.rollback(sp);                     // 只回滚到保存点
        conn.commit();                         // 保存点之前的操作仍需提交
    } else {
        conn.rollback();                       // 回滚整个事务
    }
} finally {
    conn.setAutoCommit(true);                  // 连接池复用，恢复默认状态
    conn.close();
}
```

要点：事务绑定在**同一个 `Connection`** 上；`Savepoint` 用于**部分回滚**，Spring 的 `Propagation.NESTED` 嵌套事务底层就是保存点。课程示例中 `catch (SQLException e)` 捕获不到 `1 / 0` 的问题详见上文第 9 节。

### Q13：Spring 的 `@Transactional` 与 JDBC 事务是什么关系？【中频】

- 本质仍是 JDBC 事务：`DataSourceTransactionManager` 在方法开始时从连接池取连接、`setAutoCommit(false)`，方法正常结束 `commit()`，异常 `rollback()`。
- 同一事务内的多个 DAO 方法如何用同一个连接？—— Spring 用 `TransactionSynchronizationManager` 把 `Connection` 绑定到 **`ThreadLocal`** 上，`JdbcTemplate` / MyBatis 取连接时优先拿当前线程绑定的连接。
- 常见失效场景：默认只对 `RuntimeException` 和 `Error` 回滚（受检异常需 `rollbackFor = Exception.class`）；同一个类内部方法**自调用**不走代理；方法非 public（Spring 6.0 之前，基于类的代理只支持 public 方法，6.0 起也支持 protected 和包可见方法）；异常被 catch 吞掉；多线程中操作（`ThreadLocal` 不共享连接）。

### 三、批处理

### Q14：JDBC 批处理怎么用？`rewriteBatchedStatements` 有什么作用？【中频】

- 用法：`addBatch()` → `executeBatch()` → `clearBatch()`，配合 `PreparedStatement` 和手动事务效果最好（详见上文第 10 节）。
- **MySQL 必须**在 URL 中加 `rewriteBatchedStatements=true`，否则 Connector/J 仍然逐条发送；开启后驱动把多条 `insert` 改写为一条多值 `insert into t values (...), (...), ...`，大幅减少网络往返。
- 注意：
  1. 改写后的 SQL 长度受服务端 `max_allowed_packet` 限制，驱动会自动按该值拆分；
  2. 开启改写后 `executeBatch()` 返回的 `int[]` 中可能是 `Statement.SUCCESS_NO_INFO`（-2），不能依赖它判断每条影响的行数；
  3. 批次大小一般取 500～1000，过大占内存、过小效果差；
  4. MyBatis-Plus 的 `saveBatch` 等底层也依赖这个参数才能真正批量。

### 四、连接池

### Q15：为什么要用数据库连接池？原理是什么？【高频】

- **原因**：建立物理连接要经过 TCP 三次握手、MySQL 认证握手、分配会话资源，开销大（课程实测 5000 次连接约 7 秒）；连接数不受控还可能 `Too many connections`（详见上文第 11 节）。
- **原理**：启动时预先创建一批连接放入池中；`getConnection()` 从池中**借出**，`close()` 时**归还**；池满时请求进入等待队列，超时报错；后台线程负责空闲连接回收、有效性检测、补充最小空闲连接（详见上文第 12 节）。
- **好处**：资源复用、响应更快、统一管理连接数（保护数据库）、可以做监控和泄漏检测。

### Q16：连接池有哪些核心参数？怎么设置？【高频】

| 含义 | Druid | HikariCP（括号内为默认值） | 建议 |
| --- | --- | --- | --- |
| 初始连接数 | `initialSize` | 无此参数，启动时填充到 `minimumIdle` | — |
| 最大连接数 | `maxActive` | `maximumPoolSize`（10） | 不是越大越好，见下方公式 |
| 最小空闲数 | `minIdle` | `minimumIdle`（等于 `maximumPoolSize`） | HikariCP 官方建议不设置，做成固定大小的池 |
| 获取连接最大等待时间 | `maxWait`（毫秒） | `connectionTimeout`（30000 ms） | 超时快速失败，避免请求堆积 |
| 有效性检测 SQL | `validationQuery`（如 `select 1`） | `connectionTestQuery` | 支持 JDBC4 的驱动下 HikariCP 建议不设，用 `Connection.isValid()` |
| 检测时机 | `testWhileIdle`、`testOnBorrow`、`testOnReturn` | 借出时自动检测 | Druid 一般只开 `testWhileIdle=true`，`testOnBorrow` 每次借出都检测、影响性能 |
| 空闲回收 | `timeBetweenEvictionRunsMillis`、`minEvictableIdleTimeMillis` | `idleTimeout`（600000 ms） | — |
| 连接最大存活时间 | `phyTimeoutMillis`（物理连接超时） | `maxLifetime`（1800000 ms） | 要比数据库 `wait_timeout`（MySQL 默认 28800 秒）短，避免拿到被服务端断开的连接 |
| 泄漏检测 | `removeAbandoned`、`removeAbandonedTimeout`、`logAbandoned` | `leakDetectionThreshold`（0，关闭） | 见 Q19 |

**连接池是不是越大越好？** 不是。数据库能真正并行执行的线程数受 CPU 核数和磁盘限制，连接过多会导致上下文切换、锁竞争加剧，反而变慢。HikariCP 文档《About Pool Sizing》给出的经验公式：`连接数 = (CPU 核数 × 2) + 有效磁盘数`，再结合压测调整；还要注意**所有应用实例的连接数之和**不能超过数据库的 `max_connections`。

### Q17：主流连接池有哪些？HikariCP 为什么快？【高频】

| 连接池 | 特点 |
| --- | --- |
| C3P0 | 老牌，Hibernate 早期内置，代码老旧、性能较差，基本不再用于新项目 |
| DBCP / DBCP2 | Apache Commons 项目，Tomcat 曾基于它；DBCP 1.x 性能一般 |
| **Druid** | 阿里开源，强项是**监控**（SQL 执行统计、慢 SQL、Web 监控页）和**扩展**（`WallFilter` 防注入、`ConfigFilter` 加密密码），国内使用广泛 |
| **HikariCP** | 以**性能和精简**著称，**Spring Boot 2.0 起默认连接池** |

HikariCP 快的原因：

1. **字节码精简**：用 Javassist 生成代理类，并让 JIT 更容易内联（例如用 `invokestatic` 代替 `invokevirtual` 调用代理工厂）；
2. **`FastList` 代替 `ArrayList`**：存放 `Statement` 的列表去掉了范围检查，删除时**从尾部开始遍历**（Statement 通常后开先关）；
3. **`ConcurrentBag`**：无锁化的连接容器，借连接时优先从当前线程的 `ThreadLocal` 列表中取，减少竞争；
4. 代码量小、逻辑简单，对 CPU 缓存友好。

选型参考：追求性能、Spring Boot 默认用 HikariCP；需要强监控、SQL 防火墙时可选 Druid。

### Q18：从连接池拿到的连接，调用 `close()` 为什么不会真正断开？【高频】

- 连接池返回的不是驱动的原生连接，而是**包装/代理对象**（Druid 为 `DruidPooledConnection`，HikariCP 为 `HikariProxyConnection`），它们重写了 `close()`：把连接放回池中，物理连接保持不变——这是**代理/装饰器模式 + 多态**（详见上文第 14 节）。
- 归还时要处理连接状态：HikariCP 会把被修改过的 `autoCommit`、事务隔离级别、`readOnly`、`catalog` 等**重置**为默认值，并回滚未提交的事务；但不要假设所有连接池都会自动重置，自己修改的状态最好自己恢复。
- 所以使用连接池时**必须调用 `close()`**，否则就是连接泄漏。

### Q19：什么是连接泄漏？如何排查？【高频】

- **现象**：活跃连接数只增不减，最终 `getConnection()` 等待超时。HikariCP 报 `Connection is not available, request timed out after 30000ms`；Druid 报 `wait millis ..., active ..., maxActive ...`。
- **常见原因**：
  1. 异常路径没有关闭连接（`close` 没写在 finally 中，或没用 try-with-resources）；
  2. 长事务、慢 SQL 长时间占用连接；
  3. 流式查询的 `ResultSet` 未关闭；
  4. 手动 `DataSourceUtils.getConnection()` 后忘记释放。
- **排查手段**：
  1. HikariCP 设置 `leakDetectionThreshold`（如 60000 ms），超过阈值未归还会打印**借出连接时的堆栈**，直接定位代码；
  2. Druid 开启 `removeAbandoned=true` + `logAbandoned=true`，或在监控页查看活跃连接和 SQL；
  3. 数据库端 `show processlist` 查看长时间 `Sleep` 或执行中的连接；
  4. 监控连接池指标（活跃数、等待线程数），配合 `jstack` 查看线程卡在哪里。

### 五、DAO 与 ORM

### Q20：什么是 DAO 模式？为什么要分层？【中频】

- **DAO（Data Access Object）**：把对某张表的增删改查封装到一个类中，业务层只调用 DAO 的方法，不直接写 JDBC 代码。课程中的 `BasicDAO<T>` 抽取通用方法，`ActorDAO extends BasicDAO<Actor>` 处理具体表（详见上文第 17 节）。
- **典型分层**：`view/controller` → `service`（业务逻辑、事务边界）→ `dao/mapper`（数据访问）→ 数据库；`domain/entity` 贯穿各层，`utils` 提供工具。
- **好处**：职责单一、解耦（更换数据库或 ORM 框架只需改 DAO 层）、便于复用和单元测试（可以 mock DAO）。
- 追问：**事务应该加在 service 层**，因为一个业务操作通常跨多个 DAO 方法。

### Q21：Apache DBUtils、MyBatis、Hibernate/JPA 有什么区别？【中频】

| | 原生 JDBC | Apache DBUtils / Spring `JdbcTemplate` | MyBatis | Hibernate / JPA |
| --- | --- | --- | --- | --- |
| 定位 | 底层 API | 对 JDBC 的轻量封装 | **半自动 ORM**：SQL 映射框架 | **全自动 ORM** |
| SQL | 手写 | 手写 | 手写在 XML/注解中，SQL 与代码分离 | 一般由框架生成（也支持 JPQL、原生 SQL） |
| 结果映射 | 手动 `rs.getXxx` | `BeanListHandler` 等反射封装 | `resultMap`，支持关联映射 | 实体自动映射，支持懒加载、级联 |
| 优点 | 灵活、性能可控 | 简单，消除样板代码 | SQL 可控、易优化，动态 SQL 强大，学习成本低 | 开发效率高、数据库无关、有一二级缓存 |
| 缺点 | 样板代码多 | 没有动态 SQL、缓存等高级功能 | 需要手写 SQL，数据库移植性一般 | 复杂 SQL 难优化，学习曲线陡，容易出现 N+1 查询 |

国内互联网项目以 MyBatis（及 MyBatis-Plus）为主。DBUtils 原理详见上文第 16 节。

### Q22：MyBatis 中 `#{}` 和 `${}` 的区别？【高频】

| | `#{}` | `${}` |
| --- | --- | --- |
| 处理方式 | 解析为 `?`，通过 `PreparedStatement.setXxx` 设置参数 | **直接字符串替换**，原样拼进 SQL |
| SQL 注入 | 可以防止 | **有注入风险** |
| 引号 | 字符串参数自动按值处理，不需要手写引号 | 需要自己处理引号 |
| 使用场景 | 绝大多数参数值 | 动态表名、列名、`order by` 字段等**无法用占位符**的地方，必须配合白名单校验 |

这与 Q5 是同一个原理：`#{}` 对应 `PreparedStatement` 的参数，`${}` 对应 `Statement` 的拼接。

### Q23：JDBC 和连接池中用到了哪些设计模式？【中频】

| 模式 | 体现 |
| --- | --- |
| **面向接口 / 桥接** | JDBC 定义 `Connection`、`Statement` 等接口，各数据库厂商提供实现，应用代码不依赖具体数据库（详见上文第 1 节） |
| **工厂** | `DriverManager.getConnection()`、`DataSource.getConnection()`、`conn.prepareStatement()` 都是创建对象的工厂方法；`DruidDataSourceFactory` |
| **代理 / 装饰器** | 连接池的连接包装类重写 `close()`；Druid 的 Filter 链拦截 SQL 做统计 |
| **SPI / 策略** | `ServiceLoader` 加载驱动，运行时选择不同的 `Driver` 实现 |
| **模板方法 / 回调** | Spring `JdbcTemplate` 固定“获取连接 → 执行 → 处理异常 → 释放资源”流程，变化部分由 `RowMapper` 回调提供；DBUtils 的 `ResultSetHandler` 类似 |
| **单例** | 连接池对象全局只创建一份（课程中放在 static 代码块） |
| **对象池** | 连接池本身就是对象池模式 |

---

## 本章重点回顾

- [ ] JDBC 是 Java 定义的接口规范，厂商提供驱动实现；程序员面向接口编程。
- [ ] 四步：注册驱动 → 获取连接 → 执行 SQL → 释放资源（反序关闭）。
- [ ] 获取连接五种方式；方式 4 中 `Class.forName` 触发 Driver 静态代码块自动注册；推荐方式 5（配置文件）；5.1.6 后可省略 `Class.forName`，但建议写上。
- [ ] `ResultSet` 光标初始在第一行之前，`next()` 移动并返回是否有数据；列索引从 1 开始，推荐按列名取值。
- [ ] `Statement` 拼接 SQL 有 SQL 注入（`1' or` / `or '1'='1`）；用 `PreparedStatement` 的 `?` + `setXxx` 防注入，且预编译效率高。
- [ ] `PreparedStatement` 执行用无参的 `executeQuery()` / `executeUpdate()`。
- [ ] `JDBCUtils`：static 代码块读配置，`getConnection` + `close`，编译异常转运行异常。
- [ ] 事务：连接默认自动提交；`setAutoCommit(false)` → `commit()`，异常时 `rollback()`；事务绑定在同一个 Connection 上。
- [ ] 批处理：url 加 `rewriteBatchedStatements=true`；`addBatch` / `executeBatch` / `clearBatch`；5000 条从约 10 秒降到约 0.1 秒。
- [ ] 传统连接的问题：每次连接都要验证、开销大，不关闭会泄漏，无法控制数量 → 连接池。
- [ ] 连接池：预先创建连接、复用、超过最大数排队；`DataSource` 是接口；C3P0（两种方式，推荐 `c3p0-config.xml`）、Druid（`DruidDataSourceFactory`）。
- [ ] 连接池中 `connection.close()` 是**把连接放回池中**而非断开。
- [ ] `ResultSet` 关闭连接后不能用 → 封装为 JavaBean + `ArrayList`；JavaBean 要有无参构造器、用包装类型。
- [ ] DBUtils：`QueryRunner.query/update`；`BeanListHandler`（多行）、`BeanHandler`（单行）、`ScalarHandler`（单值）；底层反射封装，内部自动关闭 rs 和 ps。
- [ ] BasicDAO<T>：通用的 `update`、`queryMulti`、`querySingle`、`queryScalar`；一张表一个 DAO 继承 BasicDAO；分层 utils / domain / dao / service / view。
