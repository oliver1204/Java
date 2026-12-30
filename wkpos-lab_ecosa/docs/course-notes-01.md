# wkpos-lab 课程笔记：提问与知识点

每一课学习过程中提出的问题和关键知识点都记录在这里，按课追加。

## 目录

| 课 | 主题 | 状态 |
|---|---|---|
| [第 1 课](#第-1-课门店outlet) | 门店列表、门店详情 | ✅ |
| 第 2 课 | 某门店的 POS 订单列表（按日期筛选、分页） | ⬜ |
| 第 3 课 | 订单详情（订单行 + 状态） | ⬜ |
| [第 4 课](#第-4-课门店日报汇总) | 门店日报汇总 | 🔄 进行中 |
| 第 5 课 | 给日报计算写测试 | ⬜ |
| 第 6 课 | 日报快照写入自己的库 | ⬜ |
| 第 7 课 | 每天自动生成日报 | ⬜ |

---

## 第 1 课：门店（Outlet）

> 本课功能：`GET /api/outlets` 门店列表、`GET /api/outlets/{id}` 门店详情。

> 本课知识点：项目结构、`record`、构造器注入、`@Qualifier`、`JdbcTemplate`、DataSource 自动配置、HikariCP、lambda、`Optional`、包装类型。

---

### 一、本课提出的问题一览

| # | 问题 | 对应知识点 |
|---|---|---|
| 1 | Optional 是怎么默认加上的？ | `Optional`、`stream().findFirst()` |
| 2 | `List<Outlet> listOutlets()` 返回的就不是 Optional 了？ | 单个 vs 集合的返回约定 |
| 3 | Java 的 Optional 和浏览器先发的 OPTIONS 请求是一回事吗？ | CORS 预检、Vite proxy |
| 4 | 为什么在浏览器里没看到 OPTIONS 请求？ | 同源、简单请求 |
| 5 | `@Qualifier("psSlaveJdbc") JdbcTemplate psJdbc` 是什么意思？ | 依赖注入、Bean 名字 |
| 6 | DataSource 是怎么根据 `application.yml` 自动创建的？ | 自动配置、`@Conditional*` |
| 7 | HikariCP 是什么？ | 数据库连接池 |
| 8 | `Outlet` 是什么？ | `record`、`int` vs `Integer`、JSON 序列化 |
| 9 | lambda 是什么？ | lambda、函数式接口、方法引用 |
| 10 | MyBatis 的语法？ | MyBatis vs JdbcTemplate（扩展） |
| 11 | `@PatchMapping` 和 `@PostMapping` 的区别？ | HTTP 方法语义、幂等 |
| 12 | Spring Boot 中的 slave 是什么？ | 主从复制、读写分离 |
| 13 | `active ? " ORDER BY ..." : ""` 这种语法后端支持吗？ | 三元运算符、优先级、自动拆箱 NPE |
| 14 | `@EnableConfigurationProperties` 是什么？ | 配置绑定 |
| 15 | IDE 可以支持 Vue 吗？ | 开发工具（附录） |

---

### 二、请求的完整路径（先建立全局印象）

```
curl /api/outlets/3
  → OutletController.get(3)           web 层：解析 URL 参数
  → OutletService.findOutlet(3)       service 层：执行 SQL
  → JdbcTemplate → HikariDataSource → MySQL
                                      SELECT ... WHERE id_wkpos_outlet = ?
  → mapOutlet(rs) 把一行转成 Outlet record
  → Optional<Outlet> → 200 JSON 或 404
```

```
src/main/java/com/ecosa/lab/
├── WkposLabApplication.java             程序入口（@SpringBootApplication）
├── config/PrestashopDataSourceConfig.java   生产 psSlaveJdbc 这个 Bean
└── outlet/                              按业务领域分包
    ├── domain/Outlet.java               数据结构（record）
    ├── service/OutletService.java       业务逻辑 + SQL
    └── web/OutletController.java        HTTP 接口
```

---

### 三、`record` 与包装类型（问题 8）

#### 3.1 record：只装数据、不可修改的类（Java 16+）

```java
public record Outlet(int id, String name, String city, String postcode,
                     Integer idWarehouse, boolean active,
                     String phone, String timezone) {}
```

编译器会自动生成：

- **全参构造器**：`new Outlet(1, "Sydney", ...)`
- **读取方法**：`outlet.name()`、`outlet.city()`
  - 是**方法**，要带括号；没有 `getName()`，也不能写 `outlet.name`
- `equals` / `hashCode` / `toString`
- 所有字段都是 `private final`，**没有 setter**，创建后不能修改

相当于 TS 的 `type Outlet = Readonly<{ ... }>`。普通类要手写的 private 字段、getter、构造器，record 都帮你省了。SCM 里大量用 record 表示“查询结果”和“接口返回值”。

#### 3.2 `int` vs `Integer`：可空的列用包装类型

| 字段 | 类型 | 原因 |
|---|---|---|
| `id` | `int` | 主键，不可能为 NULL |
| `idWarehouse` | `Integer` | 数据库列允许 NULL，而 `int` 存不了 null |
| `active` | `boolean` | 列不为 NULL |
| `name` / `city` / ... | `String` | 引用类型，本身就可以为 null |

**规则：数据库列可空，就用包装类型。**

配套的读取写法：

```java
rs.getObject("id_warehouse", Integer.class)   // NULL → null ✅
rs.getInt("id_warehouse")                     // NULL → 0   ❌ 悄悄变成 0，常见的坑
```

#### 3.3 record 怎么变成 JSON

Controller 返回 `Outlet` 后，Jackson **按 record 的组件名**生成 JSON 的 key：

```json
{ "id": 1, "name": "...", "idWarehouse": 3, "active": true, "phone": "...", "timezone": "..." }
```

**易错点：前后端字段名是手写同步的。** 后端把 `idWarehouse` 改成 `warehouseId` 时，JSON 的 key 跟着变，但前端 `outlet.ts` 的 interface 不会报错，因为 TS 类型只在编译期存在。运行时前端读到的 `outlet.idWarehouse` 会变成 `undefined`。所以改字段名要同时改：

- `Outlet.java`（以及注释）
- `frontend/src/api/outlet.ts`
- `frontend/src/views/OutletList.vue`

SCM 用 openapi-typescript 从后端自动生成前端类型，就是为了解决这个问题。

---

### 四、`Optional`（问题 1、2）

#### 4.1 Optional 不是框架自动加的

它来自你能直接看到的两处代码：

```java
public Optional<Outlet> findOutlet(int id) {          // ① 返回类型是自己写的
    List<Outlet> rows = psJdbc.query(...);             // JdbcTemplate 只返回 List，可能为空
    return rows.stream().findFirst();                  // ② findFirst() 生成 Optional
}
```

- `JdbcTemplate.query(...)` 返回的是普通 `List<T>`，**查不到时返回空 List，不会返回 null**
- `Stream.findFirst()` 是 JDK 的 API，签名是 `Optional<T> findFirst()`：
  - 有元素：`Optional.of(第一个)`
  - 没元素：`Optional.empty()`

JS 类比：`return rows[0]` 的类型是 `Outlet | undefined`，Java 用 `Optional` 在类型上表达“可能没有”，并且强制调用方处理这种情况。

#### 4.2 Controller 里的 Optional 链

```java
return outletService.findOutlet(id)
        .map(ResponseEntity::ok)                               // 有值 → 200 + 数据
        .orElseGet(() -> ResponseEntity.notFound().build());   // 没值 → 404
```

翻译成 JS：

```js
const outlet = findOutlet(id)
return outlet !== undefined ? ok(outlet) : notFound()
```

Optional 还可以连续 `.map`，比如 `/{id}/summary` 接口：

```java
outletService.findOutlet(id)
    .map(o -> new OutletSummary(o.id(), o.name(), o.active()))   // Outlet → OutletSummary
    .map(ResponseEntity::ok)
    .orElseGet(() -> ResponseEntity.notFound().build());
```

#### 4.3 `orElse` vs `orElseGet`

| | `orElse(x)` | `orElseGet(() -> x)` |
|---|---|---|
| 参数 | 一个值 | 一个 lambda（`Supplier`） |
| 什么时候计算 | **无论有没有值，都会先算出来** | **只在为空时**才执行 |
| 适用 | 常量、现成的对象 | 构造开销大、或有副作用的对象 |

#### 4.4 单个用 Optional，集合用 List

| 情况 | `findOutlet(id)` 返回单个 | `listOutlets()` 返回列表 |
|---|---|---|
| 查到 | `Optional.of(outlet)` | `[outlet1, outlet2, ...]` |
| 查不到 | `Optional.empty()` | `[]`（空列表，**不是 null**） |
| HTTP | 404 | 200，body 是 `[]` |

惯例：

- 返回**单个对象**、可能查不到：用 `Optional<T>`
- 返回**集合**：直接返回 `List<T>`，没数据就返回空列表
- **不要**写 `Optional<List<T>>`，这是反模式，因为“空”被表达了两次

#### 4.5 `queryForObject` 不返回 Optional

```java
psJdbc.queryForObject(sql, Integer.class)   // 返回 T 本身
```

查不到时它**不会返回 null，而是抛出 `EmptyResultDataAccessException`**。要返回 Optional，可以复用 `findOutlet(id)`，或者用 `Optional.ofNullable(x)` 手动包装。

`SELECT COUNT(*)` 一定会返回一行，所以 `countOutlets()` 用 `queryForObject` 是安全的。

---

### 五、Java 的 Optional ≠ HTTP 的 OPTIONS（问题 3、4）

| | Java 的 `Optional` | HTTP 的 `OPTIONS` |
|---|---|---|
| 是什么 | JDK 里的一个**类** | HTTP 的一种**请求方法**，和 GET、POST 并列 |
| 在哪 | 只在 Java 代码内部 | 浏览器和服务器之间 |
| 作用 | 表达“值可能没有” | 跨域请求前，浏览器先问服务器“允不允许” |
| 前端能看到吗 | 看不到 | DevTools Network 里能看到 |

#### 5.1 CORS 预检（preflight）

浏览器发**跨域**的**非简单请求**时，会自动先发一个 `OPTIONS`：

```
OPTIONS /api/outlets/1
Origin: http://localhost:5174
Access-Control-Request-Method: PUT
```

服务器在响应头里返回 `Access-Control-Allow-Origin` 等表示允许之后，浏览器才发正式请求。

- **非简单请求**：例如方法是 PUT / DELETE / PATCH、`Content-Type: application/json`、带自定义 header
- **简单请求**：GET / POST / HEAD，并且只带普通 header。这类请求不触发预检，但跨域时如果后端没配 CORS，浏览器仍然会拦下响应

#### 5.2 为什么本项目看不到 OPTIONS

```
浏览器 ──► localhost:5174/api/outlets (Vite) ──► 127.0.0.1:8090/api/outlets (Spring Boot)
          ↑ 浏览器只看到这一段，同源               ↑ 服务器之间的转发，没有 CORS
```

1. axios 的 `baseURL` 是相对路径 `/api`，浏览器看来请求和页面同源
2. Vite 的 `proxy` 在**服务器端**转发到 8090。CORS 只存在于浏览器，服务器之间的转发不受限制
3. 目前都是 GET 请求，就算跨域也属于简单请求

想亲眼看到预检，可以在 Console 里直接跨域请求后端：

```js
fetch('http://localhost:8090/api/outlets', { headers: { 'Content-Type': 'application/json' } })
```

如果以后前端直接访问后端端口，需要在 Spring 里配置 CORS（`@CrossOrigin` 或全局的 `WebMvcConfigurer`）。

---

### 六、依赖注入与 `@Qualifier`（问题 5）

```java
public OutletService(@Qualifier("psSlaveJdbc") JdbcTemplate psJdbc) {
    this.psJdbc = psJdbc;
}
```

拆成三部分：

```
@Qualifier("psSlaveJdbc")   JdbcTemplate   psJdbc
└─ 注解：要哪一个 Bean ─┘   └ 参数类型 ┘   └ 参数名 ┘
```

#### 6.1 谁传这个参数？Spring

你从来没写过 `new OutletService(...)`。Spring 启动时看到 `@Service`，会自己创建实例，发现构造器需要一个 `JdbcTemplate`，就去容器里找一个现成的 Bean 传进来。这就是**构造器注入**。

- 字段用 `private final`：只赋值一次，不能再改，类似 JS 的 `const`
- 只有一个构造器时，不需要写 `@Autowired`
- SCM 的所有 Service / Controller 都是这种写法

#### 6.2 `@Qualifier`：按名字指定

容器里有**多个**同类型的 Bean（比如主库一个 `JdbcTemplate`、从库一个）时，只按类型找，Spring 不知道该给哪个，启动会报错。`@Qualifier("名字")` 表示“我要叫这个名字的那个”。

名字来自 `@Bean` 方法的**方法名**：

```java
@Configuration
public class PrestashopDataSourceConfig {
    @Bean
    public JdbcTemplate psSlaveJdbc(DataSource dataSource) {   // 方法名 = Bean 名
        return new JdbcTemplate(dataSource);
    }
}
```

```
PrestashopDataSourceConfig.psSlaveJdbc()  ──生产──►  Bean "psSlaveJdbc"
                                                        │
OutletService(@Qualifier("psSlaveJdbc") ...)  ◄──注入───┘
```

前端类比：Vue 的 `provide('psSlaveJdbc', jdbc)` 和 `inject('psSlaveJdbc')`。

**本项目里其实可以省略。** 目前只有一个 `JdbcTemplate`，而且你自己定义之后，Spring Boot 就不会再自动创建默认的那个。保留它是为了和 SCM 的写法一致：SCM 有多个数据源，必须用 `@Qualifier` 区分。

#### 6.3 不写 `@Qualifier` 会怎样

有两个同类型 Bean 又没指定时，启动报错：

```
NoUniqueBeanDefinitionException: expected single matching bean but found 2: psMasterJdbc,psSlaveJdbc
```

#### 6.4 `@Primary`：指定默认 Bean

```java
@Bean
@Primary                                        // 没点名的注入点都拿它
public JdbcTemplate psMasterJdbc(...) { ... }

@Bean
public JdbcTemplate psSlaveJdbc(...) { ... }
```

```java
public OrderService(JdbcTemplate jdbc) { ... }                                // 得到 psMasterJdbc
public ReportService(@Qualifier("psSlaveJdbc") JdbcTemplate jdbc) { ... }     // 得到 psSlaveJdbc
```

- **优先级**：`@Qualifier` 高于 `@Primary`。点了名就按名字给，没点名才用默认的
- 常见用法：主库标 `@Primary`，只读查询用 `@Qualifier` 点名从库

#### 6.5 Bean 名字的其他来源

| 写法 | Bean 名 |
|---|---|
| `@Bean public JdbcTemplate psSlaveJdbc()` | 方法名 `psSlaveJdbc` |
| `@Bean("slaveJdbc")` | 显式指定的 `slaveJdbc` |
| `@Service public class OutletService` | 类名首字母小写 `outletService` |

#### 6.6 按参数名兜底匹配（不建议依赖）

不写 `@Qualifier` 时，如果有多个候选，Spring 会再拿**参数名**和 Bean 名比一次。参数恰好叫 `psSlaveJdbc` 也能注入成功。

但这要求编译时保留参数名（`-parameters`，Spring Boot 默认会开）。重命名参数时这个匹配会悄悄失效，所以要指定就明确写 `@Qualifier`。

#### 6.7 `@Resource`：JDK 自带的按名注入

```java
@Resource(name = "psSlaveJdbc")
private JdbcTemplate psJdbc;
```

| 注解 | 来源 | 默认匹配方式 |
|---|---|---|
| `@Autowired` (+ `@Qualifier`) | Spring | 先按类型，再按名字 |
| `@Resource` | Jakarta（JDK 规范） | 先按名字，再按类型 |

`@Resource` 不能用在构造器上，只能用在字段和 setter 上。项目里统一用构造器注入，所以用 `@Qualifier`。

#### 6.8 自定义限定注解（了解）

字符串名字写错了，编译器不会报错，要到启动时才发现。可以把它包成一个注解：

```java
@Target({ElementType.PARAMETER, ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Qualifier
public @interface SlaveDb {}
```

```java
@Bean @SlaveDb
public JdbcTemplate psSlaveJdbc(...) { ... }        // 定义时标上

public OutletService(@SlaveDb JdbcTemplate jdbc)    // 注入时用注解代替字符串
```

数据源很多的大项目会这样写，小项目直接用字符串就够了。

---

### 七、“slave” 是什么（问题 12）

Spring Boot 本身没有 slave 这个概念。它是**数据库主从复制**的术语。

| 角色 | 中文 | 职责 |
|---|---|---|
| Master（现在多叫 Primary） | 主库 | 处理写操作，是数据的源头 |
| Slave（现在多叫 Replica） | 从库 | 通过 binlog 从主库同步数据，一般**只读** |

为什么要分主从：

- **读写分离**：读多写少，查询放到从库，减轻主库压力
- **安全**：报表、分析类程序连从库，SQL 写错了也改不坏生产数据
- **高可用**：主库挂了，可以把从库提升为主库

`psSlaveJdbc` 的含义：`ps`（PrestaShop 库）+ `Slave`（从库，只读）+ `Jdbc`（`JdbcTemplate` 类型）。

注意：

1. **不要用 slave 写数据**
2. **主从延迟**：刚写进主库的数据，马上去从库查可能查不到。“写完立刻读”的场景要读主库
3. 真正做读写分离时，要配两个 `DataSource` 和两个 `JdbcTemplate`，再用 `@Qualifier` 区分；更复杂的项目会用 `AbstractRoutingDataSource` 或 ShardingSphere 自动路由

本 lab 项目里，`psSlaveJdbc` 连的其实是唯一配置的那个库，名字只是为了和 SCM 对应。

---

### 八、DataSource 自动配置（问题 6）

整个过程分 4 步：

**① 开关：`@SpringBootApplication`**

它包含 `@EnableAutoConfiguration`，作用是“看看 classpath 上有哪些库，能自动配的都配上”。

**② 引入依赖：`pom.xml`**

```
spring-boot-starter-jdbc   → spring-jdbc（JdbcTemplate）+ HikariCP（连接池）
mysql-connector-j          → MySQL 驱动
```

`spring-boot-autoconfigure` 里预先写好了上百个自动配置类，其中一个是 `DataSourceAutoConfiguration`。简化后大致是：

```java
@AutoConfiguration
@ConditionalOnClass(DataSource.class)                 // classpath 上有 JDBC 类才生效
@EnableConfigurationProperties(DataSourceProperties.class)
public class DataSourceAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(DataSource.class)       // 你没自己定义 DataSource 时才创建
    HikariDataSource dataSource(DataSourceProperties props) {
        return props.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }
}
```

关键是 `@ConditionalOnXxx` 条件注解：条件满足就生效，不满足就跳过。这就是“加个依赖就能用”的原理。

| 条件注解 | 含义 |
|---|---|
| `@ConditionalOnClass` | classpath 上有某个类才生效 |
| `@ConditionalOnMissingBean` | 容器里没有某个 Bean 才生效（让用户可以覆盖默认配置） |
| `@ConditionalOnProperty` | 配置里有某个值才生效 |

**③ 绑定配置：`spring.datasource.*` → `DataSourceProperties`**

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:33060/auecosac_pssau?...   → props.setUrl(...)
    username: root                                          → props.setUsername(...)
    password: ${PS_DB_PASSWORD}                             → 从环境变量读取
    hikari:
      read-only: true          → HikariDataSource.setReadOnly(true)
      maximum-pool-size: 3     → HikariDataSource.setMaximumPoolSize(3)
```

驱动类不用写：url 以 `jdbc:mysql:` 开头，Spring 会推断出 `com.mysql.cj.jdbc.Driver`。

**④ 注入给你的 `@Bean` 方法**

```java
@Bean
public JdbcTemplate psSlaveJdbc(DataSource dataSource) { ... }   // 注入第③步创建的 HikariDataSource
```

完整链路：

```
pom.xml 引入 starter-jdbc + mysql 驱动
   ↓ @EnableAutoConfiguration 找到 DataSourceAutoConfiguration，条件满足
application.yml 的 spring.datasource.*  ──绑定──►  DataSourceProperties
   ↓
创建 HikariDataSource Bean
   ↓ 依赖注入
psSlaveJdbc(DataSource) → JdbcTemplate → OutletService
```

**验证方法：** 用 `--debug` 启动，控制台会打印 **CONDITIONS EVALUATION REPORT**，能看到 `DataSourceAutoConfiguration matched`，以及每个自动配置生效或跳过的原因。

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--debug
```

**只读保护：** `hikari.read-only: true` 让连接池上的所有 INSERT/UPDATE/DELETE 都被 MySQL 拒绝，这是有意的设计，因为 PS 库对我们是只读的。练习 3 就是用来验证这一点的。

---

### 九、`@EnableConfigurationProperties`（问题 14）

第八节里 `DataSourceAutoConfiguration` 上的那个注解，作用是：**把 `@ConfigurationProperties` 标注的类注册成 Bean，并把配置文件的值绑定进去。**

`@ConfigurationProperties` 本身只声明“绑定哪个前缀”，**不会注册 Bean**。注册它有三种方式：

| 方式 | 写法 | 适用 |
|---|---|---|
| 1 | 类上加 `@Component` | 自己项目内，最简单 |
| 2 | 在 `@Configuration` 类上写 `@EnableConfigurationProperties(Xxx.class)` | starter / 自动配置，或者不想被组件扫描 |
| 3 | 在启动类上写 `@ConfigurationPropertiesScan` | 批量扫描某个包 |

示例：

```yaml
outlet:
  default-page-size: 20
  max-page-size: 100
```

```java
@ConfigurationProperties(prefix = "outlet")
public record OutletProperties(int defaultPageSize, int maxPageSize) {}

@Configuration
@EnableConfigurationProperties(OutletProperties.class)
public class OutletConfig {}

@Service
public class OutletService {
    public OutletService(OutletProperties props) { ... }   // 直接注入使用
}
```

要点：

- **松散绑定**：`default-page-size`、`defaultPageSize`、`DEFAULT_PAGE_SIZE`（环境变量）都对应 `defaultPageSize`
- **record 走构造器绑定**，不需要 setter。只能用方式 2 或方式 3 注册，因为 `@Component` 会走普通的构造器注入，而不是配置绑定
- 加 `@Validated` 和 `@Min`、`@NotBlank` 等注解，可以在启动时校验配置
- 和 `@Value("${x}")` 相比：零散的一两个值用 `@Value`；一组相关配置用 `@ConfigurationProperties`，类型更安全，IDE 也能提示（需要 `spring-boot-configuration-processor`）

---

### 十、HikariCP 连接池（问题 7）

HikariCP 是 Spring Boot 2.0 之后**默认的数据库连接池**，由 `spring-boot-starter-jdbc` 带进来。自动创建的 `DataSource` 实际类型就是 `HikariDataSource`。

#### 10.1 为什么需要连接池

建立 MySQL 连接要经过 TCP 握手、认证、会话初始化，开销是毫秒级的。连接池的做法是**提前建好几个连接，用的时候借，用完还回去**：

```
JdbcTemplate.query()
  ├─ ① dataSource.getConnection()   从池里借（几乎不耗时）
  ├─ ② 执行 SQL、读取结果
  └─ ③ connection.close()           不是真的关闭，而是还回池子
```

`JdbcTemplate` 自动完成借和还，这也是不手写 JDBC 的原因之一。前端类比：HTTP keep-alive，复用已经建立的连接。

#### 10.2 常用配置

| 配置 | 默认值 | 含义 |
|---|---|---|
| `maximum-pool-size` | 10 | 最多几个连接。本项目设为 3：第 4 个并发请求要等待 |
| `minimum-idle` | 等于 max | 最少保留几个空闲连接 |
| `connection-timeout` | 30s | 借连接最多等多久，超时报错 |
| `idle-timeout` | 10min | 空闲连接多久后回收 |
| `max-lifetime` | 30min | 连接最长使用多久，到期换新（避免被 MySQL 的 `wait_timeout` 断开） |
| `read-only` | false | 连接设为只读 |

启动日志里能看到：

```
HikariPool-1 - Starting...
HikariPool-1 - Start completed.
```

数据库没启动或者密码错误时，通常就是在这里报错。

“Hikari”是日语“光”，表示它以快著称，比老一代的 C3P0、DBCP 性能好。

---

### 十一、lambda 与方法引用（问题 9）

#### 11.1 语法：Java 的箭头函数

| Java | JS |
|---|---|
| `() -> 42` | `() => 42` |
| `x -> x * 2` | `x => x * 2` |
| `(a, b) -> a + b` | `(a, b) => a + b` |
| `(a, b) -> { int s = a + b; return s; }` | `(a, b) => { const s = a + b; return s }` |

参数类型通常不用写，编译器会推断。

#### 11.2 项目里的用法

```java
psJdbc.query(sql, (rs, rowNum) -> mapOutlet(rs));        // 每行调用一次，类似 rows.map(...)
.orElseGet(() -> ResponseEntity.notFound().build());     // 为空时才调用
.map(ResponseEntity::ok);                                 // 方法引用，等价于 o -> ResponseEntity.ok(o)
```

#### 11.3 和 JS 最大的不同：lambda 必须对应一个函数式接口

Java 没有“函数类型”。lambda 的类型必须是一个**只有一个抽象方法的接口**（函数式接口）。比如 `query` 的第二个参数是 `RowMapper<T>`：

```java
public interface RowMapper<T> {
    T mapRow(ResultSet rs, int rowNum) throws SQLException;   // 唯一的抽象方法
}
```

`(rs, rowNum) -> mapOutlet(rs)` 会被编译成“实现了 `mapRow` 的 RowMapper 对象”，参数类型也是从这个接口推断出来的。Java 8 之前要写成匿名内部类：

```java
psJdbc.query(sql, new RowMapper<Outlet>() {
    @Override
    public Outlet mapRow(ResultSet rs, int rowNum) throws SQLException {
        return mapOutlet(rs);
    }
});
```

JDK 常用的函数式接口：

| 接口 | 形状 | TS 类比 | 用在哪 |
|---|---|---|---|
| `Function<T, R>` | `T -> R` | `(t: T) => R` | `Optional.map`、`stream.map` |
| `Supplier<T>` | `() -> T` | `() => T` | `orElseGet` |
| `Consumer<T>` | `T -> void` | `(t: T) => void` | `forEach` |
| `Predicate<T>` | `T -> boolean` | `(t: T) => boolean` | `stream.filter` |

#### 11.4 方法引用 `::` 的几种形式

| 形式 | 例子 | 等价的 lambda |
|---|---|---|
| 静态方法 | `ResponseEntity::ok` | `x -> ResponseEntity.ok(x)` |
| 某个对象的实例方法 | `System.out::println` | `x -> System.out.println(x)` |
| 类的实例方法 | `Outlet::name` | `o -> o.name()` |
| 构造器 | `ArrayList::new` | `() -> new ArrayList<>()` |

#### 11.5 注意事项

- **捕获的外部变量必须是“事实上的 final”**，也就是不能被重新赋值：

  ```java
  int count = 0;
  list.forEach(o -> count++);   // ❌ 编译错误（JS 里可以这样写）
  ```

- **受检异常**：`RowMapper.mapRow` 声明了 `throws SQLException`，所以 lambda 里可以调用抛 `SQLException` 的 `mapOutlet`。`Function` 等 JDK 接口没有声明受检异常，在 `stream.map(...)` 里调用这种方法就必须自己 try/catch。

---

### 十二、受检异常（代码中的知识点）

```java
private static Outlet mapOutlet(ResultSet rs) throws SQLException { ... }
```

`rs.getInt(...)` 声明了 `throws SQLException`。Java 要求调用方**要么 try/catch，要么在方法签名上继续 `throws`**，否则编译不通过。JS 里没有这个机制。

| 类型 | 例子 | 编译器是否强制处理 |
|---|---|---|
| 受检异常（checked） | `SQLException`、`IOException` | 是 |
| 非受检异常（unchecked，`RuntimeException` 的子类） | `NullPointerException`、`EmptyResultDataAccessException` | 否 |

Spring 的 `JdbcTemplate` 会把 `SQLException` 转换成非受检的 `DataAccessException` 体系，所以调用 `psJdbc.query(...)` 时不用写 try/catch。

---

### 十三、SQL 拼接、三元运算符与自动拆箱（问题 13）

#### 13.1 文本块与 `?` 占位符

```java
private static final String SELECT_OUTLET = """
    SELECT id_wkpos_outlet, name, city, postcode, id_warehouse, active, phone, timezone
    FROM ps_wkpos_outlets
    """;
```

- 文本块 `"""`（Java 15+）类似 JS 的模板字符串，可以跨行，但**不支持 `${}` 插值**
- 结尾的 `"""` 单独占一行时，字符串末尾自带换行，所以后面拼 `"WHERE ..."` 不会和前面的词粘在一起
- **值一律用 `?` 占位**，由 JdbcTemplate 负责转义，防止 SQL 注入。只有固定的 SQL 片段（比如 `ORDER BY`）才能用字符串拼接

#### 13.2 三元运算符：Java 支持，但要注意优先级

```java
SELECT_OUTLET + active ? " ORDER BY id_wkpos_outlet" : ""          // ❌ 编译失败
```

`+` 的优先级高于 `? :`，实际解析成：

```java
(SELECT_OUTLET + active) ? " ORDER BY ..." : ""
```

条件变成了一个字符串，Java 要求条件必须是 `boolean`，所以报错：`incompatible types: String cannot be converted to boolean`。

JS 不会报错，因为非空字符串是 truthy，但结果永远走第一个分支，SQL 会悄悄拼错。Java 是强类型语言，在编译期就拦下来了。

修复：加括号。

```java
SELECT_OUTLET + (active ? " ORDER BY id_wkpos_outlet" : "")
```

#### 13.3 `Boolean` 为 null 时自动拆箱会抛 NPE

```java
public List<Outlet> list(@RequestParam(required = false) Boolean active)
```

- 前端不传 `active` 时，它是 `null`
- 用 `null` 做条件判断时，Java 要先**自动拆箱**成 `boolean`，这一步会抛 `NullPointerException`
- 这里必须用 `Boolean` 而不是 `boolean`：`boolean` 不能表示“没传”，不传参数时 Spring 会直接报错

安全写法：

```java
if (active == null) { ... }                 // 先判空，本项目当前的写法
Boolean.TRUE.equals(active)                 // null → false，不会抛异常
```

#### 13.4 业务上：`active` 应该是过滤条件，而不是排序开关

```java
if (active == null) {
    return psJdbc.query(SELECT_OUTLET + " ORDER BY id_wkpos_outlet", (rs, n) -> mapOutlet(rs));
}
return psJdbc.query(SELECT_OUTLET + " WHERE active = ? ORDER BY id_wkpos_outlet",
        (rs, n) -> mapOutlet(rs), active);
```

---

### 十四、`@PatchMapping` vs `@PostMapping`（问题 11）

在 Spring 里，两者都只是 `@RequestMapping` 的简写，区别只在于绑定哪个 HTTP 方法：

```java
@PostMapping("/x")    // = @RequestMapping(value = "/x", method = RequestMethod.POST)
@PatchMapping("/x")   // = @RequestMapping(value = "/x", method = RequestMethod.PATCH)
```

真正的区别在 **HTTP 语义**：

| | POST | PATCH | PUT |
|---|---|---|---|
| 含义 | **新建**资源，或执行一个动作 | **部分更新** | **整体替换** |
| URL | 集合：`/api/outlets` | 单条：`/api/outlets/1` | 单条：`/api/outlets/1` |
| body | 新资源的数据 | 只传要改的字段 | 完整的资源 |
| 幂等 | ❌ 发两次建两条 | 通常是（取决于实现） | ✅ |
| 成功响应 | `201 Created` | `200` / `204` | `200` / `204` |

**幂等**：同一个请求重复发多次，结果和只发一次一样。幂等的请求可以安全重试。

```java
@PostMapping                 // 新建
public ResponseEntity<Outlet> create(@RequestBody CreateOutletRequest body) { ... }

@PatchMapping("/{id}")       // 只改名字，body: { "name": "新名字" }
public ResponseEntity<Outlet> updateName(@PathVariable int id, @RequestBody UpdateNameRequest body) { ... }
```

**易错点：更新操作不要用 `@GetMapping("/{id}")`。**

1. 会和已有的 `get` 方法路径冲突，启动时报 `Ambiguous mapping`
2. GET 按约定不带 body，很多客户端和代理会丢掉 GET 的 body
3. 不符合语义

实际项目里，很多团队用 `POST /api/outlets/1/update-name` 这类“动作”接口，也能工作，跟团队现有风格保持一致即可。

---

### 十五、MyBatis 语法（问题 10，扩展）

本项目沿用 SCM 的 JdbcTemplate 写法，MyBatis 作为对照了解。

#### 15.1 写法对比

```java
// JdbcTemplate：自己写 SQL 和映射
psJdbc.query(SELECT_OUTLET + " WHERE id_wkpos_outlet = ?", (rs, n) -> mapOutlet(rs), id);

// MyBatis：只声明接口，没有实现类，运行时自动生成
@Mapper
public interface OutletMapper {
    @Select("SELECT ... FROM ps_wkpos_outlets WHERE id_wkpos_outlet = #{id}")
    Optional<Outlet> findById(int id);

    @Update("UPDATE ps_wkpos_outlets SET name = #{name} WHERE id_wkpos_outlet = #{id}")
    int updateName(@Param("id") int id, @Param("name") String name);   // 返回受影响行数
}
```

复杂 SQL 通常放在 XML 里（`resources/mapper/OutletMapper.xml`）：`namespace` 对应接口全名，`<select id="...">` 的 id 对应方法名。

#### 15.2 `#{}` vs `${}`（最重要）

| | `#{name}` | `${name}` |
|---|---|---|
| 效果 | 变成 `?` 占位符 | **直接拼接字符串** |
| SQL 注入 | 安全 | **有风险** |
| 用途 | 几乎所有参数 | 只用于动态表名、列名、ORDER BY 字段，并且要做白名单校验 |

#### 15.3 结果映射

- 列名和字段名一致时自动映射
- 开启 `map-underscore-to-camel-case: true` 后，`warehouse_id` 自动对应 `warehouseId`
- 对不上的列，用 SQL 别名或 `resultMap`。record 没有 setter，要用 `<constructor>` 按参数顺序映射

#### 15.4 动态 SQL（MyBatis 的最大优势）

```xml
<select id="search" resultMap="outletMap">
  SELECT ... FROM ps_wkpos_outlets
  <where>                                   <!-- 自动加 WHERE，并去掉开头多余的 AND -->
    <if test="city != null"> AND city = #{city} </if>
    <if test="active != null"> AND active = #{active} </if>
    <if test="ids != null and ids.size() > 0">
      AND id_wkpos_outlet IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
    </if>
  </where>
</select>
```

常用标签：`<if>`、`<where>`、`<set>`、`<foreach>`、`<choose>/<when>/<otherwise>`、`<sql>` + `<include>`。

#### 15.5 怎么选

| | JdbcTemplate | MyBatis |
|---|---|---|
| SQL 写在哪 | Java 字符串 | 注解或 XML |
| 结果映射 | 手写 `mapOutlet` | 自动 / `resultMap` |
| 动态条件 | 手动拼字符串 | `<if>`、`<where>`、`<foreach>` |
| 学习成本 | 低 | 要多学一套 XML 语法 |

接入方式：引入 `mybatis-spring-boot-starter`。它同样走自动配置，复用 `spring.datasource` 创建的 HikariDataSource。

---

### 十六、Controller 注解速查

| 注解 | 作用 |
|---|---|
| `@RestController` | 处理 HTTP 请求，返回值由 Jackson 自动转成 JSON |
| `@RequestMapping("/api/outlets")` | 类下所有接口的 URL 前缀 |
| `@GetMapping` / `@GetMapping("/{id}")` | 绑定 GET 请求 |
| `@PathVariable int id` | 取出 URL 里的 `{id}` 并转成 `int`；传 `/abc` 会直接返回 400 |
| `@RequestParam(required = false) Boolean active` | 取出 `?active=true`，可选参数 |
| `ResponseEntity<T>` | 可以控制状态码（200 / 404）和响应头 |
| `Map.of("count", n)` | 快速返回 `{ "count": n }`（不可变 Map） |

---

### 十七、易错点汇总

1. `rs.getInt` 读可空列，NULL 会变成 0，应该用 `rs.getObject(col, Integer.class)`
2. record 的读取方法是 `outlet.name()`，不是 `getName()`，也不是 `outlet.name`
3. 改后端字段名，前端 TS 不会报错，运行时会变成 `undefined`
4. `queryForObject` 查不到时抛 `EmptyResultDataAccessException`，不会返回 null
5. 不要写 `Optional<List<T>>`
6. `+` 的优先级高于 `? :`，三元表达式参与字符串拼接时要加括号
7. `Boolean` 为 null 时直接做条件判断，自动拆箱会抛 NPE
8. 更新接口不要用 `@GetMapping`，路径冲突会导致 `Ambiguous mapping`
9. `hikari.read-only: true` 时，任何写 SQL 都会被 MySQL 拒绝
10. lambda 内不能修改外部局部变量
11. SQL 的值用 `?` / `#{}`，不要拼接字符串

---

### 十八、本课练习

1. ✅ **加字段**：给 `Outlet` 加 `phone`、`timezone`（需要同步修改 SQL、`mapOutlet`、record，以及前端 interface）
2. ✅ **加查询参数**：`GET /api/outlets?active=true`（用 `Boolean`，不传时为 null）
3. ⬜ **验证只读**：执行一次 UPDATE，观察 MySQL 拒绝写入的报错，验证完删掉
4. ⬜ **读 SCM 代码**：对比 SCM 的 `PrestashopDataSourceConfig`，找出它多做了哪些事

额外完成：`GET /api/outlets/count`、`GET /api/outlets/{id}/summary`（`OutletSummary` + Optional 链式 `map`）。

---

### 附录：其他问题

#### IDE 能支持 Vue 吗？（问题 15）

- **IntelliJ IDEA CE（社区版）不支持 Vue**，Vue、JS、TS 的语言支持只在付费的 Ultimate 版里
- 推荐分工：**IDEA 写后端，VS Code / Cursor 写前端**，安装扩展 **Vue - Official**（以前叫 Volar），再配合 ESLint 和 Prettier
- 想在一个 IDE 里完成：IntelliJ IDEA Ultimate 或 WebStorm（授权方式以官网为准）

#### 为什么 wkpos-lab_ecosa 无法加入 Java 的 git 仓库？

子目录里有自己的 `.git`，外层仓库会把它当成嵌套仓库（gitlink，文件模式 `160000`），只记录“内层某个 commit”的指针，不记录文件内容。外层没有 `.gitmodules`，所以它也不是正规的 submodule。

解决步骤：

```bash
git rm --cached wkpos-lab_ecosa                          # 去掉 gitlink 指针，不删文件
mv wkpos-lab_ecosa/.git ~/wkpos-lab_ecosa.git.bak        # 移走内层 .git（历史保留在备份里）
git add wkpos-lab_ecosa                                  # 作为普通文件（模式 100644）添加
```

对应提交是 `Add wkpos-lab_ecosa as regular files instead of nested repo`。提交前确认过 `application.yml` 的密码来自环境变量 `${PS_DB_PASSWORD}`，没有明文提交。


---

## 第 4 课：门店日报汇总

> 本课功能：按门店当地的“一天”统计订单，生成门店日报。

> 已记录的知识点：`LocalDate` / `LocalDateTime` / `ZonedDateTime` 转换、`ZoneId`、时区换算、静态工厂方法 `of`。

---

### 一、本课提出的问题一览

| # | 问题 | 对应知识点 |
|---|---|---|
| 1 | `toDbTime` 这段代码为什么报错？ | 时区换算、`ZoneId`、方法参数类型 |
| 2 | `LocalDate` 怎么变成 `LocalDateTime`？ | `atStartOfDay`、`atTime` |
| 3 | `ZoneId.of(this.timezone)` 是什么意思？ | 字符串转时区对象、异常兜底 |
| 4 | `.of` 是什么语法？ | 静态工厂方法 |

---

### 二、几个时间类型的区别

| 类型 | 包含什么 | 例子 |
|---|---|---|
| `LocalDate` | 只有日期 | `2026-01-15` |
| `LocalTime` | 只有时间 | `14:30` |
| `LocalDateTime` | 日期 + 时间，**不带时区** | `2026-01-15T14:30` |
| `ZonedDateTime` | 日期 + 时间 + 时区，能确定唯一时刻 | `2026-01-15T14:30+11:00[Australia/Sydney]` |
| `ZoneId` | 时区本身，包含偏移量和夏令时规则 | `Australia/Sydney` |

`LocalDateTime` 不知道自己属于哪个时区，所以不能直接做时区换算，必须先变成 `ZonedDateTime`。

---

### 三、`LocalDate` 转 `LocalDateTime`（问题 2）

转换就是给日期补上时间：

```java
LocalDate date = LocalDate.of(2026, 1, 15);

date.atStartOfDay();                    // 2026-01-15T00:00，当天零点（最常用）
date.atTime(14, 30);                    // 2026-01-15T14:30
date.atTime(14, 30, 45);                // 2026-01-15T14:30:45
date.atTime(LocalTime.NOON);            // 2026-01-15T12:00
LocalDateTime.of(date, LocalTime.NOON); // 和上一行效果相同
```

反过来用 `dateTime.toLocalDate()`。

`atStartOfDay` 有两个版本，返回类型不同：

| 写法 | 返回类型 | 什么时候用 |
|---|---|---|
| `date.atStartOfDay()` | `LocalDateTime` | 只补零点，不涉及时区 |
| `date.atStartOfDay(zone)` | `ZonedDateTime` | 后面还要做时区换算 |

---

### 四、门店时间与数据库时间的换算（问题 1）

数据库的 `order_date` 存的是悉尼时间，而日报要按门店当地的“一天”统计，所以查询前要把门店的零点换算成悉尼时间。

#### 4.1 错误写法

```java
return LocalDate.of(date).atStartOfDay(zone)
    .withZoneSameInstant("\"Australia/Sydney\"").toLocalDateTime();
```

| 错误 | 类型 | 原因 |
|---|---|---|
| `LocalDate.of(date)` | 编译错误 | `date` 已经是 `LocalDate`，也没有接收 `LocalDate` 的 `of` 方法 |
| `withZoneSameInstant("...")` | 编译错误 | 参数必须是 `ZoneId`，不能传 `String` |
| `"\"Australia/Sydney\""` | 运行时错误 | 转义引号成了内容的一部分，传给 `ZoneId.of` 会抛 `DateTimeException` |

#### 4.2 正确写法（`OrderService`）

```java
private static final ZoneId DB_ZONE = ZoneId.of("Australia/Sydney");

// 门店某天的 0 点 → 悉尼时间
private static LocalDateTime toDbTime(LocalDate date, ZoneId zone) {
  return date.atStartOfDay(zone).withZoneSameInstant(DB_ZONE).toLocalDateTime();
}

// 悉尼时间 → 门店时间
private static LocalDateTime toOutletTime(LocalDateTime dbTime, ZoneId zone) {
  return dbTime.atZone(DB_ZONE).withZoneSameInstant(zone).toLocalDateTime();
}
```

以奥克兰门店的 `2026-01-15` 为例：

| 步骤 | 结果 |
|---|---|
| `date.atStartOfDay(zone)` | `2026-01-15T00:00+13:00[Pacific/Auckland]` |
| `.withZoneSameInstant(DB_ZONE)` | `2026-01-14T22:00+11:00[Australia/Sydney]` |
| `.toLocalDateTime()` | `2026-01-14T22:00` |

#### 4.3 `withZoneSameInstant` vs `withZoneSameLocal`

| 方法 | 保持不变的是 | 奥克兰 `00:00` 转悉尼的结果 |
|---|---|---|
| `withZoneSameInstant` | 实际时刻 | 前一天 `22:00`（正确） |
| `withZoneSameLocal` | 钟面时间 | 仍是 `00:00`，实际时刻变了 |

#### 4.4 查询一整天：左闭右开区间

```java
LocalDateTime start = toDbTime(date, zone);
LocalDateTime end = toDbTime(date.plusDays(1), zone);
// WHERE order_date >= start AND order_date < end
```

要先给**日期**加一天再换算，不要写成 `start.plusDays(1)`。夏令时切换那天可能是 23 或 25 小时，直接加一天会差一小时。

---

### 五、`ZoneId.of(this.timezone)`（问题 3）

作用是把数据库里读出的时区名（字符串）转成能参与时间换算的 `ZoneId` 对象：

```java
// Outlet.java
public ZoneId zoneId() {
  if (this.timezone == null || this.timezone.isBlank()) {
    return DEFAULT_ZONE;
  }
  try {
    return ZoneId.of(this.timezone);
  } catch (DateTimeException e) {
    return DEFAULT_ZONE;
  }
}
```

| `timezone` 的值 | `ZoneId.of` 的结果 | 由谁处理 |
|---|---|---|
| `"Pacific/Auckland"` | 正常返回 | 直接使用 |
| `null` | `NullPointerException` | `if` 提前拦住 |
| `""` 或空格 | `DateTimeException` | `if` 提前拦住 |
| `"abc"`、`"Sydney"` | `DateTimeException` | `catch` 兜住 |

`catch (DateTimeException e)` 接不住 `NullPointerException`，所以 `null` 判断不能省。

时区在日报里的流向：

```
outlet.timezone (String)
  → outlet.zoneId() (ZoneId)
  → buildDailyReport(..., zone)
  → findDayOrders(..., zone)
  → toDbTime(date, zone)
```

**可以改进**：时区配错时会静默改用悉尼时区，日报按错误的日期边界统计却没有报错。建议在 `catch` 里记一条 `warn` 日志，带上门店 ID 和错误的时区值。

---

### 六、`.of` 与静态工厂方法（问题 4）

`.of` 不是特殊语法，只是一个名字叫 `of` 的**普通静态方法**，调用方式和 `Math.max(1, 2)` 一样。专门用来创建对象的静态方法叫**静态工厂方法**。

```java
ZoneId.of("Australia/Sydney")
LocalDate.of(2026, 1, 15)
List.of("a", "b")                 // 不可变列表
```

#### 6.1 为什么不用 `new`

`ZoneId` 是抽象类，`LocalDate` 的构造方法是 `private`，都不能直接 `new`。这样设计的好处：

- 可以先校验参数，不合法就抛异常
- 可以返回缓存的对象，不必每次新建
- 可以返回子类对象，调用者不用关心具体是哪个类

#### 6.2 自己写一个

```java
public record Money(BigDecimal amount, String currency) {
  public static Money of(String amount, String currency) {
    return new Money(new BigDecimal(amount), currency);
  }
}

Money m = Money.of("99.90", "AUD");
```

#### 6.3 常见命名习惯

| 方法名 | 习惯含义 | 例子 |
|---|---|---|
| `of` | 用给定的值组成对象 | `LocalDate.of(2026, 1, 15)` |
| `from` | 从另一种类型转换 | `LocalDate.from(zonedDateTime)` |
| `parse` | 解析字符串 | `LocalDate.parse("2026-01-15")` |
| `valueOf` | 转成对应类型的值 | `BigDecimal.valueOf(100)` |
| `now` | 取当前时间 | `LocalDate.now(zone)` |

---

### 七、易错点汇总

1. 已经是 `LocalDate` 的变量不需要再包 `LocalDate.of(...)`
2. 需要 `ZoneId` 的地方不能直接传字符串，要用 `ZoneId.of(...)`
3. 时区字符串里不要多写转义引号
4. `atStartOfDay()` 返回 `LocalDateTime`，`atStartOfDay(zone)` 返回 `ZonedDateTime`
5. 换算时区用 `withZoneSameInstant`，不要用 `withZoneSameLocal`
6. 一天的结束时间用 `date.plusDays(1)` 再换算，不要用 `start.plusDays(1)`
7. 取“今天”要用 `LocalDate.now(outlet.zoneId())`，不带参数时用的是服务器时区
