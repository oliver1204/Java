# hsp-spring 模块 知识点总结

> 定位：用**原生 Spring 5.3.8 + Maven** 搭一个最小示例，把组件扫描、作用域、依赖注入、初始化方法、后置处理器、注解 AOP 放在**同一个容器里一起跑**，观察它们的协作效果。
>
> 本笔记只记录本模块特有的内容。各知识点的概念讲解见 `spring/Spring知识点总结.md`：
>
> | 知识点 | 章节 |
> |---|---|
> | 作用域 `@Scope` | 4.3 |
> | Bean 生命周期 | 4.4 |
> | 后置处理器 `BeanPostProcessor` | 4.5 |
> | 组件注解、组件扫描 | 6.1、6.2 |
> | `@Autowired` vs `@Resource` | 6.3 |
> | JDK 动态代理 | 8 |
> | AOP 通知、切入点表达式、`@Pointcut`、`JoinPoint`、按接口获取代理对象 | 9 |

---

## 目录

1. [项目结构](#1-项目结构)
2. [Maven 依赖](#2-maven-依赖)
3. [beans.xml：Maven 项目的配置文件位置](#3-beansxmlmaven-项目的配置文件位置)
4. [本模块的组件](#4-本模块的组件)
5. [AppMain 与容器启动流程](#5-appmain-与容器启动流程)
6. [运行时值得观察的现象](#6-运行时值得观察的现象)
7. [易错点](#7-易错点)
8. [自测题](#8-自测题)

---

## 1. 项目结构

```
hsp-spring
├── pom.xml                                   // spring-context + spring-aspects
└── src/main
    ├── java/com/hspedu/spring
    │   ├── AppMain.java                      // 测试入口
    │   ├── component                         // IoC + 依赖注入
    │   │   ├── UserAction.java               // 相当于 Controller
    │   │   ├── UserService.java              // @Autowired UserDao + @PostConstruct
    │   │   └── UserDao.java
    │   ├── process
    │   │   └── MyBeanPostProcessor.java      // 自定义后置处理器
    │   └── aop
    │       ├── SmartAnimalable.java          // 接口
    │       ├── SmartDog.java                 // 目标对象
    │       ├── SmartAnimalAspect.java        // 切面类（前置 / 返回 / 异常 / 最终通知）
    │       └── Test.java                     // 演示 @EnableAspectJAutoProxy
    └── resources
        └── beans.xml                         // 容器配置
```

---

## 2. Maven 依赖

和 `spring` 模块手动导 jar 包不同，这里用 Maven 管理依赖：

```xml
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-context</artifactId>   <!-- Spring 基本包 -->
    <version>5.3.8</version>
</dependency>
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-aspects</artifactId>   <!-- 切面编程需要的包 -->
    <version>5.3.8</version>
</dependency>
```

| 依赖 | 传递引入 / 提供的能力 |
|---|---|
| `spring-context` | 传递引入 `spring-core`、`spring-beans`、`spring-aop`、`spring-expression` |
| `spring-aspects` | 传递引入 `aspectjweaver`，提供 `@Aspect`、`@Before`、`JoinPoint` 等 |

---

## 3. beans.xml：Maven 项目的配置文件位置

```xml
<context:component-scan base-package="com.hspedu.spring.component"/>
<context:component-scan base-package="com.hspedu.spring.aop"/>

<!-- 启用基于注解方式的 AOP -->
<aop:aspectj-autoproxy/>

<!-- 配置后置处理器 -->
<bean class="com.hspedu.spring.process.MyBeanPostProcessor" id="myBeanPostProcessor"/>
```

| 项目类型 | `beans.xml` 位置 |
|---|---|
| 普通 Java 项目（`spring` 模块） | `src` 下 |
| Maven 项目（本模块） | `src/main/resources` 下 |

原因：`new ClassPathXmlApplicationContext("beans.xml")` 是从 **classpath** 找文件，而不是从源码目录找。Maven 编译时只会把 `src/main/resources` 下的资源复制到 `target/classes`（classpath 根目录）；放在 `src/main/java` 下的 xml 默认不会被复制，运行时就找不到。

这三项配置在容器里各自注册了什么：

| 配置 | 额外注册的东西 |
|---|---|
| `<context:component-scan>` | 除了扫描到的 bean，还会注册处理 `@Autowired`、`@PostConstruct` 的内置后置处理器 |
| `<aop:aspectj-autoproxy/>` | `AnnotationAwareAspectJAutoProxyCreator`，它本质也是一个 `BeanPostProcessor` |
| `<bean class="...MyBeanPostProcessor">` | 自定义后置处理器，对所有 bean 生效 |

---

## 4. 本模块的组件

| 类 | 注解 | 演示什么 |
|---|---|---|
| `UserAction` | `@Component`，`@Scope("prototype")` 被注释 | 默认单例；打开注释后两次 getBean 得到不同对象 |
| `UserDao` | `@Component` | 被注入的对象，`hi()` 打印 `UserDao-hi()---` |
| `UserService` | `@Component`，字段 `@Autowired UserDao`，方法 `@PostConstruct init()` | 依赖注入 + 初始化方法 |
| `MyBeanPostProcessor` | 无（`@Component` 被注释，改在 XML 注册） | Before / After 打印 beanName 和 bean 的运行类型 |
| `SmartDog` | `@Component`，实现 `SmartAnimalable` | AOP 目标对象 |
| `SmartAnimalAspect` | `@Component` + `@Aspect` | 对 `getSum` 配置前置、返回、异常、最终四种通知 |
| `Test` | `@EnableAspectJAutoProxy` | 只是演示注解写法，并不生效（见易错点） |

---

## 5. AppMain 与容器启动流程

```java
ApplicationContext ioc = new ClassPathXmlApplicationContext("beans.xml");

UserAction userAction  = (UserAction) ioc.getBean("userAction");
UserAction userAction2 = (UserAction) ioc.getBean("userAction");   // 验证单例 / 多例

UserService userService = (UserService) ioc.getBean("userService");
userService.m1();                                                  // 验证依赖注入

SmartAnimalable smartDog = ioc.getBean(SmartAnimalable.class);    // 按接口取代理对象
smartDog.getSum(10, 2);                                            // 验证 AOP
```

容器启动时发生了什么：

```
ClassPathXmlApplicationContext("beans.xml")
  ├─ 解析 beans.xml
  ├─ component-scan：扫描两个包，把带组件注解的类注册成 BeanDefinition
  ├─ 优先创建所有后置处理器（内置的 + AOP 代理创建器 + MyBeanPostProcessor）
  └─ 创建所有单例 bean，每个 bean 走一遍：
        构造 → 注入 → Before → 初始化 → After（smartDog 在这里变成代理）→ 放入单例池
```

预期输出要点：

- 每个 bean 都打印一对 `postProcessBeforeInitialization / postProcessAfterInitialization`；
- `userService` 的 Before 和 After 之间打印 `UserService-init()`；
- `userAction` 和 `userAction2` 是同一个对象；
- `userService.m1()` 打印 `UserDao-hi()---`；
- `getSum(10, 2)` 依次打印前置通知 → `SmartDog-getSum-res=12.0` → 返回通知 → 最终通知。

---

## 6. 运行时值得观察的现象

1. **同一个 bean 在 Before 和 After 中类型不同**
   `smartDog` 在 `postProcessBeforeInitialization` 中打印的是 `SmartDog`，在 `postProcessAfterInitialization` 中打印的是 `com.sun.proxy.$ProxyXX`。
   原因：AOP 代理创建器也是后置处理器，并且排在 `MyBeanPostProcessor` 前面执行，所以 `MyBeanPostProcessor` 的 After 拿到的已经是代理对象。
   这说明 **AOP 就是在后置处理器的 After 阶段，把 bean 替换成了代理对象**，这也是 `hsp-myspring` 手写 AOP 的依据。

2. **切面类自己也会经过后置处理器**
   `smartAnimalAspect` 也是 bean，同样会打印 Before / After，但它不会被代理。

---

## 7. 易错点

1. **`beans.xml` 放错位置**：放在 `src/main/java` 下会报 `FileNotFoundException ... class path resource [beans.xml]`。
2. **后置处理器重复注册**：XML 配了 `<bean>`，又在类上加 `@Component`（并且 `process` 包被扫描）时，会注册两个后置处理器，每个 bean 被处理两次。本模块只在 XML 中注册，所以 `@Component` 是注释掉的。目前 `process` 包不在扫描范围内，就算打开 `@Component` 也不会生效。
3. **`@EnableAspectJAutoProxy` 加在普通类上不起作用**：`Test` 没有 `@Configuration`，也没有被注册成 bean，这个注解只是演示写法。本模块真正开启 AOP 的是 XML 中的 `<aop:aspectj-autoproxy/>`。
4. **`@PostConstruct` 与 JDK 版本**：`javax.annotation.PostConstruct` 在 JDK 8 自带；JDK 11 起被移除，需要在 pom 中加 `javax.annotation:javax.annotation-api` 依赖，否则编译不通过。
5. **同一个切入点表达式写了 4 次**：可以用 `@Pointcut` 抽出来复用。

---

## 8. 自测题

1. Maven 项目中 `beans.xml` 为什么要放在 `src/main/resources`？
2. `<context:component-scan>` 和 `<aop:aspectj-autoproxy/>` 除了表面功能，还向容器注册了什么？
3. 为什么 `MyBeanPostProcessor` 的 After 打印出的 `smartDog` 类型是 `$ProxyXX`？
4. 如果把 `MyBeanPostProcessor` 上的 `@Component` 打开，同时把 `com.hspedu.spring.process` 加入扫描，会发生什么？
5. `Test` 类上的 `@EnableAspectJAutoProxy` 为什么不生效？要怎么改才生效？
6. `getSum(10, 2)` 正常执行时，四种通知的打印顺序是什么？
