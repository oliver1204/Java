# Spring Boot —— 学习笔记

> 本目录下每个子目录是一个独立的 Maven 工程（父工程 `spring-boot-starter-parent 2.5.3`，Initializr 生成的 demo 是 2.7.2）。按学习顺序：
>
> | 工程 | 对应知识点 |
> | --- | --- |
> | `quickstart` | 快速入门、依赖管理/版本仲裁、包扫描、容器注解（`@Configuration` `@Bean` `@Import` `@Conditional` `@ImportResource`）、配置绑定、Lombok、日志 |
> | `configuration` | yaml 语法，用 `@ConfigurationProperties` 绑定复杂对象 |
> | `springbootweb` | 静态资源、Rest 风格、视图解析、接收参数的注解、复杂参数、自定义转换器、响应 JSON、内容协商 |
> | `springboot-usersys` | Thymeleaf、登录 + 拦截器、文件上传、异常处理、注入原生 Servlet/Filter/Listener、内置 Tomcat 配置、JdbcTemplate、HikariCP、Druid、测试 |
> | `springboot-mybatis` | 整合 MyBatis |
> | `springboot-mybatisplus` | 整合 MyBatis-Plus（只搭了环境） |
> | `hsp-springboot` | `SpringApplication.run()` 源码分析 + 手写“内置 Tomcat + Spring 容器”启动流程 |
> | `demo`、`demo2`、`demo300.zip` | 用 Spring Initializr（start.spring.io / IDEA）生成的项目骨架 |

> **【CHAIN】标记**：标题带【CHAIN】的知识点，在 `~/workspace/ecosa-supply-chain`（供应链系统）中也用到了，标题下的 “CHAIN 中” 引用块给出了项目里对应的文件和写法，可以对照着看。
>
> 注意 CHAIN 和课程的版本差异：
>
> | | 课程 | CHAIN |
> | --- | --- | --- |
> | Spring Boot | 2.5.3 | 3.3.6 |
> | Java | 8 | 21 |
> | Servlet 包名 | `javax.servlet.*` | `jakarta.servlet.*`（Boot 3 起改名） |
> | 自动配置类清单 | `META-INF/spring.factories` | `META-INF/spring/...AutoConfiguration.imports` |
> | 数据访问 | JdbcTemplate、MyBatis、MyBatis-Plus | JdbcTemplate（主力）+ JPA，Flyway 管表结构 |
> | 连接池 | Hikari、Druid | Hikari |
> | 页面 | Thymeleaf | Vue 前后端分离，构建产物放在 `static/` |
> | Lombok | 用 | 不用，DTO 用 Java `record`，日志用 `LoggerFactory` |

---

## 一、Spring Boot 是什么

### 1.1 解决了什么问题

用 SSM 开发时，要自己做这些事：

- 在 `pom.xml` 里一个一个引入 spring、springmvc、jackson、mybatis……还要**自己保证版本兼容**；
- 写 `web.xml` 配置 `DispatcherServlet`、`CharacterEncodingFilter`；写 `applicationContext.xml`、`springmvc.xml` 配置扫描、视图解析器、数据源；
- 打成 war 包，部署到外部 Tomcat。

Spring Boot 的思路：**约定优于配置**。

1. **starter（场景启动器）**：一个 starter 把一个场景要用的依赖都带进来，比如 `spring-boot-starter-web` 带进来 spring-webmvc、jackson、内嵌 tomcat、日志等。
2. **自动配置**：根据 classpath 里有哪些类，自动往容器里放默认组件（`DispatcherServlet`、字符编码过滤器、视图解析器、文件上传解析器、数据源……），并且都有默认值。
3. **内嵌 Web 服务器**：默认内嵌 Tomcat，`main` 方法一运行就启动，不用再部署 war 包。
4. **统一的配置文件**：`application.properties` / `application.yml`，所有默认值都能在这里改。

Spring Boot **不是**替代 Spring / SpringMVC，而是在它们上面做的一层“自动装配脚手架”，底层还是 Spring 容器 + SpringMVC。

**Spring、SpringMVC、Spring Boot 的关系**

1. 大致是：Spring Boot > Spring > SpringMVC。
2. SpringMVC 只是 Spring 处理 Web 层请求的一个模块，它的基石是 Servlet。
3. Spring 的核心是 IOC 和 AOP：IOC 提供依赖注入的容器，AOP 解决面向切面编程。
4. Spring Boot 是为了简化开发推出的框架，核心思想是约定优于配置，它包含了 Spring 和 SpringMVC。
5. Spring 家族的 boot、security、data-jpa 等衍生框架，基础都是 Spring。

**约定优于配置（Convention over Configuration，COC）**

- 也叫按约定编程，本质是给系统、类库、框架中的东西假定一个**大众化、合理的默认值**。
- 例子：有一个 `User` 类，就约定数据库里有一张 `user` 表；只有表名偏离约定（比如叫 `t_user`）时，才需要写配置。
- 期待的配置和约定一致，就什么都不用配；不一致时，才需要覆盖默认值。
- 好处：约定就是规范，遵守规范就有通用性，沟通成本降低，协作更简单。

### 1.2 快速入门（`quickstart`）

**① pom.xml：继承父工程 + 引入 starter**

```xml
<!-- 导入 springboot 父工程 —— 固定写法 -->
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>2.5.3</version>
</parent>

<dependencies>
    <!-- web 场景启动器：自动导入 web 开发需要的所有依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
</dependencies>
```

注意：`spring-boot-starter-web` 没写 `<version>`，版本由父工程统一管理（见 1.3）。

**② 主程序**

```java
@SpringBootApplication           // 表示这是一个 springboot 应用
public class MainApp {
    public static void main(String[] args) {
        // 启动应用，返回值就是 IOC 容器
        ConfigurableApplicationContext ioc = SpringApplication.run(MainApp.class, args);
    }
}
```

**③ Controller**

```java
@Controller
public class HelloController {
    @RequestMapping("/hello")
    @ResponseBody
    public String hello() {
        return "hello~, SpringBoot";
    }
}
```

直接运行 `main`，浏览器访问 `http://localhost:8080/hello` 即可（默认端口 8080，quickstart 里改成了 10000）。

**查看容器里有哪些组件**：

```java
String[] names = ioc.getBeanDefinitionNames();
for (String name : names) System.out.println(name);
```

可以看到 `dispatcherServlet`、`characterEncodingFilter`、`multipartResolver` 等都已经被自动注入了。

### 1.3 依赖管理与版本仲裁 【CHAIN】

> **CHAIN 中**：`pom.xml` 的父工程是 `spring-boot-starter-parent 3.3.6`。`mysql-connector-j`、`flyway-core` 没写版本，用的是仲裁版本；`poi-ooxml`（5.3.0）、`springdoc-openapi-starter-webmvc-api`（2.6.0）不在仲裁范围内，所以写了版本。

1. `spring-boot-starter-parent` 的父工程是 `spring-boot-dependencies`，它的 `<properties>` 里声明了几乎所有常用依赖的版本号（如 `<mysql.version>8.0.26</mysql.version>`），`<dependencyManagement>` 里引用这些属性。这就是**自动版本仲裁**：自己引入时不写版本，就用它规定的版本。
2. 不在仲裁范围内的依赖（如 `druid`、`mybatis-spring-boot-starter`、`mybatis-plus-boot-starter`）**必须自己写版本号**。
3. **修改仲裁版本**的两种方式（原理：Maven 依赖的**就近优先**原则）：

```xml
<!-- 方式1：引入依赖时直接写 version -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>5.1.49</version>
</dependency>

<!-- 方式2：在自己 pom 的 properties 里覆盖同名的 key -->
<properties>
    <mysql.version>5.1.49</mysql.version>
</properties>
```

4. starter 的组成、命名规则和自动配置的关系见下一节。

### 1.4 spring-boot-starter（场景启动器） 【CHAIN】

> **CHAIN 中**：官方 starter 用了 `-web`、`-data-jpa`、`-validation`、`-actuator`、`-test`；第三方 starter 用了 `springdoc-openapi-starter-webmvc-api`（生成 OpenAPI 文档）。

**① starter 是什么**

starter 本身**几乎没有代码**，就是一个 `pom.xml`，作用是**把某个场景需要的依赖打包到一起**。引入一个 starter，相关的 jar 就都进来了，版本由父工程统一仲裁。

**② `spring-boot-starter`：最底层的核心 starter**

所有 starter（web、thymeleaf、data-jdbc、test……）最终都依赖它。2.5.3 版中它依赖：

| 依赖 | 作用 |
| --- | --- |
| `spring-boot` | Spring Boot 核心：`SpringApplication`、启动流程、内嵌 Web 服务器的抽象 |
| `spring-boot-autoconfigure` | **所有官方自动配置类**（`xxxAutoConfiguration`）和 `META-INF/spring.factories` 都在这里 |
| `spring-boot-starter-logging` | 日志：SLF4J + Logback，所以 `@Slf4j` 可以直接用 |
| `spring-core` | Spring 核心 |
| `jakarta.annotation-api` | `@Resource`、`@PostConstruct` 等注解 |
| `snakeyaml` | 解析 `application.yml`，所以 yaml 配置开箱即用 |

**③ 以 `spring-boot-starter-web` 为例**

```
spring-boot-starter-web
├── spring-boot-starter          ← 上面那个核心 starter
├── spring-boot-starter-json     ← jackson，@ResponseBody 返回 JSON 靠它
├── spring-boot-starter-tomcat   ← 内嵌 Tomcat（换 Undertow 时排除的就是它）
├── spring-web
└── spring-webmvc                ← DispatcherServlet 等
```

所以只写一个 `spring-boot-starter-web`，就能写 Controller、返回 JSON、运行 `main` 启动 Tomcat。

查看依赖树：IDEA 右侧 Maven 面板 → Dependencies；或在 pom 中右键 → Diagrams → Show Dependencies；或运行 `mvn dependency:tree`。

**④ starter 和自动配置的关系**

starter 只负责**把 jar 引进来**，真正往容器里放组件的是 `spring-boot-autoconfigure` 中的自动配置类：

1. 引入 `starter-web` 后，classpath 中有了 `DispatcherServlet.class`；
2. `DispatcherServletAutoConfiguration` 上有 `@ConditionalOnClass(DispatcherServlet.class)`，条件成立，配置类生效；
3. 它往容器里注入 `DispatcherServlet`，配置值来自 `WebMvcProperties`（配置文件中的 `spring.mvc.*`）。

一句话：**引入 starter → classpath 有了相关类 → 对应自动配置类按条件生效 → 组件注入容器**。详细原理见 1.6。

**⑤ 命名规则**

| 类型 | 命名 | 例子 | 版本 |
| --- | --- | --- | --- |
| 官方 | `spring-boot-starter-*` | `-web`、`-thymeleaf`、`-data-jdbc`、`-test`、`-undertow` | 父工程仲裁，不写版本 |
| 第三方 | `*-spring-boot-starter` | `mybatis-spring-boot-starter`、`druid-spring-boot-starter`、`mybatis-plus-boot-starter` | 必须自己写版本 |

第三方 starter 的自动配置类不在 `spring-boot-autoconfigure` 中，而是在它自己的 `xxx-autoconfigure` jar 里，通过自己的 `META-INF/spring.factories` 注册（如 MyBatis 的 `MybatisAutoConfiguration`）。

**⑥ 自定义 starter 的结构（扩展了解）**

```
xxx-spring-boot-starter          ← 空工程，只有 pom，依赖下面的 autoconfigure
xxx-spring-boot-autoconfigure
 ├── XxxProperties               ← @ConfigurationProperties(prefix = "xxx")
 ├── XxxAutoConfiguration        ← @Configuration + @EnableConfigurationProperties + @ConditionalOnXxx + @Bean
 └── META-INF/spring.factories   ← org.springframework.boot.autoconfigure.EnableAutoConfiguration=...XxxAutoConfiguration
```

别的项目引入 `xxx-spring-boot-starter` 后，就自动拥有 `XxxAutoConfiguration` 注入的组件，并能用 `xxx.*` 配置项修改默认值。

### 1.5 `@SpringBootApplication` 与包扫描 【CHAIN】


```java
@SpringBootApplication
// 等价于下面三个注解：
@SpringBootConfiguration   // 本质是 @Configuration，主程序类本身也是一个配置类
@EnableAutoConfiguration   // 开启自动配置
@ComponentScan             // 包扫描
```

