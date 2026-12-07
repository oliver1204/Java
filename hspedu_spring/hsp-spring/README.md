# 原生 Spring 容器的协作机制 知识点总结

> 主线：Maven 中使用 Spring → 容器启动流程 → 注解靠**内置后置处理器**生效 → 初始化方法的三种方式和顺序 → **AOP 代理在后置处理器中产生** → 开启 AOP 的两种方式
>
> 基础概念（作用域、生命周期、组件注解、`@Autowired` vs `@Resource`、AOP 通知、切入点表达式等）见 `spring/Spring知识点总结.md`，这里不再重复。

---

## 目录

1. [Maven 项目中使用 Spring](#1-maven-项目中使用-spring)
2. [容器启动的整体流程](#2-容器启动的整体流程)
3. [注解是怎么生效的：内置后置处理器](#3-注解是怎么生效的内置后置处理器)
4. [初始化方法：@PostConstruct 及执行顺序](#4-初始化方法postconstruct-及执行顺序)
5. [AOP 代理是在后置处理器中产生的](#5-aop-代理是在后置处理器中产生的)
6. [后置处理器的注册方式与执行顺序](#6-后置处理器的注册方式与执行顺序)
7. [开启注解 AOP 的两种方式](#7-开启注解-aop-的两种方式)
8. [易错点](#8-易错点)
9. [自测题](#9-自测题)

---

## 1. Maven 项目中使用 Spring

### 1.1 依赖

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
| `spring-context` | 传递引入 `spring-core`、`spring-beans`、`spring-aop`、`spring-expression`，一个依赖就够用 IoC |
| `spring-aspects` | 传递引入 `aspectjweaver`，提供 `@Aspect`、`@Before`、`JoinPoint` 等 AspectJ 注解 |

### 1.2 配置文件要放在 `src/main/resources`

```java
ApplicationContext ioc = new ClassPathXmlApplicationContext("beans.xml");
```

| 项目类型 | 配置文件位置 |
|---|---|
| 普通 Java 项目 | `src` 下 |
| Maven 项目 | `src/main/resources` 下 |

- `ClassPathXmlApplicationContext` 从 **classpath** 找文件，`"beans.xml"` 指的是 classpath 根目录下的路径，不是源码路径。
- Maven 编译时把 `src/main/java` 的 `.class` 和 `src/main/resources` 的资源一起放进 `target/classes`（classpath 根目录）。
- 放在 `src/main/java` 下的 xml **默认不会被复制**，运行时报 `FileNotFoundException: class path resource [beans.xml] cannot be opened`。

---

## 2. 容器启动的整体流程

```xml
<context:component-scan base-package="com.hspedu.spring.component"/>
<context:component-scan base-package="com.hspedu.spring.aop"/>
<aop:aspectj-autoproxy/>
<bean class="com.hspedu.spring.process.MyBeanPostProcessor" id="myBeanPostProcessor"/>
```

`new ClassPathXmlApplicationContext("beans.xml")` 时：

```
1. 解析 beans.xml
2. 扫描指定包，把带组件注解的类封装成 BeanDefinition（此时还没创建对象）
3. 优先创建所有 BeanPostProcessor
     ├─ component-scan 自动注册的内置处理器（处理 @Autowired、@PostConstruct）
     ├─ aop:aspectj-autoproxy 注册的 AOP 代理创建器
     └─ 自定义的 MyBeanPostProcessor
4. 创建所有非懒加载的单例 bean，每个 bean 走一遍生命周期：
     构造 → 依赖注入 → Before → 初始化方法 → After → 放入单例池
5. 容器启动完成；prototype 的 bean 在 getBean 时才创建
```

要点：

- **先登记、后创建**：扫描阶段只生成 `BeanDefinition`，对象在第 4 步才创建。
- **后置处理器一定先于普通 bean 创建**，原因见 2.1。

### 2.1 为什么后置处理器必须先于普通 bean 创建

一句话：后置处理器是在普通 bean **创建的过程中**被调用的。如果某个 bean 创建时处理器还不存在，就没有处理器能处理它，而且以后也没有补救的机会。

**① 调用发生在创建 bean 的过程中**

```
创建 bean（伪代码）
  instance = 反射调用构造器
  依赖注入
  for (处理器 : 当前已有的所有后置处理器)  instance = 处理器.Before(instance)
  初始化方法
  for (处理器 : 当前已有的所有后置处理器)  instance = 处理器.After(instance)
  放入单例池
```

两个循环遍历的是**当时**已有的处理器。如果那时处理器还没创建，循环什么都不做，bean 就以原样进了单例池。

**② 单例只创建一次，错过就补不回来**

单例 bean 只在容器启动时创建一次，之后 `getBean` 都是从单例池里直接取。如果 `smartDog` 先创建、AOP 代理创建器后创建：

- 单例池里存的就是原始的 `SmartDog`，不是代理对象，AOP 不生效；
- 之后再调用 `getBean`，也不会重新走创建流程，没有机会换成代理对象。

**③ 很多核心功能本身就是后置处理器**

| 功能 | 负责的后置处理器 | 如果它比普通 bean 晚创建 |
|---|---|---|
| `@Autowired` 注入 | `AutowiredAnnotationBeanPostProcessor` | 字段是 `null` |
| `@PostConstruct` | `CommonAnnotationBeanPostProcessor` | 初始化方法不执行 |
| AOP | `AnnotationAwareAspectJAutoProxyCreator` | 拿到原对象，切面不生效 |

所以容器启动时的顺序是固定的：

```
扫描并登记所有 BeanDefinition
  → 先找出并创建所有 BeanPostProcessor
  → 再创建普通单例 bean（创建时每个处理器都已就位）
```

**④ 延伸：后置处理器自己依赖普通 bean**

创建后置处理器时，如果它注入了普通 bean，Spring 会把这些 bean 提前创建出来。这时处理器还没有全部就位，所以这些 bean 可能不会被完整处理（比如不会被代理），Spring 会打印日志：

```
Bean 'xxx' ... is not eligible for getting processed by all BeanPostProcessors
```

所以后置处理器里尽量不要注入普通业务 bean。

---

## 3. 注解是怎么生效的：内置后置处理器

```java
@Component
public class UserService {
    @Autowired
    private UserDao userDao;          // 谁来注入？

    @PostConstruct
    public void init() {              // 谁来调用？
        System.out.println("UserService-init()");
    }
}
```

注解本身只是标记，**真正干活的是后置处理器**。`<context:component-scan>` 除了扫描，还会自动注册这几个内置处理器：

| 内置处理器 | 处理的注解 | 生效时机 |
|---|---|---|
| `AutowiredAnnotationBeanPostProcessor` | `@Autowired`、`@Value` | 依赖注入阶段 |
| `CommonAnnotationBeanPostProcessor` | `@Resource`、`@PostConstruct`、`@PreDestroy` | 注入阶段 / Before 阶段 / 销毁阶段 |

> 只写 `<context:annotation-config/>` 也会注册这些处理器，但它不扫描包。`component-scan` 包含了 `annotation-config` 的功能。

这也解释了为什么容器的核心扩展点是 `BeanPostProcessor`：依赖注入、初始化注解、AOP 都是通过它"插"进 bean 的生命周期的。

---

## 4. 初始化方法：@PostConstruct 及执行顺序

### 4.1 三种指定方式

```java
// 方式 1：注解（JSR-250，javax.annotation）
@PostConstruct
public void init() { ... }

// 方式 2：实现 Spring 接口
public class UserService implements InitializingBean {
    public void afterPropertiesSet() { ... }
}
```

```xml
<!-- 方式 3：XML 指定 -->
<bean class="..." init-method="init"/>
```

对应的销毁方法：`@PreDestroy`、`DisposableBean.destroy()`、`destroy-method`。

### 4.2 同时存在时的执行顺序

```
构造器 → 依赖注入
  → postProcessBeforeInitialization（自定义处理器、CommonAnnotationBeanPostProcessor 等）
       └─ @PostConstruct 方法在这里被 CommonAnnotationBeanPostProcessor 调用
  → InitializingBean.afterPropertiesSet()
  → init-method
  → postProcessAfterInitialization
```

结论：**`@PostConstruct` → `afterPropertiesSet()` → `init-method`**。`@PostConstruct` 本质上是在"Before"阶段由一个后置处理器调用的。

---

## 5. AOP 代理是在后置处理器中产生的

### 5.1 用后置处理器观察 bean 的类型

```java
public class MyBeanPostProcessor implements BeanPostProcessor {
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        System.out.println("postProcessBeforeInitialization 被 调 用 " + beanName + " bean= " + bean.getClass());
        return bean;
    }
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        System.out.println("postProcessAfterInitialization 被 调 用 " + beanName + " bean= " + bean.getClass());
        return bean;
    }
}
```

被切面切到的 `smartDog`：

```
postProcessBeforeInitialization 被 调 用 smartDog bean= class com.hspedu.spring.aop.SmartDog
postProcessAfterInitialization  被 调 用 smartDog bean= class com.sun.proxy.$ProxyXX
```

### 5.2 原因

- `<aop:aspectj-autoproxy/>` 注册了 `AnnotationAwareAspectJAutoProxyCreator`，它**本身就是一个 `BeanPostProcessor`**。
- 它在 `postProcessAfterInitialization` 中判断当前 bean 是否被某个切面的切入点匹配：匹配就**返回代理对象**替换原 bean，不匹配就原样返回。
- 它的执行顺序排在 `MyBeanPostProcessor` 前面（见第 6 节），所以 `MyBeanPostProcessor` 的 After 拿到的已经是代理对象。
- 容器单例池里存的是代理对象，所以要按接口取：

```java
SmartAnimalable smartDog = ioc.getBean(SmartAnimalable.class);   // 正确
SmartDog smartDog = ioc.getBean(SmartDog.class);                 // NoSuchBeanDefinitionException
```

### 5.3 为什么放在 After 而不是 Before

- After 时 bean 已经完成**依赖注入和初始化**，代理包装的是一个完整可用的对象。
- 如果在 Before 就换成代理，后面的初始化方法会作用在代理对象上，而 JDK 代理只实现了业务接口，`InitializingBean` 之类的判断会失效。

> 结论：**AOP = 后置处理器 + 动态代理**。手写 Spring 时也是照这个思路，在自己的后置处理器 After 中返回代理对象（见 `hsp-myspring` 笔记）。

---

## 6. 后置处理器的注册方式与执行顺序

### 6.1 两种注册方式（二选一）

```xml
<!-- 方式 1：XML 配置成普通 bean -->
<bean class="com.hspedu.spring.process.MyBeanPostProcessor" id="myBeanPostProcessor"/>
```

```java
// 方式 2：加组件注解，并保证所在包被扫描
@Component
public class MyBeanPostProcessor implements BeanPostProcessor { ... }
```

两种方式都用会注册**两个**处理器，每个 bean 被处理两次。

### 6.2 多个后置处理器的执行顺序

| 优先级 | 处理器类型 |
|---|---|
| 1 | 实现 `PriorityOrdered` 的 |
| 2 | 实现 `Ordered` 的（`getOrder()` 值越小越先） |
| 3 | 都没实现的（按注册顺序），如 `MyBeanPostProcessor` |

AOP 代理创建器实现了 `Ordered`，并且被设置为最高优先级，所以排在普通自定义处理器前面。

---

## 7. 开启注解 AOP 的两种方式

```xml
<!-- 方式 1：XML -->
<aop:aspectj-autoproxy/>
```

```java
// 方式 2：注解，必须加在配置类上
@Configuration
@ComponentScan("com.hspedu.spring.aop")
@EnableAspectJAutoProxy
public class AopConfig { }

ApplicationContext ioc = new AnnotationConfigApplicationContext(AopConfig.class);
```

- 两种方式效果相同，都是注册 `AnnotationAwareAspectJAutoProxyCreator`。
- `@EnableAspectJAutoProxy` 加在一个**普通类**上不会生效：这个类必须是被容器加载的配置类。项目中 `Test` 类只加了这一个注解，没有 `@Configuration`，也没有被注册成 bean，所以只是演示写法。
- 强制使用 CGLIB：`<aop:aspectj-autoproxy proxy-target-class="true"/>` 或 `@EnableAspectJAutoProxy(proxyTargetClass = true)`，这时可以按实现类 `SmartDog.class` 获取。

---

## 8. 易错点

1. Maven 项目的 `beans.xml` 放在 `src/main/java` 下，运行时找不到。
2. 切面类只加 `@Aspect` 不加 `@Component`，切面不进容器，不生效。
3. 有切面类、但没有开启 AOP（缺 `<aop:aspectj-autoproxy/>`），不会生成代理。
4. 后置处理器既在 XML 注册又加 `@Component` 并被扫描，会被注册两次。
5. 后置处理器的方法返回 `null`：Spring 5.3 会沿用原 bean，但规范写法是 `return bean`。
6. `@PostConstruct` 属于 `javax.annotation`：JDK 8 自带；JDK 11 起被移除，需要加 `javax.annotation:javax.annotation-api` 依赖。
7. `@EnableAspectJAutoProxy` 必须加在配置类上才生效。

---

## 9. 自测题

1. Maven 项目中 `ClassPathXmlApplicationContext("beans.xml")` 是到哪个目录找文件的？
2. 为什么后置处理器必须先于普通 bean 创建？
3. `@Autowired` 和 `@PostConstruct` 分别由哪个内置后置处理器处理？是谁把它们注册进容器的？
4. `@PostConstruct`、`afterPropertiesSet()`、`init-method` 同时存在时的执行顺序？
5. 为什么自定义后置处理器的 After 中，`smartDog` 的类型已经是 `$ProxyXX`？
6. AOP 代理为什么在 After 而不是 Before 中创建？
7. 多个后置处理器的执行顺序由什么决定？
8. `@EnableAspectJAutoProxy` 要怎么用才能生效？怎样强制使用 CGLIB 代理？
