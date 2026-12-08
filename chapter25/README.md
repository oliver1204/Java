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
18. [本章重点回顾](#本章重点回顾)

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