- **默认扫描规则**：
  - **主程序所在的包及其子包**。所以主程序（MainApp）一般放在最外层包，如 `com.hspedu.springboot.MainApp`。
- `quickstart` 中 `com.hspedu.springboot.controller.HiController` 在主程序包的**上一级**，默认扫描不到，所以在主程序中指定了扫描包：

```java
@SpringBootApplication(scanBasePackages = "com.hspedu")
// 多个包：scanBasePackages = {"com.hspedu", "xxx.yyy.zzz"}
public class MainApp {
  // ...
}
```

- Spring 原来的注解照样能用：`@Controller` `@Service` `@Repository` `@Component`（`quickstart` 中的 `A` 类用了 `@Repository`，能从容器里拿到）。

### 1.6 自动配置原理（重点理解） 【CHAIN】

> **CHAIN 中**：`config/ScmDataSourceConfig.java` 自己声明了 `@Primary` 的 `DataSource`，于是 Spring Boot 默认的数据源自动配置不再生效（`@ConditionalOnMissingBean`）。副作用是：原来由自动配置负责绑定的 `spring.datasource.hikari.*` 也不会再自动生效。项目曾因此让 Hikari 配置（连接池大小、名字）被悄悄忽略，后来在 `dataSource()` 方法上加了 `@ConfigurationProperties("spring.datasource.hikari")` 才修好。这是“自己声明组件 → 自动配置退让”最好的实战例子。

以 `application.properties` 中的 `spring.servlet.multipart.max-file-size=5MB` 为例：

1. 每个配置项最终都**映射到一个属性类**，这个配置映射到 `MultipartProperties`（IDEA 中光标放到配置项上按 `ctrl+b` 就能跳过去）。
2. 属性类上有 `@ConfigurationProperties(prefix = "spring.servlet.multipart")`，从配置文件中读取前缀相同的值。
3. 自动配置类 `MultipartAutoConfiguration` 上有 `@EnableConfigurationProperties(MultipartProperties.class)`，它用属性类中的值创建组件（`MultipartConfigElement`、`StandardServletMultipartResolver`）放进容器。
4. 自动配置类从哪来：`@EnableAutoConfiguration` → `@Import(AutoConfigurationImportSelector.class)` → 读取 `spring-boot-autoconfigure.jar` 中 `META-INF/spring.factories` 里 `EnableAutoConfiguration` 对应的上百个 `xxxAutoConfiguration` 类（2.7 之后改为 `META-INF/spring/...AutoConfiguration.imports` 文件）。
5. 这些配置类**全部加载，但按条件生效**：类上有 `@ConditionalOnClass`（classpath 有某个类才生效）、`@ConditionalOnMissingBean`（容器里没有用户自己的组件才生效）等。

总结一句话：**xxxAutoConfiguration → 往容器放组件 → 组件的值从 xxxProperties 拿 → xxxProperties 和配置文件绑定**。所以要改默认行为，通常有两条路：
- 改配置文件中的值；
- 自己 `@Bean` 一个同类型的组件，用户的组件优先（因为 `@ConditionalOnMissingBean`），例如后面自定义 Druid 数据源替换默认的 Hikari。

**Spring Boot 默认自动配置了哪些**：

1. 自动配置 Tomcat；
2. 自动配置 SpringMVC（`DispatcherServlet`、视图解析器、文件上传解析器等）；
3. 自动配置 Web 常用功能，比如字符编码过滤器 `characterEncodingFilter`；
4. 默认的包扫描结构（主程序所在包及子包）。

验证方式：`ioc.getBeanDefinitionNames()` 打印容器中的所有组件。

**自动配置遵守按需加载原则**：

1. 引入了哪个场景的 starter，才会加载这个场景关联的 jar；没引入的 starter 不会加载。
2. 所有自动配置功能都在 `spring-boot-autoconfigure` 包中，一般成对出现：`XxxAutoConfiguration` 和 `XxxProperties`（如 `MultipartAutoConfiguration` 和 `MultipartProperties`）。
3. 自动配置类虽然都会被读到，但因为 `@ConditionalOnClass` 等条件注解，classpath 中没有对应类时就不会生效。

### 1.7 `application.properties` 常用配置 【CHAIN】

> **CHAIN 中**：用的是 `application.yml`，其中 `server.port: ${SCM_PORT:8080}`、`spring.servlet.multipart.max-file-size: 6MB` 就是本节的配置。
>
> `${SCM_PORT:8080}` 是**占位符 + 默认值**写法：先找名为 `SCM_PORT` 的环境变量或配置项，找不到就用冒号后面的 `8080`。部署时只要设置环境变量就能改配置，不用改文件。项目中数据库地址、账号密码、连接池大小都是这样写的。

```properties
# 修改端口
server.port=10000
# 应用上下文路径，访问变成 http://localhost:10000/abc/hello
#server.servlet.context-path=/abc
# 修改文件上传大小限制
spring.servlet.multipart.max-file-size=5MB

# 自定义配置，用 @Value("${my.website}") 读取
my.website=https://www.baidu.com
```

> 注意：`quickstart/src/main/resources/application.properties` 文件是 GBK 编码的，IDEA 里如果显示乱码，把 `File Encodings` 中 properties 的编码改成 UTF-8 并勾选 `Transparent native-to-ascii conversion`。中文值也可以写成 Unicode 转义，如 `TV~~\u7535\u89c6\u673a`（“电视机”）。

### 1.8 配置文件的位置、常用配置、多环境 【CHAIN】

**① 配置文件可以放在哪**

Spring Boot 启动时由 `ConfigFileApplicationListener`（2.4 之后由 `ConfigDataEnvironment` 接管）读取配置文件。除了 `resources/application.properties`，放在 `resources/config/application.properties` 也能生效（`config` 目录下的优先级更高）。也可以用以下配置修改：

```properties
spring.config.name=application        # 配置文件名，默认 application
spring.config.location=classpath:/xx/ # 配置文件位置
```

**② 常用配置一览**

| 配置 | 作用 |
| --- | --- |
| `server.port` | 端口，默认 8080 |
| `server.servlet.context-path` | 应用上下文路径（项目路径） |
| `spring.servlet.multipart.max-file-size` | 单个上传文件大小，默认 1MB |
| `logging.level.root=info` | 全局日志级别（trace < debug < info < warn < error），默认 info |
| `logging.level.com.xxx.mapper=debug` | 某个包或类的日志级别，常用来打印 Mapper 的 SQL |
| `spring.jackson.date-format=yyyy-MM-dd HH:mm:ss` | Jackson 全局日期格式 |
| `spring.jackson.time-zone=GMT+8` | Jackson 全局时区（不用每个字段写 `@JsonFormat`） |
| `spring.autoconfigure.exclude` | 排除某些自动配置类 |
| `spring.aop.proxy-target-class` | true 用 CGLIB 代理，false 用 JDK 代理 |
| `spring.profiles.active=dev` | 激活多环境配置，见下 |

**③ 多环境配置（profile）**

```
application.properties        # 公共配置
application-dev.properties    # 开发环境
application-test.properties   # 测试环境
application-prod.properties   # 生产环境
```

在 `application.properties` 中写 `spring.profiles.active=dev`，就会**额外**加载 `application-dev.properties`，同名配置以 dev 为准。

**④ 自定义配置**

可以写任意自定义的 key，用 `@Value("${key}")` 读取，见 2.6。

> **CHAIN 中**：`logging.level.com.ecosa.scm: INFO`、`spring.jackson.default-property-inclusion: non_null`（值为 null 的字段不输出）、`spring.jackson.serialization.write-dates-as-timestamps: false`（日期不输出成时间戳）都在 `application.yml` 中。项目没有用 `spring.profiles.active` 切换环境，而是靠 `${环境变量:默认值}` 区分本地、staging 和生产环境。

---

## 二、容器功能：添加组件的方式

### 2.1 `@Configuration` + `@Bean` 【CHAIN】

> **CHAIN 中**：项目里有约 29 个 `@Configuration` 配置类、75 处 `@Bean`，集中在 `config/` 包，比如 `ScmDataSourceConfig`、`PrestashopDataSourceConfig`、`SchedulingConfig`。

```java
@Configuration
public class BeanConfig {

    @Bean                         // id 默认是方法名 monster01，类型是返回值类型
    //@Bean(name = "monster_nmw") // 指定 id
    //@Scope("prototype")         // 多例，每次 getBean 返回新对象
    public Monster monster01() {
        return new Monster(200, "牛魔王", 500, "疯魔拳");
    }
}
```

要点：

1. `@Configuration` 标识配置类，**等价于以前的 `beans.xml`**；`@Bean` 等价于 `<bean>` 标签。
2. `@Bean` 注入的组件**默认单例**，加 `@Scope("prototype")` 变成多例。
3. **配置类本身也会被注入容器**，可以 `ioc.getBean(BeanConfig.class)` 拿到（拿到的其实是 CGLIB 代理对象，类名带 `$$EnhancerBySpringCGLIB$$`）。
4. 可以有**多个配置类**（`BeanConfig2` 注入了 `monster02`），都在扫描范围内就都会生效。

### 2.2 `proxyBeanMethods`：Full 模式 vs Lite 模式 【CHAIN】

> **CHAIN 中**：`ScmDataSourceConfig.dataSource()` 方法体里直接调用了同一个配置类的 `scmDataSourceProperties()`。配置类用的是默认的 Full 模式，所以这次调用拿到的是**容器中的单例** `DataSourceProperties`，不是新 new 的对象。这正是“组件之间有依赖就用 Full 模式”的例子：如果改成 `proxyBeanMethods = false`，拿到的就是一个没有经过配置绑定的新对象。

```java
@Configuration(proxyBeanMethods = true)   // 默认 true
```

| | Full（`proxyBeanMethods = true`，默认） | Lite（`proxyBeanMethods = false`） |
| --- | --- | --- |
| 配置类对象 | CGLIB 代理对象 | 普通对象 |
| 调用 `@Bean` 方法 | 先去容器里找，**多次调用返回同一个单例** | 每次调用都 **new 一个新对象** |
| 速度 | 要检查容器，慢一些 | 不检查依赖关系，快（所以叫“轻量级”） |
| 使用场景 | 组件之间**有依赖**（一个 `@Bean` 方法里调用另一个 `@Bean` 方法） | 组件之间没有依赖 |

**易错点**：`proxyBeanMethods` 只在**通过配置类对象调用 `@Bean` 方法**时才有区别：

```java
BeanConfig beanConfig = ioc.getBean(BeanConfig.class);
Monster m1 = beanConfig.monster01();
Monster m2 = beanConfig.monster01();   // Full: m1 == m2；Lite: m1 != m2
```

如果直接 `ioc.getBean("monster01")`，无论 true/false 拿到的都是容器里的同一个单例，看不出区别。

`springbootweb` 和 `springboot-usersys` 中的 `WebConfig` 用了 `@Configuration(proxyBeanMethods = false)`，因为里面只有一个 `@Bean`，没有组件依赖。

### 2.3 `@Import`

```java
@Import({Dog.class, Cat.class})
@Configuration
public class BeanConfig { ... }
```

- `@Import` 的属性是 `Class<?>[] value()`，会调用这些类的**无参构造器**创建对象注入容器。
- 用 `@Import` 注入的组件，**默认 id 是全类名**，如 `com.hspedu.springboot.bean.Dog`。
- 被导入的类上不需要加任何注解。

### 2.4 `@Conditional` 条件装配 【CHAIN】

> **CHAIN 中**：`config/SchedulingConfig.java` 和 `demand/accuracy/GridPrecomputeWarmup.java` 上都有：
>
> ```java
> @ConditionalOnProperty(name = "scm.scheduling.enabled", havingValue = "true", matchIfMissing = true)
> ```
>
> 含义：配置项 `scm.scheduling.enabled` 的值为 `true` 时生效；`matchIfMissing = true` 表示**没配置这个项时也算满足条件**，所以默认开启定时任务。本地做实验时用 `-Dscm.scheduling.enabled=false` 启动，就能关掉所有定时任务，避免改坏共享数据库。

满足条件才注入组件。`@Conditional` 有很多派生注解：

| 注解 | 条件 |
| --- | --- |
| `@ConditionalOnBean` | 容器中**有**某个组件 |
| `@ConditionalOnMissingBean` | 容器中**没有**某个组件 |
| `@ConditionalOnClass` / `@ConditionalOnMissingClass` | classpath 中有 / 没有某个类 |
| `@ConditionalOnProperty` | 配置文件中某个属性为指定值 |
| `@ConditionalOnWebApplication` | 当前是 web 应用 |

