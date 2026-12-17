# wkpos-lab

用 wkpos（门店 POS）的真实数据，按 SCM（ecosa-supply-chain）的写法，一步步学习 Java 后端。

- 技术栈和 SCM 一致：Java 21、Spring Boot 3.3、Maven、JdbcTemplate
- 数据来源：本地 PS 库 `auecosac_pssau`（mysql8 容器，端口 33060），**只读连接**
- 原则和 SCM 一致：PS 是数据源头，我们只读不写；需要写的数据以后放进自己的库

## 怎么运行

```bash
# 1. 设置数据库密码（就是 ecosa_au/app/config/parameters.php 里的 database_password）
export PS_DB_PASSWORD='你的密码'

# 2. 启动（相当于 npm run dev）
cd ~/workspace/Java/wkpos-lab
mvn spring-boot:run

# 3. 另开一个终端访问
curl localhost:8090/api/outlets
curl localhost:8090/api/outlets/3
```

用 IntelliJ IDEA 也可以：打开 `pom.xml` 所在目录，在 Run Configuration 里加环境变量 `PS_DB_PASSWORD`，运行 `WkposLabApplication`。

## 业务主线

整个项目沿着一条线往下走，每一课都在上一课的基础上加功能：

```
门店 (ps_wkpos_outlets)
 └─ POS 订单 (ps_wkpos_order ⨝ ps_orders)
     ├─ 订单行 (ps_order_detail)
     └─ 订单状态 (ps_order_state_lang)
         └─ 门店日报：每天卖了多少、退了多少、卖得最好的产品
             └─ 日报快照存进自己的库（对应 SCM 的 "data flows up"）
```

## 课程路线

| 课 | 功能 | Java / Spring 知识点 | 对照 SCM |
|---|---|---|---|
| **1 ✅** | 门店列表、门店详情 | 项目结构、`record`、构造器注入、`JdbcTemplate`、lambda、`Optional`、包装类型 | `config/PrestashopDataSourceConfig`、`po/web` → `po/service` 分层 |
| 2 | 某门店的 POS 订单列表（按日期筛选、分页） | `@RequestParam`、`LocalDate` / `LocalDateTime`、**`BigDecimal` 处理金额**、`enum` 订单状态 | 各种 `*Controller` 的查询参数 |
| 3 | 订单详情（订单行 + 状态） | 一对多查询、嵌套 `record`、DTO 与 domain 的区别、自定义异常 + `@RestControllerAdvice` | `po/web/dto`、`PsWritebackRejectedException` |
| 4 | 门店日报汇总 | **Stream API**（`groupingBy`、`reducing`）、`Map`、业务规则（哪些状态算销售、哪些算退款） | `kpi`、`visibility` 里的汇总计算 |
| 5 | 给日报计算写测试 | JUnit 5、AssertJ、把计算逻辑抽成纯函数 | `src/test`（SCM 有 800+ 个测试） |
| 6 | 日报快照写入自己的库 | 第二个数据源、Flyway 迁移、`@Transactional`、幂等写入 | `ScmDataSourceConfig`、`db/migration` |
| 7 | 每天自动生成日报 | `@Scheduled`、线程池、并发安全（联系 chapter17 多线程） | `SchedulingConfig`、`AutoPoService` |

## 第 1 课：门店

### 代码结构

```
src/main/java/com/ecosa/lab/
├── WkposLabApplication.java            程序入口
├── config/
│   └── PrestashopDataSourceConfig.java 创建只读的 psSlaveJdbc
└── outlet/                             按业务领域分包（SCM 也是这样：po/、demand/、kpi/…）
    ├── domain/Outlet.java              数据结构（record）
    ├── service/OutletService.java      业务逻辑 + SQL
    └── web/OutletController.java       HTTP 接口
```

### 一个请求的完整路径

```
curl /api/outlets/3
  → OutletController.get(3)           web 层：解析 URL 参数
  → OutletService.findOutlet(3)       service 层：执行 SQL
  → JdbcTemplate → MySQL              SELECT ... WHERE id_wkpos_outlet = ?
  → mapOutlet(rs) 转成 Outlet record
  → Optional<Outlet> → 200 JSON 或 404
```

对照 PHP 的 wkpos：`controllers/front/order.php` 用 `if (Tools::getValue('action') == '...')` 分发，然后 `new WkPosOutlets($id)` 读库。做的事情相同，只是 Spring 把"路由""创建对象""转 JSON"都交给了框架。

### 本课知识点

每个知识点在代码注释里都标了【语法点】，建议按这个顺序读：

1. `Outlet.java`：`record`、`int` 与 `Integer`
2. `OutletService.java`：`@Service`、`final`、构造器注入、文本块 `"""`、lambda、`List<T>`、`Optional`、受检异常
3. `OutletController.java`：`@RestController`、`@GetMapping`、`@PathVariable`、`ResponseEntity`、方法引用 `::`
4. `PrestashopDataSourceConfig.java`：`@Configuration`、`@Bean`、`@Qualifier`

### 练习

做完后告诉我，我来 review。

1. **加字段**：给 `Outlet` 加上 `phone` 和 `timezone` 两个字段，让接口返回它们。
   想一想：需要改几个地方？漏改一处时编译器会不会提醒你？
2. **加查询参数**：支持 `GET /api/outlets?active=true` 只返回营业中的门店，不传参数时返回全部。
   提示：`@RequestParam(required = false) Boolean active`。想一想为什么这里用 `Boolean` 而不是 `boolean`。
3. **验证只读**：在 `OutletService` 里临时加一个方法执行 `UPDATE ps_wkpos_outlets SET name = name WHERE id_wkpos_outlet = 1`，调用它，看报什么错。
   这一步能确认配置 `read-only: true` 真的能保护 PS 数据。验证完记得删掉这段代码。
4. **读 SCM 代码**：打开 `ecosa-supply-chain/src/main/java/com/ecosa/scm/config/PrestashopDataSourceConfig.java`，
   对比我们的版本，找出 SCM 多做了哪些事，并猜一猜为什么要这样做。
