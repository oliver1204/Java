# 第 25 章 JDBC 和数据库连接池

本章讲解 Java 如何通过 JDBC 操作数据库，以及使用数据库连接池、Apache DBUtils 和 DAO 模式简化开发。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `jdbc/myjdbc` | JDBC 原理：Java 定义 `JdbcInterface` 接口规范，由各数据库厂商实现（模拟 MySQL、Oracle 实现） |
| `jdbc` | 第一个 JDBC 程序（`Jdbc01`）：注册驱动 → 获取连接 → 执行 SQL → 释放资源；**获取连接的五种方式**（`JdbcConn`），推荐使用配置文件 `mysql.properties` |
| `jdbc/resultset_` | `ResultSet` 结果集：通过 `next()` 移动光标并按列取值 |
| `jdbc/statement_` | `Statement` 存在 **SQL 注入** 风险 |
| `jdbc/preparedstatement_` | `PreparedStatement`：使用 `?` 占位符预编译，防止 SQL 注入，完成查询和 DML 操作 |
| `jdbc/utils` | 封装 `JDBCUtils` 工具类：统一获取连接和关闭资源 |
| `jdbc/transaction_` | 事务：`setAutoCommit(false)`、`commit()`、`rollback()`，以转账为例 |
| `jdbc/batch_` | 批处理：`addBatch()`、`executeBatch()`，连接 URL 加 `rewriteBatchedStatements=true` |
| `jdbc/datasource` | 传统连接方式的问题（`ConQuestion`）；连接池 **C3P0**（`c3p0-config.xml`）和 **Druid**（`druid.properties`）；基于 Druid 的 `JDBCUtilsByDruid`；`ResultSet` 封装到 `ArrayList`；**Apache DBUtils** 的 `QueryRunner` 和 `BeanListHandler` / `BeanHandler` / `ScalarHandler` |
| `dao_` | DAO 模式：`BasicDAO<T>` 封装通用的增删改查，`ActorDAO` 继承它，`domain/Actor` 为 JavaBean，`test/TestDAO` 测试 |

依赖 jar 包放在 `libs` 目录：MySQL 驱动、C3P0、Druid、commons-dbutils。

## 小结

- 实际开发中使用 `PreparedStatement` 而不是 `Statement`。
- 连接池预先创建连接并复用，`close()` 只是把连接放回连接池，而不是真正断开。
- 分层顺序：`domain`（JavaBean）→ `utils`（连接池工具）→ `dao`（数据访问）→ `service` / `test`。