```java
@Bean(name = "monster_nmw")
public Cat cat01() { return new Cat(); }

@Bean
@ConditionalOnBean(name = "monster_nmw")          // 容器中有 id 为 monster_nmw 的组件（不限类型）才注入 dog01
//@ConditionalOnMissingBean(name = "monster_nmw") // 没有 monster_nmw 才注入
public Dog dog01() { return new Dog(); }
```

注意：

1. `name` 只约束 id，不约束类型。这里 `monster_nmw` 其实是一个 `Cat`。
2. 条件注解也可以写在**配置类上**，表示对这个配置类里所有组件都做条件约束。
3. **顺序有影响**：判断 `@ConditionalOnBean` 时只看“到目前为止已注册的 Bean 定义”。如果被依赖的组件定义在后面（或在另一个后加载的配置类中），条件可能判断为不成立。这也是 Spring 官方建议条件注解主要用在自动配置类上的原因。

### 2.5 `@ImportResource`：导入原来的 xml 配置

```java
@Configuration
@ImportResource(locations = {"classpath:beans.xml", "classpath:beans02.xml"})
public class BeanConfig3 { }
```

导入后，`beans.xml` 中配置的 `monster03`、`beans02.xml` 中的 `monster04` 都进入了 Spring Boot 的容器，`ioc.getBean("monster04")`、`ioc.containsBean("monster04")` 都能用。适合老项目迁移。

对比：如果不用 `@ImportResource`，自己 `new ClassPathXmlApplicationContext("beans.xml")`，那是**另一个独立的容器**，和 Spring Boot 容器无关。

### 2.6 配置绑定 【CHAIN】

> **CHAIN 中**：
>
> - `@Value` 用了 200 多处，一般带默认值，如 `@Value("${scm.classification.biweekly.enabled:true}") boolean enabled`，而且常写在**构造器参数**上，而不是字段上。
> - 方式三：`market/PsSiteProperties.java` 上只有 `@ConfigurationProperties("prestashop")`，由 `PrestashopDataSourceConfig` 上的 `@EnableConfigurationProperties({PsSiteProperties.class, PsRulesProperties.class})` 注册进容器。
> - `@Bean` + `@ConfigurationProperties` 写在**方法**上，用来给第三方对象绑定配置：`@ConfigurationProperties("prestashop.slave")` 绑定到 `DataSourceBuilder` 创建的 `HikariDataSource`（和课程中绑定 `DruidDataSource` 是同一个用法）。

**方式一：`@Value` 读取单个值**

```java
@Value("${my.website}")
private String website;
```

**方式二：`@Component` + `@ConfigurationProperties`（批量绑定到一个 Bean）**

```properties
furn01.id=100
furn01.name=TV~~\u7535\u89c6\u673a
furn01.price=1000.9
```

```java
@Component
@ConfigurationProperties(prefix = "furn01")
@Getter @Setter @ToString @NoArgsConstructor @AllArgsConstructor
public class Furn {
    private Integer id;
    private String name;
    private Double price;
}
```

- `prefix` 用来区分不同的绑定对象；`furn01.id` 中的 `id` 就是要绑定的**属性名**。
- 绑定是通过 **setter** 完成的，没有 setter 就绑不上。
- 只有容器中的组件才能用 `@ConfigurationProperties`，所以必须加 `@Component`（或下面的方式三）。

**方式三：`@EnableConfigurationProperties` + `@ConfigurationProperties`**

```java
@Configuration
@EnableConfigurationProperties(Furn.class)   // 1. 开启 Furn 的配置绑定  2. 把 Furn 注册到容器
public class BeanConfig { }
```

此时 `Furn` 上只写 `@ConfigurationProperties(prefix = "furn01")`，不写 `@Component`。适合给**第三方的类**做绑定（没法在别人的类上加 `@Component`）。自动配置类就是用的这种方式（如 `MultipartProperties`）。

注意：方式二和方式三**不要同时用**，否则容器里会有两个 `Furn`，按类型注入时报错。

**配置处理器**（写配置文件时有自动提示）：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-configuration-processor</artifactId>
    <optional>true</optional>  <!-- 防止此依赖传递到其他模块 -->
</dependency>
```

### 2.7 Lombok

```xml
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>   <!-- 版本由父工程仲裁 -->
</dependency>
```

IDEA 需要安装 Lombok 插件。Lombok 在**编译时**生成代码（看 `target/classes` 下反编译的 class 能看到）。

| 注解 | 作用 |
| --- | --- |
| `@Getter` / `@Setter` | 生成 getter / setter |
| `@ToString` | 生成 `toString` |
| `@EqualsAndHashCode` | 生成 `equals`、`hashCode` |
| `@RequiredArgsConstructor` | 为 `final` 字段和 `@NonNull` 字段生成构造器 |
| `@Data` | = `@Getter @Setter @RequiredArgsConstructor @ToString @EqualsAndHashCode` |
| `@AllArgsConstructor` | 生成全参构造器 |
| `@NoArgsConstructor` | 生成无参构造器 |
| `@Slf4j` | 生成 `private static final Logger log = LoggerFactory.getLogger(当前类.class);` |

**易错点**：Java 规定，类里没有任何构造器时编译器才给一个默认无参构造器。一旦用了 `@AllArgsConstructor`，默认无参构造器就**没了**，而 Spring 创建 Bean、配置绑定、Jackson 反序列化、MyBatis 封装结果都需要无参构造器，所以 `@AllArgsConstructor` 一般要和 `@NoArgsConstructor` 一起用。

补充：

- IDEA 2020.3 之后已经内置了 Lombok 插件。
- Lombok 在 `spring-boot-dependencies` 的仲裁范围内，引入时不用写版本，一般加上 `<optional>true</optional>`。

### 2.8 日志 `@Slf4j` 【CHAIN】
```java
@Slf4j
@Controller
public class HiController {
    public Furn furn() {
        log.info("furn-" + furn);                     // 字符串拼接方式
        log.info("furn={} myfurn={}", furn, furn);    // 占位符方式（推荐）
        return furn;
    }
}
```

Spring Boot 默认日志实现是 **SLF4J + Logback**（`spring-boot-starter-logging`，被 web starter 间接引入）。占位符方式只有在该级别日志真正输出时才会拼接字符串，性能更好。

---

## 三、yaml 配置文件（`configuration`） 【CHAIN】
yml 文件本身不用额外配置。只要文件名是 application.yml，放在 src/main/resources 下，Spring Boot 启动时就会自动加载，和 application.properties 一样。
不过"直接写就生效"有个前提：得有地方去读它。 分两种情况：

1. Spring Boot 自己认识的 key：写了就生效
   比如：
```
server:
    port: 9090
spring:
    datasource:
        url: jdbc:mysql://localhost:3306/xxx
这些 key 已经由自动配置类里的 XxxProperties 绑定好了（例如 ServerProperties 的前缀是 server），你只需要写值。
```

2. 自己定义的 key：必须有类来绑定
 configuration 模块里，yml 中 monster: 下的那一大段，之所以能生效，是因为 Monster.java 上写了：
```
@Component
@ConfigurationProperties(prefix = "monster")
```
如果去掉这个注解，yml 照样会被加载，但这些值没人用，相当于白写。绑定自定义 key 的方式有两种：
```
- @ConfigurationProperties(prefix = "...")：整组绑定到一个对象
- @Value("${monster.name}")：单个值注入
```
写 yml 容易踩的坑

1. 冒号后面必须有空格：id: 100 正确，写成 id:100 会解析错误
2. 只能用空格缩进，不能用 Tab。层级完全靠缩进表示
3. properties 和 yml 同时存在时，同一个 key 以 application.properties 为准（properties 优先级更高）
4. 加载位置：classpath:/（也就是 resources 根目录）和 classpath:/config/ 都会自动加载，后者优先级更高
5. 多环境：application-dev.yml 这类文件不会自动生效，需要在主配置里写 spring.profiles.active: dev 激活

另外，写自定义 key 时 IDEA 会标黄、没有提示，这不影响运行。如果想要代码提示，可以加 spring-boot-configuration-processor 依赖。


### 3.1 基本语法

1. 形式是 `key: value`，**冒号后面必须有空格**。
2. 用**缩进**表示层级关系，缩进只能用**空格**，不能用 Tab；空格数不重要，同一层级左对齐就行。
3. 大小写敏感；`#` 是注释。
4. 字符串不需要加引号。加了引号时：双引号 `"a\nb"` 会把 `\n` 转义成换行，单引号 `'a\nb'` 原样输出。
5. 同一目录下 `application.properties` 和 `application.yml` 同时存在时都会加载，**同一个 key 以 properties 为准**（properties 优先级高）。

6. YAML 是 “YAML Ain't a Markup Language” 的递归缩写，强调它**以数据为中心**，而不是以标记为中心，非常适合做配置文件。
7. 写 yml 时没有字段提示：引入 `spring-boot-configuration-processor`，并且输入 Bean 上配置的 `prefix` 后才会提示；还不行可以安装 yaml 插件。
8. properties 和 yml 对**同一前缀**都做了绑定时，properties 优先。开发时应避免两边重复配置。

### 3.2 数据类型

| 类型 | 行内写法 | 换行写法 |
| --- | --- | --- |
| 字面量：单个、不可再分的值（数字、布尔、字符串、日期、null） | `age: 500` | — |
| 对象 / Map（k-v 集合） | `car: {name: 宝马, price: 200000}` | 下一行缩进写 `name: 宝马` |
| 数组 / List / Set | `skill: [芭蕉扇, 牛魔拳]` | 下一行缩进写 `- 芭蕉扇` |

### 3.3 绑定复杂对象示例

```java
@ConfigurationProperties(prefix = "monster")
@Component
@Data
public class Monster {
    private Integer id;
    private String name;
    private Integer age;
    private Boolean isMarried;
    private Date birth;
    private Car car;                       // 对象
    private String[] skill;                // 数组
    private List<String> hobby;            // List
    private Map<String, Object> wife;      // Map
    private Set<Double> salaries;          // Set
    private Map<String, List<Car>> cars;   // Map 的 value 是 List<对象>
}
```

```yaml
monster:
  id: 100
  name: "牛魔王~~"
  age: 500
  isMarried: true
  birth: 2000/10/10          # 日期默认格式 yyyy/MM/dd
  car:                       # 对象 —— 换行格式
    name: 宝马~
    price: 300000
  skill:                     # 数组
    - 芭蕉扇~
    - 牛魔拳~
  hobby: [喝酒, 吃肉]        # List —— 行内格式
  wife:                      # Map 本质也是对象
    no1: 玉面狐狸~
    no2: 铁扇公主~
  salaries:
    - 10000
    - 20000
  cars:                      # Map<String, List<Car>>
    group1:
      - {name: 奔驰, price: 300000}   # 行内对象
      - name: 保时捷                   # 换行对象
        price: 400000
    group2:
      - {name: 奔驰~, price: 100000}
```

`@RestController` 的方法直接返回 `monster`，访问 `/monster` 就能看到绑定好的 JSON。

细节：

- 属性名 `isMarried` 在 yaml 里写 `isMarried` 或 `is-married` 都能绑定（Spring Boot 的**宽松绑定**）。
- 日期字段 `birth: 2000/10/10` 能直接绑定；写成 `2000-10-10` 默认会绑定失败（需要 `@DateTimeFormat` 指定格式）。

---

## 四、Web 开发（`springbootweb`）

### 4.1 静态资源访问 【CHAIN】

> **CHAIN 中**：Vue 前端构建后的产物（`index.html`、`assets/`、`favicon.svg`）放在 `src/main/resources/static/`，由 Spring Boot 当作静态资源直接提供。
>
> 问题：Vue Router 的路径（如 `/forecast`、`/transfers`）不是真实存在的文件，直接刷新会 404。解决办法是 `config/SpaForwardingController.java`：用一个 `@Controller` 把这些路径统一 `return "forward:/index.html";`，交给前端路由处理。这也印证了“请求先找 Controller，再找静态资源”的顺序。

**默认的静态资源目录**（源码 `WebProperties.Resources.CLASSPATH_RESOURCE_LOCATIONS`）：

```
classpath:/META-INF/resources/
classpath:/resources/
classpath:/static/
classpath:/public/
```

放在这些目录下的文件，用 `项目根路径/文件名` 就能访问，比如 `public/1.jpg` → `http://localhost:8080/1.jpg`，`META-INF/resources/4.jpg` → `/4.jpg`。

**原理**：

1. 静态资源默认映射 `/**`。
2. 请求进来，**先找 Controller 能不能处理**，处理不了再交给静态资源处理器，静态资源也找不到就 404。
3. 所以如果 Controller 有 `@RequestMapping("/1.jpg")`，访问 `/1.jpg` 返回的是 Controller 的结果，不是图片（`HiController` 里注释的那行就是演示这个冲突）。

**修改静态资源访问前缀**：

```yaml
spring:
  mvc:
    static-path-pattern: /hspres/**   # 访问变成 /hspres/1.jpg
```

**修改 / 增加静态资源目录**：

```yaml
spring:
  web:
    resources:
      # 会覆盖默认值！如果还想用默认目录，要把它们也写上
      static-locations: ["classpath:/hspimg/", "classpath:/META-INF/resources/",
                         "classpath:/resources/", "classpath:/static/", "classpath:/public/"]
```

**欢迎页**：静态资源目录下的 `index.html` 会作为欢迎页，访问 `/` 时显示。注意：如果配置了 `static-path-pattern`，欢迎页功能会失效。

补充：

- 常见的静态资源有 JS、CSS、图片（.jpg .png .gif .bmp .svg）、字体文件等。
- 默认目录的定义在 `WebProperties` 中，默认访问路径 `/**` 的定义在 `WebMvcProperties` 的 `staticPathPattern` 中。
- 修改访问前缀的典型场景：静态资源的路径和 Controller 的请求路径冲突。

### 4.2 Rest 风格请求 【CHAIN】

> **CHAIN 中**：Controller 用了 `@GetMapping`（约 275 处）、`@PostMapping`（约 175 处）、`@PutMapping`、`@DeleteMapping`。前端用 axios 直接发 PUT、DELETE 请求，所以**不需要** `HiddenHttpMethodFilter`。

同一个 URL，用 HTTP 方法区分操作：

```java
@GetMapping("/monster")     // 等价于 @RequestMapping(value = "/monster", method = RequestMethod.GET)  查询
@PostMapping("/monster")    // 添加
@PutMapping("/monster")     // 修改
@DeleteMapping("/monster")  // 删除
```

用 Postman 等工具可以直接发 PUT / DELETE。**浏览器表单只支持 GET 和 POST**，要发 PUT / DELETE 需要 `HiddenHttpMethodFilter`：

```yaml
spring:
  mvc:
    hiddenmethod:
      filter:
        enabled: true    # 默认 false，需要手动开启
```

```html
<form action="/monster" method="post">        <!-- 必须是 post -->
    <input type="hidden" name="_method" value="delete">  <!-- 参数名固定为 _method，大小写都行 -->
    <input type="submit" value="点击提交">
</form>
```

原理：过滤器拦截 POST 请求，取出 `_method` 的值，把 request 包装成方法为 DELETE 的 `HttpServletRequestWrapper`，再往后传。

补充：

- Postman、axios 等客户端可以直接发 PUT、DELETE，不需要开启这个过滤器；只有**浏览器表单**才需要。
- `_method` 的值可以是 PUT、DELETE、PATCH。PATCH 是对 PUT 的补充，用于对资源做**局部**更新。

### 4.3 视图解析与 `@Controller` / `@RestController` 【CHAIN】

> **CHAIN 中**：所有 `/api/**` 接口都用 `@RestController`（约 92 个），只返回 JSON。唯一用 `@Controller` 返回视图的是 `SpaForwardingController`，它返回 `forward:/index.html`。

`MonsterController` 用的是 `@Controller`（不是 `@RestController`），方法返回的字符串会被当成**视图名**：

```java
@RequestMapping("/go")
public String go() {
    return "hello";
}
```

```yaml
spring:
  mvc:
    view:
      prefix: /       # 注意要和 static-path-pattern 一致（改过前缀时这里也要改）
      suffix: .html
```

- 配置了视图解析器：`hello` → `/hello.html` → 请求转发 → 静态资源 `public/hello.html`。
- 没配置视图解析器：`hello` 被当作 `/hello` 路径转发，先看有没有 Controller 映射 `/hello`。
- 想直接返回字符串/JSON 数据，用 `@ResponseBody` 或 `@RestController`（= `@Controller` + `@ResponseBody`）。

### 4.4 接收请求参数的注解（`ParameterController`） 【CHAIN】

> **CHAIN 中**：`@RequestParam` 用得最多（约 576 处，常带 `required = false` 或 `defaultValue`），其次是 `@PathVariable`（约 193 处）和 `@RequestBody`（约 106 处）。`@RequestBody` 接收的是前端发来的 **JSON**，直接映射成 Java `record`，这是前后端分离项目的主流写法。

| 注解 | 作用 | 示例 |
| --- | --- | --- |
| `@PathVariable` | 取路径变量 | `/monster/{id}/{name}` |
| `@RequestHeader` | 取请求头 | `@RequestHeader("host")` |
| `@RequestParam` | 取请求参数（`?a=1&b=2` 或表单） | `@RequestParam("name")` |
| `@CookieValue` | 取 cookie | `@CookieValue("username")` |
| `@RequestBody` | 取**整个请求体**（POST） | `@RequestBody String content` |
| `@RequestAttribute` | 取 request 域属性 | `@RequestAttribute("user")` |
| `@SessionAttribute` | 取 session 域属性 | `@SessionAttribute("website")` |

**@PathVariable**

```java
@GetMapping("/monster/{id}/{name}")
public String pathVariable(@PathVariable("id") Integer id,
                           @PathVariable("name") String name_,          // 形参名可以随便起，注解里的名字要和 {name} 一致
                           @PathVariable Map<String, String> map) {      // 不写名字 + Map：拿到所有路径变量
```

**@RequestHeader**

```java
public String requestHeader(@RequestHeader("host") String host,             // 单个请求头，名字不区分大小写
                            @RequestHeader Map<String, String> header) {    // 所有请求头
```

**@RequestParam**

```java
// 请求：/hi?name=jack&fruit=apple&fruit=pear&id=300&address=北京
public String hi(@RequestParam(value = "name") String username,       // username-jack
                 @RequestParam("fruit") List<String> fruits,          // 同名多值 → List fruit-[apple, pear]
                 @RequestParam Map<String, String> paras) {}        // 所有参数 paras-{name=jack, fruit=apple, id=300, address=北京}
```

注意：`Map<String, String>` 接收所有参数时，**同名多值只保留第一个**（`fruit=apple`），要拿全部用 `List` 或 `MultiValueMap`。

**@CookieValue**

```java
public String cookie(@CookieValue(value = "cookie_key", required = false) String value,   // String：拿到 cookie 的值
                     @CookieValue(value = "username", required = false) Cookie cookie,    // Cookie：拿到封装好的 Cookie 对象
                     HttpServletRequest request) {                                        // 原生 API 也能用
```

- `required = false`：没有这个 cookie 时不报错，值为 `null`。测试时可以在浏览器开发者工具中手动添加 cookie。
- 易错：`request.getCookies()` 在浏览器没有任何 cookie 时返回 `null`，直接 for 循环会空指针。

**@RequestBody**

```java
@PostMapping("/save")
public String postMethod(@RequestBody String content) {
    // 表单提交 name=jack&age=20，content 就是 "name=jack&age=20"
}
```

**@RequestAttribute / @SessionAttribute**

```java
@GetMapping("/login")
public String login(HttpServletRequest request) {
    request.setAttribute("user", "jack");                                    // request 域
    request.getSession().setAttribute("website", "http://www.baidu.com");    // session 域
    return "forward:/ok";        // 请求转发，同一个 request
}

@GetMapping("/ok")
@ResponseBody
public String ok(@RequestAttribute(value = "user", required = false) String username,
                 @SessionAttribute(value = "website", required = false) String website) { ... }
```

**其他参数注解**（课程只是列出来了）：

- `@ModelAttribute`：把请求参数绑定到对象上，并且放进 Model。不写任何注解的 POJO 参数默认就是这个效果。
- `@MatrixVariable`：矩阵变量，形如 `/cars/sell;low=34;brand=byd`，默认关闭，很少用。

### 4.5 复杂参数：Map、Model、HttpServletResponse

```java
@GetMapping("/register")
public String register(Map<String, Object> map, Model model, HttpServletResponse response) {
    map.put("user", "hspedu");
    map.put("job", "java架构师");
    model.addAttribute("sal", 80000);
    response.addCookie(new Cookie("email", "hspedu@sohu.com"));   // 给浏览器写 cookie
    return "forward:/registerOk";
}
```

- 形参中的 `Map` 和 `Model` 底层是**同一个对象**（`BindingAwareModelMap`），放进去的数据最终都会被放到 **request 域**中，所以转发到 `/registerOk` 后用 `request.getAttribute("user")` 能拿到。
- 返回值 `forward:/xxx` 是请求转发，`redirect:/xxx` 是重定向（重定向是新请求，request 域数据会丢失）。

**SpringMVC 支持的复杂参数一览**：`Map`、`Model`、`Errors` / `BindingResult`（数据校验结果）、`RedirectAttributes`（**重定向时携带数据**）、`ServletResponse`、`SessionStatus`、`UriComponentsBuilder`、`ServletUriComponentsBuilder`、`HttpSession`。

### 4.6 自定义对象参数（POJO 封装）

```html
<form action="/savemonster" method="post">
    编号：<input name="id" value="100">
    姓名：<input name="name" value="牛魔王"/>
    婚否：<input name="isMarried" value="true"/>
    生日：<input name="birth" value="2000/11/11"/>
    坐骑名称：<input name="car.name" value="法拉利"/>      <!-- 级联属性：car.name -->
    坐骑价格：<input name="car.price" value="9999.9"/>
</form>
```

```java
@PostMapping("/savemonster")
public String saveMonster(Monster monster) { ... }   // 参数名和属性名对应即可自动封装，支持级联
```

数据都是字符串，转成 `Integer`、`Boolean`、`Date` 等是靠 SpringMVC 内置的**转换器**完成的。

### 4.7 自定义转换器 `Converter`

需求：表单只提交一个字符串 `car=避水金晶兽,666.6`，自动转成 `Car` 对象。

```java
@Configuration(proxyBeanMethods = false)
public class WebConfig {
    @Bean
    public WebMvcConfigurer webMvcConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addFormatters(FormatterRegistry registry) {
                registry.addConverter(new Converter<String, Car>() {
                    @Override
                    public Car convert(String source) {   // source = "避水金晶兽,666.6"
                        if (!ObjectUtils.isEmpty(source)) {
                            Car car = new Car();
                            String[] split = source.split(",");
                            car.setName(split[0]);
                            car.setPrice(Double.parseDouble(split[1]));
                            return car;
                        }
                        return null;
                    }
                });
            }
        };
    }
}
```

要点：

1. 定制 SpringMVC 的统一方式：往容器里注入一个 `WebMvcConfigurer`（或者让配置类 `implements WebMvcConfigurer`），重写对应方法——`addFormatters` 加转换器、`addInterceptors` 加拦截器等。
2. 转换器存放在 `GenericConversionService` 的 `converters` 中，底层是 `ConcurrentHashMap`，key 是 **“源类型 → 目标类型”**，内置了 124 个转换器。
3. 因为 key 是“源类型 → 目标类型”，注册多个 `String → Car` 的转换器时，**后注册的会覆盖前面的**，只有最后一个生效。

补充：内置转换器的 key 是 `GenericConverter.ConvertiblePair`，它保存了源类型 `sourceType` 和目标类型 `targetType`。

### 4.8 响应 JSON 与内容协商 【CHAIN】

> **CHAIN 中**：只用到了 **JSON 部分**。`@RestController` 直接返回对象或 `ResponseEntity<T>`（可以同时设置状态码），全局 Jackson 配置在 `application.yml` 的 `spring.jackson.*` 中。内容协商、xml 格式都没有用。

**返回 JSON**：方法加 `@ResponseBody`，直接返回对象即可。`spring-boot-starter-web` 已经引入了 jackson，底层由 `MappingJackson2HttpMessageConverter` 把对象转成 JSON。

```java
@GetMapping("/get/monster")
@ResponseBody
public Monster getMonster() { ... return monster; }
```

**内容协商**：根据客户端想要的格式，返回不同格式的数据。

1. 客户端通过请求头 `Accept` 告诉服务器它能接收什么类型（如 `application/xml`、`application/json`），带 `q` 权重。
2. 要返回 xml，需要引入依赖：

```xml
<dependency>
    <groupId>com.fasterxml.jackson.dataformat</groupId>
    <artifactId>jackson-dataformat-xml</artifactId>
</dependency>
```

引入后，浏览器直接访问会返回 **xml**（因为浏览器的 Accept 中 `application/xml` 权重比 `*/*` 高）；Postman 设置 `Accept: application/json` 返回 JSON。

3. 浏览器不方便改请求头，可以开启**基于请求参数**的内容协商：

```yaml
spring:
  mvc:
    contentnegotiation:
      favor-parameter: true          # 开启基于请求参数的内容协商
      parameter-name: hspformat      # 参数名，默认是 format
```

访问 `/get/monster?hspformat=json` 或 `?hspformat=xml` 即可指定格式。

补充：

- Postman 可以改 `Accept` 来切换格式，浏览器改不了，所以才需要基于请求参数的内容协商。
- 开启后由底层的 `ParameterContentNegotiationStrategy` 接收参数，参数名默认是 `format`。参数值必须是 Spring Boot 能处理的媒体类型（如 json、xml），不能乱写。

---

## 五、Thymeleaf + 用户管理系统（`springboot-usersys`）

### 5.1 Thymeleaf 基础

**① 是什么、怎么工作**

1. Thymeleaf 是和 Velocity、FreeMarker 类似的**服务端模板引擎**，可以完全替代 JSP（Spring Boot 不推荐 JSP，内嵌 Tomcat 对 JSP 支持不好）。
2. 优点：语法和 JSTL、OGNL 相似，上手快；页面本身就是合法的 html，不启动服务器用浏览器打开也能看到静态效果。
3. 缺点：性能不算高，适合单体应用。高并发项目更适合前后端分离（Vue + Axios + Spring Boot）。
4. 机制：数据在**服务端**渲染。用户请求 `manage.html` 时，模板引擎在服务器上把 `th:*` 处理成最终的 html 再返回。所以用 Thymeleaf **不是前后端分离**。

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-thymeleaf</artifactId>
</dependency>
```

自动配置（`ThymeleafProperties`）的默认值：模板在 `classpath:/templates/` 下，后缀 `.html`。所以 Controller 返回 `"adminLogin"` → `templates/adminLogin.html`。

**注意**：`templates` 目录下的页面**不能直接访问**，只能通过 Controller 转发；`static` 等目录下的才能直接访问。

页面要先声明命名空间：

```html
<html lang="en" xmlns:th="http://www.thymeleaf.org">
```

**② 表达式**

| 表达式 | 语法 | 用途 |
| --- | --- | --- |
| 变量取值 | `${...}` | 取 request 域、session 域（`${session.xxx}`）、对象的值 |
| 选择变量 | `*{...}` | 取上下文对象（`th:object` 指定的对象）的属性 |
| 消息 | `#{...}` | 取国际化等消息 |
| 链接 | `@{...}` | 生成链接，自动加上项目上下文路径，如 `@{/login}` |
| 片段 | `~{...}` | 类似 `jsp:include`，引入公共页面片段 |

- 字面量：文本 `'hello'`、数字 `10`、布尔 `true`、空值 `null`。
- 文本操作：拼接 `+`；变量替换 `|age= ${age}|`。
- 行内写法：在标签体中直接输出 `[[${...}]]`，如 `欢迎您:[[${session.loginAdmin.name}]]`。

**③ 运算符**

| 类型 | 运算符 |
| --- | --- |
| 数学 | `+ - * / %` |
| 布尔 | `and`、`or`、`!`、`not` |
| 比较 | `> < >= <=`（`gt lt ge le`）、`== !=`（`eq ne`） |
| 条件 | `(if) ? (then)`、`(if) ? (then) : (else)`、默认值 `(value) ?: (defaultvalue)` |

**④ 常用 th 属性**（order 越小，执行优先级越高）

| 属性 | 作用 | order |
| --- | --- | --- |
| `th:insert` / `th:replace` / `th:include` | 引入代码块，常用于提取公共代码（三者的区别较大，用错会破坏 html 结构） | 1 |
| `th:each` | 遍历 | 2 |
| `th:if` / `th:unless` / `th:switch` / `th:case` | 条件判断 | 3 |
| `th:object` | 声明变量，配合 `*{}` 使用 | 4 |
| `th:attr` | 修改任意属性（实际开发中用得少） | 5 |
| `th:value` / `th:src` / `th:href` | 修改指定属性 | 6 |
| `th:text` / `th:utext` | 设置标签文本：`th:text` 会**转义** html 标签，`th:utext` 不转义（会把 html 渲染出来） | 7 |
| `th:fragment` | 定义代码块，供 `th:insert` 引用 | 8 |

**⑤ 迭代与条件**

```html
<tr th:each="user:${users}">
    <td th:text="${user.id}">a</td>       <!-- 有数据时 a 被替换 -->
    <td th:text="${user.name}">b</td>
</tr>

<!-- 第二个变量是迭代状态：index、count、size、odd、even、first、last -->
<tr th:each="prod,iterStat : ${prods}" th:class="${iterStat.odd}? 'odd'">

<!-- 带参数的链接：/product/comments?prodId=xx；评论列表不为空才显示 -->
<a th:href="@{/product/comments(prodId=${prod.id})}"
   th:if="${not #lists.isEmpty(prod.comments)}">view</a>

<div th:switch="${user.role}">
    <p th:case="'admin'">管理员</p>
    <p th:case="*">其他</p>                              <!-- * 表示默认 -->
</div>
```

**⑥ 注意点**

1. `th:each` 写在**要重复的那个标签上**：要循环 div 里的 p，就把 `th:each` 写在 p 上；写在 div 上，会把整个 div 重复多次。
2. 变量表达式中的内置对象和方法以 `#` 开头（如 `#lists`、`#strings`、`#dates`），不要和消息表达式 `#{}` 弄混。

### 5.2 登录功能

```java
@GetMapping(value = {"/", "/login"})     // 去登录页
public String login() { return "adminLogin"; }

@PostMapping("/login")                   // 处理登录
public String login(Admin admin, HttpSession session, Model model) {
    if (StringUtils.hasText(admin.getName()) && "666".equals(admin.getPassword())) {
        session.setAttribute("loginAdmin", admin);   // 登录信息存 session
        return "redirect:/manage.html";              // 重定向
    } else {
        model.addAttribute("msg", "账号/用户错误");
        return "adminLogin";                          // 转发回登录页，带上错误信息
    }
}

@GetMapping("/manage.html")             // 映射路径写成 manage.html，更明确表示要去哪个页面
public String mainPage(Model model) {
    model.addAttribute("users", users);
    return "manage";                    // → templates/manage.html
}
```

- 登录成功用**重定向**而不是转发：防止刷新页面时表单**重复提交**（PRG 模式：Post → Redirect → Get）。
- 一开始在 `mainPage` 方法里判断 session 有没有 `loginAdmin`，后面统一改用**拦截器**校验。

### 5.3 拦截器 `HandlerInterceptor` 【CHAIN】

> **CHAIN 中**：`config/WebMvcConfig.java` 用的是“配置类 `implements WebMvcConfigurer`”的写法，并通过**构造器注入**了 4 个拦截器（它们都是 Spring 组件，不是 `new` 出来的），都注册在 `/api/**` 上：`UsageInterceptor`（使用统计）、`PsQueryStatsInterceptor`（统计 PrestaShop 查询）、`PsSiteRequestBinding`（按市场绑定数据源）、`WorkbenchTimingInterceptor`（接口耗时）。
>
> 注册顺序有讲究：`preHandle` 按注册顺序执行，`afterCompletion` **倒序**执行。所以 `workbenchTiming` 故意注册在 `psStats` 后面，这样它的 `afterCompletion` 先执行，还能读到 PS 查询的统计结果。

```java
public class LoginInterceptor implements HandlerInterceptor {
    @Override   // 目标方法执行前调用；返回 true 放行，false 拦截
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Object loginAdmin = request.getSession().getAttribute("loginAdmin");
        if (loginAdmin != null) return true;
        request.setAttribute("msg", "你没有登录/请登录~~");
        request.getRequestDispatcher("/").forward(request, response);   // 转发回登录页
        return false;
    }
    @Override   // 目标方法执行后、视图渲染前
    public void postHandle(...) { }
    @Override   // 视图渲染完成后（无论是否异常）
    public void afterCompletion(...) { }
}
```

注册拦截器（两种写法，效果一样）：

```java
// 写法1：配置类 implements WebMvcConfigurer
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")                                   // 拦截所有请求
                .excludePathPatterns("/", "/login", "/images/**");        // 放行
    }
}

// 写法2：@Bean 注入一个 WebMvcConfigurer（项目最终用的这种）
@Bean
public WebMvcConfigurer webMvcConfigurer() {
    return new WebMvcConfigurer() {
        @Override
        public void addInterceptors(InterceptorRegistry registry) { ... }
    };
}
```

**易错点**：

1. `/**` 会把**静态资源也拦截**掉（登录页的图片显示不出来），所以要放行 `/images/**` 等静态资源路径。
2. `getRequestURI()` 得到 `/manage.html`；`getRequestURL()` 得到完整的 `http://localhost:8080/manage.html`。
3. 拦截器是 SpringMVC 的，只拦截经过 `DispatcherServlet` 的请求；Filter 是 Servlet 规范的，任何请求都会经过。

**URI 和 URL**：URI（Uniform Resource Identifier）是**标识符**，唯一标识一个资源；URL（Uniform Resource Locator）是**定位符**，给出找到资源的完整路径。

#### 拦截器 vs 过滤器 【CHAIN】

| | 过滤器 Filter | 拦截器 Interceptor |
| --- | --- | --- |
| 来源 | `javax.servlet.Filter`，Servlet 规范定义 | Spring 组件，由 Spring 容器管理 |
| 依赖 | 依赖 Tomcat 等 Web 容器，只能用于 Web 程序 | 不依赖 Web 容器，也能用于普通 Application 程序 |
| 触发时机 | 请求进入容器之后、进入 Servlet **之前**预处理；Servlet 处理完后结束 | 请求进入 `DispatcherServlet` 之后、进入 Controller **之前**预处理；视图渲染完后结束 |
| 作用范围 | 所有请求，包括静态资源、原生 Servlet | 只有经过 `DispatcherServlet` 的请求 |
| 请求转发 | 默认**不处理**请求转发（dispatcherType 默认只有 REQUEST） | **会**处理请求转发 |

执行顺序：`Filter → DispatcherServlet → Interceptor.preHandle → Controller → Interceptor.postHandle → 视图渲染 → Interceptor.afterCompletion → Filter 结束`。

> **CHAIN 中**：两种都用了，分工很典型：
>
> - **过滤器**做所有请求都要经过的事，比如登录鉴权 `auth/PrestashopAuthFilter.java`（未登录返回 401、无权限返回 403，请求不会进入 SpringMVC）、`config/ApiNoStoreFilter.java`（给 `/api` 响应加禁止缓存头）、`config/RequestLoggingFilter.java`（请求日志）。写法是 `@Component` + `extends OncePerRequestFilter`（保证同一个请求只执行一次），用 `@Order` 控制先后顺序，用 `shouldNotFilter` 排除不需要处理的请求。
> - **拦截器**做和 Controller 相关的事（统计、计时、绑定数据源），见上面的 `WebMvcConfig`。

### 5.4 文件上传 【CHAIN】

> **CHAIN 中**：`autoto/web/AutoToController.java`、`po/stepin/NewPoStepInController.java` 用 `MultipartFile` 接收上传的 Excel / CSV（再用 POI 解析）。`application.yml` 中设置了 `max-file-size: 6MB`、`max-request-size: 8MB`：注释里写明，如果不调大，Spring 默认的 1MB 限制会在业务代码返回友好提示之前就把文件拒绝掉。

```html
<form th:action="@{/upload}" method="post" enctype="multipart/form-data">  <!-- 必须 post + multipart -->
    头像: <input type="file" name="header">
    宠物: <input type="file" name="photos" multiple>   <!-- multiple：可以选多个文件 -->
</form>
```

```java
@PostMapping("/upload")
@ResponseBody
public String upload(@RequestParam("name") String name,
                     @RequestParam("header") MultipartFile header,      // 单文件
                     @RequestParam("photos") MultipartFile[] photos)    // 多文件
                     throws IOException {

    // 运行时的类路径，即 target/classes/
    String path = ResourceUtils.getURL("classpath:").getPath();
    // 按日期动态创建目录：static/images/upload/2022/08/13
    File dir = new File(path + WebUtils.getUploadFileDirectory());
    if (!dir.exists()) dir.mkdirs();

    if (!header.isEmpty()) {
        // 防止文件重名覆盖：UUID + 时间戳 + 原文件名
        String fileName = UUID.randomUUID() + "_" + System.currentTimeMillis() + "_" + header.getOriginalFilename();
        header.transferTo(new File(dir.getAbsolutePath() + "/" + fileName));   // 保存
    }
    for (MultipartFile photo : photos) { ... 同上 ... }
    return "注册用户成功/文件上传成功";
}
```

```java
public class WebUtils {
    public static String UPLOAD_FILE_DIRECTORY = "static/images/upload/";
    public static String getUploadFileDirectory() {
        return UPLOAD_FILE_DIRECTORY + new SimpleDateFormat("yyyy/MM/dd").format(new Date());
    }
}
```

大小限制（默认单文件 1MB、单次请求 10MB，超出抛 `MaxUploadSizeExceededException`）：

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 10MB       # 单个文件
      max-request-size: 50MB    # 一次请求的总大小
```

细节：上传接口 `/upload`、`/upload.html` 要在拦截器中放行（或者先登录）。保存到 `target/classes` 下是为了演示能直接访问，`mvn clean` 后会被清掉，实际项目一般存到独立的文件服务器 / OSS。

### 5.5 异常处理 【CHAIN】

> **CHAIN 中**：前后端分离，所以异常不返回错误页面，而是返回 **JSON + 状态码**：
>
> - `@ControllerAdvice` + `@ExceptionHandler` 返回 `ResponseEntity`，如 `demand/team/PlannerSamplesAdvice.java` 把业务异常转成 503 + JSON，`market/PsSiteRefusalAdvice.java` 把某个市场暂不支持的数据库访问转成 501 + JSON。
> - 最常用的是直接 `throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "原因")`（约 400 处）。它是 Spring 5 起提供的写法，作用和“自定义异常 + `@ResponseStatus`”一样，但不用为每种错误都写一个异常类。
> - `@ResponseStatus(HttpStatus.NO_CONTENT)` 也可以写在 **Controller 方法**上，指定成功时返回的状态码（如删除成功返回 204）。
> - `server.error.include-message: always` 让 `/error` 的 JSON 中带上异常信息，前端就能直接显示原因。
> - `@ControllerAdvice` 还能配合 `ResponseBodyAdvice` 在响应体写出之前统一加工，比如 `auth/ColumnPermissions.java` 按权限隐藏列。

**① 默认机制**

1. 出错时 Spring Boot 转发到 `/error`，由 `BasicErrorController` 处理：浏览器返回一个白页（Whitelabel Error Page），Postman 等客户端返回 JSON（`timestamp`、`status`、`error`、`path`）。
2. `DefaultErrorViewResolver` 根据状态码找错误页面，查找顺序：
   - `templates/error/状态码.html`（如 `404.html`、`500.html`）→ `static/error/状态码.html`
   - 找不到再找 `templates/error/4xx.html` 或 `5xx.html`（按状态码首位数字模糊匹配）
   - 都没有就用默认白页
3. 页面中可以取 `${status}`（状态码）、`${error}`（错误信息）。

测试：
- `/err`：`10 / 0` 算术异常 → 500 → `500.html`
- `/err2` 映射的是 POST，用 GET 访问 → 405 → 没有 `405.html`，匹配 `4xx.html`
- 访问不存在的路径 → 404 → `404.html`

**② 全局异常处理器 `@ControllerAdvice` + `@ExceptionHandler`**

```java
@ControllerAdvice          // 标识全局异常处理器，会注入容器
public class GlobalExceptionHandler {
    @ExceptionHandler({ArithmeticException.class, NullPointerException.class, AccessException.class})
    public String handleAritException(Exception e, Model model, HandlerMethod handlerMethod) {
        model.addAttribute("msg", e.getMessage());                      // 异常信息带到页面
        log.info("异常发生的方法是={}", handlerMethod.getMethod());       // 拿到出异常的方法
        return "/error/global";                                          // 视图
    }
}
```

全局异常处理器**优先于**默认的错误页面：配置了它之后，`/err` 的算术异常进入 `global.html`，不再是 `500.html`。

**③ 自定义异常 + `@ResponseStatus`**

```java
@ResponseStatus(value = HttpStatus.FORBIDDEN)     // 抛出这个异常时，返回 403 状态码
public class AccessException extends RuntimeException {
    public AccessException(String message) { super(message); }
    public AccessException() { }
}
```

- 没有被全局异常处理器处理时：返回 403 → 匹配 `4xx.html`。
- 本项目全局处理器的 `@ExceptionHandler` 里也写了 `AccessException.class`，所以最终进的是 `global.html`。

**处理优先级**：`@ExceptionHandler`（`ExceptionHandlerExceptionResolver`）> `@ResponseStatus`（`ResponseStatusExceptionResolver`）> SpringMVC 内置异常（`DefaultHandlerExceptionResolver`，如 405）> 都处理不了就转发 `/error` 走默认机制。

**底层补充**：

- 默认机制：对 Postman 这类**机器客户端**，`/error` 返回 JSON（错误、状态码、异常信息）；对**浏览器**返回 whitelabel 错误页（HTML）。
- 全局异常底层由 `ExceptionHandlerExceptionResolver` 支持。
- `@ResponseStatus` 底层由 `ResponseStatusExceptionResolver` 支持，它调用 `response.sendError(statusCode, resolvedReason)`，所以之后仍然会根据状态码去匹配 `4xx.html` 等页面。

### 5.6 注入原生 Servlet、Filter、Listener 【CHAIN】

> **CHAIN 中**：只注入了 Filter，用的是本节最后提到的“`@Component` 直接注入”方式（继承 `OncePerRequestFilter`），没有用 `@WebFilter` 或 `FilterRegistrationBean`。具体见上面的“拦截器 vs 过滤器”。

**方式一：注解 + `@ServletComponentScan`**

```java
@WebServlet(urlPatterns = {"/servlet01", "/servlet02"})
public class Servlet_ extends HttpServlet { ... }

@WebFilter(urlPatterns = {"/css/*", "/images/*"})
public class Filter_ implements Filter { ... chain.doFilter(request, response); ... }   // 放行

@WebListener
public class Listener_ implements ServletContextListener { ... }   // 项目初始化 / 销毁时回调

// 主程序上必须加，否则原生组件不会被注入
@ServletComponentScan(basePackages = "com.hspedu.springboot")
@SpringBootApplication
public class Application { }
```

**方式二：`RegistrationBean`（项目最终用的这种，原生类上不加注解）**

```java
@Configuration(proxyBeanMethods = true)
public class RegisterConfig_ {
    @Bean
    public ServletRegistrationBean servlet_() {
        return new ServletRegistrationBean(new Servlet_(), "/servlet01", "/servlet02");
    }
    @Bean
    public FilterRegistrationBean filter_() {
        FilterRegistrationBean bean = new FilterRegistrationBean(new Filter_());
        bean.setUrlPatterns(Arrays.asList("/css/*", "/images/*"));
        return bean;
    }
    @Bean
    public ServletListenerRegistrationBean listener_() {
        return new ServletListenerRegistrationBean(new Listener_());
    }
}
```

**重点：为什么原生 Servlet 不会被拦截器拦截？**

- 容器里现在有两个 Servlet：`DispatcherServlet`（映射 `/`）和 `Servlet_`（映射 `/servlet01`）。
- Tomcat 对 url-pattern 采用**精确优先**原则：`/servlet01` 比 `/` 更精确，所以请求直接交给 `Servlet_`，**不经过 `DispatcherServlet`**，自然也不会走 SpringMVC 的拦截器。
- `DispatcherServlet` 本身也是这样注册进来的：`DispatcherServletAutoConfiguration` 中通过 `DispatcherServletRegistrationBean` 注入，默认路径 `/`（可用 `spring.mvc.servlet.path` 修改）。

另外，直接给一个 `Filter` 实现类加 `@Component` 也能注入（`HspFilter` 中注释掉的写法），默认拦截所有请求 `/*`。

### 5.7 内置 Tomcat 的配置与切换 【CHAIN】

> **CHAIN 中**：`application.yml` 中的 `server:` 配置了：
>
> - `port: ${SCM_PORT:8080}`；
> - `shutdown: graceful`：优雅停机，停服务时先不接新请求，等正在处理的请求完成，最多等 `spring.lifecycle.timeout-per-shutdown-phase: 30s`；
> - `compression.enabled: true`：对 2KB 以上的 JSON、HTML、CSS、JS 响应做 gzip 压缩。

**方式一：配置文件**（属性类 `ServerProperties`）

```yaml
server:
  port: 9999
  tomcat:
    threads:
      max: 10              # 最大工作线程，默认 200
      min-spare: 5         # 最小空闲线程，默认 10
    accept-count: 200      # 线程都忙时，排队等待的请求数，默认 100
    max-connections: 2000  # 最大连接数
    connection-timeout: 10000   # 建立连接超时，毫秒
```

**方式二：实现 `WebServerFactoryCustomizer`**

```java
@Component
public class CustomizationBean implements WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> {
    @Override
    public void customize(ConfigurableServletWebServerFactory server) {
        server.setPort(10000);
    }
}
```

**切换成 Undertow**：排除 tomcat starter，引入 undertow starter。

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
        </exclusion>
    </exclusions>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-undertow</artifactId>
</dependency>
```

注意：排除 Tomcat 后，代码中用到的 `javax.servlet` 相关类（如 `Servlet_`）由 undertow 提供的 servlet-api 提供，不受影响；但不能再用 Tomcat 特有的类。

### 5.8 数据库访问：JdbcTemplate + HikariCP 【CHAIN】

> **CHAIN 中**：这是项目的主力数据访问方式（`JdbcTemplate` 出现约 3000 次）。连接池是默认的 Hikari，并且是**多数据源**：
>
> - `config/ScmDataSourceConfig.java`：自己的库 `ecosa_scm`，用 `@Primary` 标为主数据源。JPA、Flyway 和不带 `@Qualifier` 的 `JdbcTemplate` 注入都用它。
> - `config/PrestashopDataSourceConfig.java`：PrestaShop 的只读库，用 `DataSourceBuilder.create().type(HikariDataSource.class)` 创建，Bean 名为 `psSlaveDataSource`，使用时用 `@Qualifier("psSlaveDataSource")` 区分。
> - 连接池配置：`spring.datasource.hikari.pool-name`、`maximum-pool-size`；驱动 `com.mysql.cj.jdbc.Driver`（MySQL 8）。
> - URL 参数 `rewriteBatchedStatements=true`：让 `jdbcTemplate.batchUpdate` 把一批数据合并成一条多行 INSERT，批量写入快很多。

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jdbc</artifactId>   <!-- 带来 HikariCP、spring-jdbc、事务 -->
</dependency>
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>5.1.49</version>   <!-- 仲裁默认 8.0.26，要和自己的 MySQL 版本对应 -->
</dependency>
```

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/spring_boot?useSSL=true&useUnicode=true&characterEncoding=UTF-8
    username: root
    password: xxx
    driver-class-name: com.mysql.jdbc.Driver     # 5.x 驱动；8.x 驱动是 com.mysql.cj.jdbc.Driver
```

- 默认数据源是 **HikariDataSource**（`DataSourceAutoConfiguration`），速度快，号称最快的连接池。
- `JdbcTemplateAutoConfiguration` 自动注入了 `JdbcTemplate`，直接用：

```java
@Resource
private JdbcTemplate jdbcTemplate;

BeanPropertyRowMapper<Furn> rowMapper = new BeanPropertyRowMapper<>(Furn.class);   // 列名 → 属性名，下划线自动转驼峰
List<Furn> furns = jdbcTemplate.query("select * from `furn`", rowMapper);
System.out.println(jdbcTemplate.getDataSource().getClass());   // 查看当前数据源类型
```

注意：`url` 中不写 `useSSL` 时，5.x 驱动启动会有一大段红色 SSL 警告，不影响使用。

### 5.9 测试类 【CHAIN】

> **CHAIN 中**：`@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)` 不启动 Web 服务器，只启动容器；`WebEnvironment.RANDOM_PORT` 启动真实 Tomcat 并使用随机端口（如测试过滤器、文件上传）。测试数据库用 Testcontainers：`url: jdbc:tc:mysql:8.0:///ecosa_scm`，测试时自动在 Docker 中起一个 MySQL。大部分单元测试则是 JUnit 5 + Mockito，直接 `mock(JdbcTemplate.class)`，不启动容器。

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>   <!-- 带 JUnit5 -->
</dependency>
```

```java
@SpringBootTest     // 会启动 Spring Boot 容器，可以直接 @Resource 注入组件
public class ApplicationTests {
    @Resource
    private JdbcTemplate jdbcTemplate;

    @Test           // org.junit.jupiter.api.Test（JUnit5）
    public void contextLoads() { ... }
}
```

**易错点**：测试类所在的包要和主程序**同包或在其子包下**，否则 `@SpringBootTest` 找不到 `@SpringBootConfiguration`，报 `Unable to find a @SpringBootConfiguration`。

### 5.10 切换 Druid 数据源

Druid 是阿里的连接池，优势是自带**监控**（SQL 监控、Web 关联监控、SQL 防火墙）。

**为什么自己注入 DataSource 后 Hikari 就失效了？** 因为默认数据源的配置类上有 `@ConditionalOnMissingBean({DataSource.class, XADataSource.class})`，容器里已经有用户的 `DataSource`，默认的就不注入了。

**方式一：自己写配置类**（引入 `com.alibaba:druid:1.1.17`）

```java
@Configuration
public class DruidDataSourceConfig {

    @ConfigurationProperties("spring.datasource")   // 自动把 yml 中的 url/username/password 等通过 setter 绑定到 DruidDataSource
    @Bean
    public DataSource dataSource() throws SQLException {
        DruidDataSource druidDataSource = new DruidDataSource();
        druidDataSource.setFilters("stat,wall");     // stat：SQL 监控；wall：SQL 防火墙
        return druidDataSource;
    }

    // 监控页：访问 /druid/index.html
    @Bean
    public ServletRegistrationBean statViewServlet() {
        ServletRegistrationBean<StatViewServlet> bean =
                new ServletRegistrationBean<>(new StatViewServlet(), "/druid/*");
        bean.addInitParameter("loginUsername", "hsp");     // 监控页登录账号密码
        bean.addInitParameter("loginPassword", "666666");
        return bean;
    }

    // Web 应用监控：采集 web-jdbc 关联的监控数据（URI 监控、Session 监控）
    @Bean
    public FilterRegistrationBean webStatFilter() {
        FilterRegistrationBean<WebStatFilter> bean = new FilterRegistrationBean<>(new WebStatFilter());
        bean.setUrlPatterns(Arrays.asList("/*"));
        bean.addInitParameter("exclusions", "*.js,*.gif,*.jpg,*.png,*.css,*.ico,/druid/*");   // 静态资源不监控
        return bean;
    }
}
```

这里又用到了 5.6 的 `RegistrationBean` 方式注入原生 Servlet / Filter —— Druid 的监控页本质就是一个 Servlet。

**方式二：`druid-spring-boot-starter`，全部写在配置文件里**

```xml
<dependency>
    <groupId>com.alibaba</groupId>
    <artifactId>druid-spring-boot-starter</artifactId>
    <version>1.1.17</version>
</dependency>
```

```yaml
spring:
  datasource:
    url: ...
    druid:
      stat-view-servlet:          # 监控页
        enabled: true
        login-username: jack
        login-password: 666
        reset-enable: false       # 禁止页面上的“重置”按钮
      web-stat-filter:            # web 监控
        enabled: true
        url-pattern: /*
        exclusions: '*.js,*.gif,*.jpg,*.png,*.css,*.ico,/druid/*'
      filter:
        stat:                     # SQL 监控
          enabled: true
          slow-sql-millis: 1000   # 超过 1 秒算慢 SQL
          log-slow-sql: true
        wall:                     # SQL 防火墙
          enabled: true
          config:
            drop-table-allow: false     # 禁止 drop table
```

注意：两种方式**选一种用**。starter 和自定义 `DataSource` 同时存在时，自定义的 `@Bean` 生效，starter 里关于数据源的配置就不起作用了。

**Druid 监控功能汇总**（监控页 `/druid/index.html`）：

| 监控 | 开启方式 | 说明 |
| --- | --- | --- |
| SQL 监控 | `setFilters("stat")` | 每条 SQL 的执行次数、耗时、慢 SQL |
| SQL 防火墙 | `setFilters("wall")` | 拦截危险 SQL（如 drop table），防 SQL 注入 |
| Web 关联监控 | `WebStatFilter` | 每个 URI 的请求次数、耗时、关联的 SQL |
| Session 监控 | `WebStatFilter`（默认开启） | 每个 Session 的请求数、SQL 数。注意**要先登录业务系统**、产生 Session 后才有数据 |

---

## 六、整合 MyBatis（`springboot-mybatis`）

### 6.1 依赖与配置

```xml
<dependency>
    <groupId>org.mybatis.spring.boot</groupId>
    <artifactId>mybatis-spring-boot-starter</artifactId>
    <version>2.2.2</version>     <!-- 第三方 starter，不在仲裁范围，要写版本 -->
</dependency>
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>   <!-- 用仲裁版本 8.0.26 -->
</dependency>
```

```yaml
server:
  port: 9090
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver    # 8.x 驱动
    url: jdbc:mysql://localhost:3306/springboot_mybatis?useSSL=true&useUnicode=true&characterEncoding=UTF-8
    username: root
    password: xxx

mybatis:
  mapper-locations: classpath:mapper/*.xml                 # 扫描 Mapper.xml
  type-aliases-package: com.hspedu.springboot.mybatis.bean # 别名：xml 中直接写 Monster
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 控制台输出 SQL
  #config-location: classpath:mybatis-config.xml           # 或者用传统的 mybatis-config.xml
```

**两种配置方式的选择**：配置简单就直接写在 `application.yml` 的 `mybatis:` 下；配置很多可以单独写一个 `mybatis-config.xml`，用 `config-location` 指定。**两者不能同时用**：同时配置 `config-location` 和 `configuration` 会报错（`Property 'configuration' and 'configLocation' can not specified with together`）。

```xml
<!-- mybatis-config.xml 的等价写法 -->
<configuration>
    <settings>
        <setting name="logImpl" value="STDOUT_LOGGING"/>
    </settings>
    <typeAliases>
        <package name="com.hspedu.springboot.mybatis.bean"/>
    </typeAliases>
</configuration>
```

### 6.2 分层代码

**Bean**

```java
@Data
public class Monster {
    private Integer id;
    private Integer age;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")   // 返回 JSON 时的日期格式和时区
    private Date birthday;
    private String email;
    private String name;
    private String gender;
    private Double salary;
}
```

`@JsonFormat` 解决两个问题：Jackson 默认把 `Date` 输出成时间戳；默认时区是 GMT，比北京时间少 8 小时。

**Mapper 接口 + XML**

```java
@Mapper          // 标识 Mapper 接口，MyBatis 会扫描并创建代理对象注入容器
public interface MonsterMapper {
    Monster getMonsterById(Integer id);
}
```

```xml
<mapper namespace="com.hspedu.springboot.mybatis.mapper.MonsterMapper">   <!-- 接口全类名 -->
    <select id="getMonsterById" resultType="Monster">                      <!-- id = 方法名；Monster 是别名 -->
        SELECT * FROM `monster` WHERE id=#{id}
    </select>
</mapper>
```

Mapper 多时不用每个都加 `@Mapper`，可以在主程序上加 `@MapperScan("com.hspedu.springboot.mybatis.mapper")`。

**Service / Controller**

```java
public interface MonsterService {
    Monster getMonsterById(Integer id);
}

@Service
public class MonsterServiceImpl implements MonsterService {
    @Resource
    private MonsterMapper monsterMapper;
    public Monster getMonsterById(Integer id) { return monsterMapper.getMonsterById(id); }
}

@Controller
public class MonsterController {
    @Resource
    private MonsterService monsterService;

    @ResponseBody
    @GetMapping("/monster")          // /monster?id=1
    public Monster getMonsterById(@RequestParam(value = "id") Integer id) {
        return monsterService.getMonsterById(id);
    }
}
```

**数据源**：同样写了 `DruidDataSourceConfig`（只 `new DruidDataSource()` 并绑定 `spring.datasource`），用测试类 `jdbcTemplate.getDataSource().getClass()` 验证数据源已经换成 `DruidDataSource`。

---

## 七、整合 MyBatis-Plus（`springboot-mybatisplus`）

> 本目录下的工程只完成了环境搭建（依赖、yml、Druid 数据源）；下面的 Bean、Mapper、Service、Controller 是根据 PDF 补充的完整写法。

### 7.1 MyBatis-Plus 是什么

- MyBatis-Plus（简称 MP）是 MyBatis 的**增强工具**，在 MyBatis 的基础上**只做增强、不做改变**，为简化开发、提高效率而生。
- 内置**通用 Mapper、通用 Service**，少量配置就能完成单表的大部分 CRUD；还有强大的**条件构造器**（`QueryWrapper` 等）。
- 官网：https://baomidou.com

### 7.2 依赖与配置

```xml
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-boot-starter</artifactId>
    <version>3.4.3</version>
</dependency>
```

- MP starter 已经包含了 MyBatis 和 mybatis-spring，**不要再引入** `mybatis-spring-boot-starter`。
- 数据源同样用 `DruidDataSourceConfig` 换成 Druid（库 `springboot_mybatisplus`）。启动后看控制台的 MP banner，确认 MP 引入成功。
- MP 的配置前缀是 `mybatis-plus:`（如 `mybatis-plus.configuration.log-impl`），默认的 Mapper XML 位置是 `classpath*:/mapper/**/*.xml`。

### 7.3 代码实现

**Bean：`@TableName`**

```java
@Data
@TableName("monster")    // 类名和表名一致（Monster ↔ monster）时可以省略；不一致时用它指定表名
public class Monster {
    private Integer id;
    private Integer age;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date birthday;
    private String email;
    private String name;
    private String gender;
    private Double salary;
}
```

**Mapper：继承 `BaseMapper`**

```java
// BaseMapper 已经提供了 selectById、selectList、insert、updateById、deleteById 等 CRUD 方法，直接用
// 不满足需求时，再在这里加方法、写 MonsterMapper.xml
public interface MonsterMapper extends BaseMapper<Monster> { }
```

**Service：接口继承 `IService`，实现类继承 `ServiceImpl`**

```java
// IService 提供了 getById、list、save、updateById、removeById 等方法，底层调用的是 BaseMapper
public interface MonsterService extends IService<Monster> { }

@Service
public class MonsterServiceImpl extends ServiceImpl<MonsterMapper, Monster> implements MonsterService { }
```

**Controller**

```java
@Controller
public class MonsterController {
    @Autowired
    MonsterService monsterService;

    @ResponseBody
    @GetMapping("/monster")          // /monster?id=1
    public Monster getByMonsterId(@RequestParam("id") Integer id) {
        return monsterService.getById(id);
    }

    @ResponseBody
    @GetMapping("/list")
    public List<Monster> listMonster() {
        return monsterService.list();
    }
}
```

**主程序：扫描 Mapper**

```java
@MapperScan("com.hspedu.mybatisplus.mapper")   // Mapper 接口上没有 @Mapper 时，必须在这里指定扫描包
@SpringBootApplication
public class Application { ... }
```

### 7.4 注意事项

1. `@TableName`：类名能和表名对上就省略，对不上才指定。
2. MP starter 引入了 `mybatis-plus`、`mybatis-plus-extension`、`mybatis`、`mybatis-spring`、`spring-boot-starter-jdbc` 等依赖，可以在依赖树中查看。
3. 开发时可以安装 IDEA 插件 **MyBatisX**：能在 Mapper 接口和 XML 之间跳转，还能根据表生成代码。
4. 主键默认按 `id` 字段识别；名字不一样用 `@TableId` 指定。

---

## 八、底层机制：`SpringApplication.run()` 如何启动内置 Tomcat（`hsp-springboot`）

### 8.1 源码调用链（Debug 跟踪） 【CHAIN】

> **CHAIN 中**：调用链最后一步 `callRunners(...)` 会执行容器中所有 `ApplicationRunner` / `CommandLineRunner`，此时容器和 Tomcat 都已经启动完成。项目用它做**启动后的初始化任务**：`shared/sync/StartupSyncRunner.java`（Flyway 建表完成后，从 PrestaShop 数据初始化 SCM 表）、`shared/jobs/JobRunRecoveryRunner.java`（把上次停机时还停在 running 状态的任务记录标成 failed）、`demand/money/SkuCostSyncService.java`。

```
SpringApplication.run(MainApp.class, args)
 └─ new SpringApplication(primarySources).run(args)
     ├─ prepareEnvironment(...)            // 准备环境，读取配置文件
     ├─ printBanner(...)                    // 打印 banner
     ├─ createApplicationContext()          // ★ 创建容器
     │    └─ 根据 webApplicationType 创建，默认 SERVLET
     │       → new AnnotationConfigServletWebServerApplicationContext()
     │         （REACTIVE → AnnotationConfigReactiveWebServerApplicationContext；其他 → AnnotationConfigApplicationContext）
     ├─ prepareContext(...)
     ├─ refreshContext(context)             // ★ 刷新容器：初始化默认设置、注入 Bean、启动 Tomcat
     │    └─ ServletWebServerApplicationContext.refresh()
     │        └─ super.refresh()  →  AbstractApplicationContext.refresh()
     │             ├─ invokeBeanFactoryPostProcessors / registerBeanPostProcessors ...
     │             ├─ onRefresh()           // ★ 模板方法，父类做完通用工作，通过动态绑定回到子类
     │             │    └─ ServletWebServerApplicationContext.onRefresh()
     │             │         └─ createWebServer()
     │             │              └─ factory.getWebServer(...)       // TomcatServletWebServerFactory
     │             │                   ├─ Tomcat tomcat = new Tomcat();  // 创建 Tomcat
     │             │                   ├─ 设置 baseDir、Connector、Engine、Context...
     │             │                   └─ new TomcatWebServer(tomcat, ...)
     │             │                        └─ initialize()
     │             │                             ├─ this.tomcat.start();     // ★ 启动 Tomcat
     │             │                             └─ startDaemonAwaitThread(); // 非守护线程阻塞，防止程序直接退出
     │             └─ finishBeanFactoryInitialization(...)  // 实例化剩下的单例 Bean
     ├─ afterRefresh(...)
     ├─ listeners.started(context)
     └─ callRunners(...)                    // 执行 ApplicationRunner / CommandLineRunner
```

要点：

1. **容器类型**由 `webApplicationType` 决定：classpath 有 Servlet 相关类就是 `SERVLET`。
2. Tomcat 是在容器 `refresh()` 的 **`onRefresh()`** 阶段创建并启动的，这是一个**模板方法模式**：`AbstractApplicationContext` 定义流程，`onRefresh()` 留给子类扩展。
3. Tomcat 的所有线程都是守护线程，所以 Spring Boot 专门起了一个**非守护线程** `await`，否则 `main` 结束 JVM 就退出了。

**`@Configuration` + `@Bean` 底层发生了什么**：Debug 可以看到 `@Bean` 返回的对象最终放在容器的单例池 `singletonObjects`（一个 `ConcurrentHashMap`）中，key 是方法名。原理还是 Spring 容器那一套：**IO 扫描文件 + 注解 + 反射 + 集合存储 + 映射**。

### 8.2 手写实现：自己创建 Tomcat 并关联 Spring 容器

**① 启动 Tomcat**（`HspSpringApplication`）

```java
public static void run() {
    Tomcat tomcat = new Tomcat();
    // 指定 application context 和项目目录，让 Tomcat 能把请求交给 Spring web 容器
    tomcat.addWebapp("/hspboot", "项目所在的绝对路径");
    tomcat.setPort(9090);
    tomcat.start();
    System.out.println("======9090====等待请求=====");
    tomcat.getServer().await();     // 阻塞等待请求
}
```

依赖（用自己的 Tomcat 时**必须排除** `spring-boot-starter-tomcat`，否则版本冲突，报 `GenericServlet Not Found`）：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
        </exclusion>
    </exclusions>
</dependency>
<dependency>
    <groupId>org.apache.tomcat.embed</groupId>
    <artifactId>tomcat-embed-core</artifactId>
    <version>8.5.75</version>
</dependency>
<dependency>
    <groupId>org.apache.tomcat</groupId>
    <artifactId>tomcat-jasper</artifactId>   <!-- addWebapp 需要 -->
    <version>8.5.75</version>
</dependency>
```

> 当前 pom 中这几段是注释掉的（运行的是 Spring Boot 版 `MainApp`）；要跑 `HspMainApp` 需要放开。`addWebapp` 中的路径是 Windows 路径 `D:\\...`，在 Mac 上要改成本机的项目绝对路径。

**② 创建 Spring 容器和 DispatcherServlet**（`HspWebApplicationInitializer`）

```java
public class HspWebApplicationInitializer implements WebApplicationInitializer {
    @Override
    public void onStartup(ServletContext servletContext) throws ServletException {   // 由 Tomcat 调用，传入 ServletContext
        // 1. 创建 Spring 容器，按注解方式加载配置类
        AnnotationConfigWebApplicationContext ac = new AnnotationConfigWebApplicationContext();
        ac.register(HspConfig.class);
        ac.refresh();                    // 完成 Bean 的创建和依赖注入

        // 2. 创建前端控制器，并让它持有 Spring 容器 —— 这样才能做映射分发
        DispatcherServlet dispatcherServlet = new DispatcherServlet(ac);
        ServletRegistration.Dynamic registration = servletContext.addServlet("app", dispatcherServlet);
        registration.setLoadOnStartup(1);   // Tomcat 启动时就加载
        registration.addMapping("/");       // 拦截所有请求（注意 / 和 /* 的区别：/* 会连 jsp 也拦截）
    }
}
```

```java
@Configuration
@ComponentScan("com.hspedu.hspspringboot")    // 容器要扫描哪些包，在配置类中指定
public class HspConfig {
    @Bean
    public Monster monster() { return new Monster(); }
}
```

**③ 为什么 Tomcat 启动时会调用 `onStartup`？**

Servlet 3.0 规范的 SPI 机制：`spring-web.jar` 中 `META-INF/services/javax.servlet.ServletContainerInitializer` 声明了 `SpringServletContainerInitializer`，它上面有 `@HandlesTypes(WebApplicationInitializer.class)`。Tomcat 启动时会找到 classpath 中所有 `WebApplicationInitializer` 的实现类，交给它，它再逐个调用 `onStartup(servletContext)`。

**常见启动报错**：`ClassNotFoundException: org.apache.jasper.servlet.JspServlet`（`Servlet [jsp] ... threw load() exception`）。原因是 `addWebapp` 会注册 JSP 支持，解决办法是引入和 Tomcat 同版本的 `tomcat-jasper`（上面 pom 中的 8.5.75）。

启动 `HspMainApp`，访问 `http://localhost:9090/hspboot/hsphi`，返回 `hi,hsp HspHiController`，说明 “Tomcat → DispatcherServlet → Spring 容器中的 Controller” 整条链路打通了。这就是 Spring Boot “内置 Tomcat” 的简化版原理。

---

## 九、用 Spring Initializr 创建项目（`demo`、`demo2`、`demo300.zip`）

- 对比：用 Maven Archetype 生成的项目比较简陋，需要手动配置，但更灵活；Spring Initializr 可以勾选需要的 starter，还会自动生成启动类和单元测试。缺点是对 IDEA 版本有要求，而且要联网。
- 方式：IDEA → New Project → Spring Initializr，或在 https://start.spring.io 填写信息后下载 zip（`demo300.zip` 就是这样下载的）。
- 生成的内容：`pom.xml`（父工程、勾选的 starter、`spring-boot-maven-plugin`）、主程序、测试类、`application.properties`、`static/`、`templates/` 目录，以及 `mvnw`（Maven Wrapper，没装 Maven 也能构建）、`HELP.md`、`.gitignore`。
- 这几个 demo 勾选了 Spring Web + MyBatis Framework，Spring Boot 版本 2.7.2。
- 注意：引入了 `mybatis-spring-boot-starter` 却没有配置数据源时，启动会报 `Failed to configure a DataSource: 'url' attribute is not specified`，需要配置 `spring.datasource.*`（或引入 MySQL 驱动并配置）。
- `spring-boot-maven-plugin` 用来打**可执行 jar**（`mvn package` 后 `java -jar xxx.jar` 直接运行，内含 Tomcat）。
- 生成的 `pom.xml` 报红：通常是 Initializr 选的 Spring Boot 版本本地没有或下载不下来，把父工程版本改成和本地一致的版本，刷新 Maven 即可。

---

## 十、易错点 / 速查

| 问题 | 原因 / 解决 |
| --- | --- |
| Controller 扫描不到，404 | 不在主程序所在包及其子包下；用 `scanBasePackages` 指定 |
| `@ConfigurationProperties` 绑不上值 | 没有 setter；没加 `@Component` 或 `@EnableConfigurationProperties`；前缀写错 |
| `proxyBeanMethods` 看不出区别 | 要通过配置类对象调用 `@Bean` 方法，不是 `ioc.getBean()` |
| `@Import` 的组件按名字拿不到 | 默认 id 是**全类名** |
| `@AllArgsConstructor` 后报错 | 无参构造器没了，加 `@NoArgsConstructor` |
| 静态资源和 Controller 路径冲突 | 先 Controller，后静态资源 |
| 配了 `static-locations` 后原来的图片访问不到 | 它会覆盖默认目录，要把默认目录也写上 |
| 表单 PUT/DELETE 不生效 | 开启 `spring.mvc.hiddenmethod.filter.enabled`；表单 `method="post"`；隐藏域 `_method` |
| `@Controller` 方法返回字符串变成了页面跳转 | 返回数据要加 `@ResponseBody` / 用 `@RestController` |
| 浏览器访问接口返回 xml | 引入了 `jackson-dataformat-xml`，浏览器 Accept 中 xml 优先；用 `?format=json` 或请求头指定 |
| `templates` 下页面直接访问 404 | 只能通过 Controller 转发访问 |
| 拦截器把图片 / css 拦了 | `/**` 也会拦静态资源，要 `excludePathPatterns` |
| 原生 Servlet 不走拦截器 | 精确路径匹配直接交给原生 Servlet，不经过 `DispatcherServlet` |
| `@WebServlet` 等不生效 | 主程序缺 `@ServletComponentScan` |
| 上传文件报大小超限 | `spring.servlet.multipart.max-file-size` / `max-request-size` |
| 异常没进 `500.html` 而进了 `global.html` | `@ControllerAdvice` 优先于默认错误页 |
| 自定义 Druid 后 Hikari 不生效 | 默认数据源 `@ConditionalOnMissingBean(DataSource.class)`，这是预期行为 |
| MySQL 驱动类名 | 5.x：`com.mysql.jdbc.Driver`；8.x：`com.mysql.cj.jdbc.Driver` |
| MyBatis 同时配 `config-location` 和 `configuration` 报错 | 二选一 |
| 返回的日期是时间戳 / 差 8 小时 | `@JsonFormat(pattern = "...", timezone = "GMT+8")` |
| `@SpringBootTest` 找不到配置 | 测试类包名要和主程序同包或在其子包 |
| `th:each` 重复了整个外层标签 | `th:each` 要写在需要重复的那个标签上 |
| `th:text` 把 html 原样显示出来了 | `th:text` 会转义，要渲染 html 用 `th:utext` |
| 自定义 `DataSource` 后 `spring.datasource.hikari.*` 不生效 | 自动配置已退让，要在 `@Bean` 方法上加 `@ConfigurationProperties("spring.datasource.hikari")`（CHAIN 踩过的坑） |
| 过滤器没处理转发过来的请求 | Filter 默认只拦截 REQUEST 类型；拦截器会处理转发 |
| MP 启动找不到 Mapper | Mapper 接口没加 `@Mapper`，主程序也没加 `@MapperScan` |
| 手写 Tomcat 报 `JspServlet` 找不到 | 引入同版本的 `tomcat-jasper` |
| 手写 Tomcat 启动报 `GenericServlet Not Found` | 没排除 `spring-boot-starter-tomcat` |
