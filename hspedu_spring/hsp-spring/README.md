# 原生 Spring 容器的协作机制 知识点总结

> 主线：Maven 中使用 Spring → 容器创建、初始化与获取 bean → 注解靠**内置后置处理器**生效 → 初始化方法的三种方式和顺序 → **AOP 代理在后置处理器中产生** → 开启 AOP 的两种方式
>
> 基础概念（作用域、生命周期、组件注解、`@Autowired` vs `@Resource`、AOP 通知、切入点表达式等）见 `spring/Spring知识点总结.md`，这里不再重复。

---

## 目录

1. [Maven 项目中使用 Spring](#1-maven-项目中使用-spring)
2. [容器创建、初始化与获取 bean 的过程](#2-容器创建初始化与获取-bean-的过程)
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

## 2. 容器创建、初始化与获取 bean 的过程

```xml
<context:component-scan base-package="com.hspedu.spring.component"/>
<context:component-scan base-package="com.hspedu.spring.aop"/>
<aop:aspectj-autoproxy/>
<bean class="com.hspedu.spring.process.MyBeanPostProcessor" id="myBeanPostProcessor"/>
```

### 2.1 总览

![img_1.png](img_1.png)

`new ClassPathXmlApplicationContext("beans.xml")` 到 `getBean` 拿到对象，分三步：

1. **登记**：读配置，把每个 bean 的信息记成 `BeanDefinition`，这时还不创建对象。
2. **初始化容器**：先创建后置处理器，再把所有非懒加载的单例 bean 创建好，放进单例池。
3. **获取**：`getBean` 时，单例直接从池里取，多例每次新建。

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

下面按 Spring 5.3 的源码方法名展开。

### 2.2 容器创建：`refresh()` 方法

构造器的主要工作是记下配置文件路径，然后调用 `refresh()`。整个启动过程都在这个方法里：

```
refresh()
 ├─ 1. prepareRefresh()                     准备：记录启动时间，初始化环境变量
 ├─ 2. obtainFreshBeanFactory()             创建 DefaultListableBeanFactory，解析 beans.xml
 │       └─ loadBeanDefinitions()           <bean> 和 component-scan 扫描到的类
 │                                           → 封装成 BeanDefinition → 放入 beanDefinitionMap
 ├─ 3. prepareBeanFactory()                 注册一些内置组件（类加载器、环境对象等）
 ├─ 4. invokeBeanFactoryPostProcessors()    执行 BeanFactoryPostProcessor：修改 BeanDefinition
 │                                           例：把 ${jdbc.url} 替换成属性文件里的值
 ├─ 5. registerBeanPostProcessors()         创建并排序所有 BeanPostProcessor  ← 先于普通 bean
 ├─ 6. initMessageSource()                  国际化
 ├─ 7. initApplicationEventMulticaster()    事件广播器
 ├─ 8. onRefresh()                          留给子类扩展（Spring Boot 在这里启动 Tomcat）
 ├─ 9. registerListeners()                  注册监听器
 ├─ 10. finishBeanFactoryInitialization()   创建所有非懒加载的单例 bean  ← 重点
 │        └─ preInstantiateSingletons()     遍历 beanDefinitionNames，逐个 getBean(name)
 └─ 11. finishRefresh()                     发布 ContextRefreshedEvent，容器启动完成
```

两种后置处理器容易混淆：

| | `BeanFactoryPostProcessor` | `BeanPostProcessor` |
|---|---|---|
| 处理对象 | `BeanDefinition`（还没有对象） | bean 实例 |
| 执行时机 | 第 4 步，所有 bean 创建之前 | 每个 bean 初始化前后 |
| 典型用途 | 解析 `${}` 占位符；处理 `@Configuration` / `@ComponentScan` | `@Autowired`、`@PostConstruct`、AOP |

注意第 10 步：容器预创建单例时，调用的也是 `getBean`。所以**创建和获取走的是同一套流程**。

### 2.3 获取 bean：`getBean()` → `doGetBean()`

```
getBean(name)
 └─ doGetBean(name)
     ├─ 1. 处理名字：去掉 FactoryBean 的 "&" 前缀，把别名转成真实名字
     ├─ 2. getSingleton(beanName)：查单例缓存（三级缓存）
     │       singletonObjects       一级：完整的单例 bean（单例池）
     │       earlySingletonObjects  二级：提前暴露的半成品 bean
     │       singletonFactories     三级：生成半成品 bean 的工厂
     │     找到了 → 如果是 FactoryBean，就调用 getObject() → 返回
     │
     ├─ 3. 没找到，准备创建：
     │     ├─ 多例正在创建中又被请求 → 多例之间的循环依赖，直接抛异常
     │     ├─ 合并父子 BeanDefinition（处理 parent 继承）
     │     └─ 先创建 depends-on 指定的 bean
     │
     ├─ 4. 按作用域创建：
     │     ├─ singleton → getSingleton(beanName, () -> createBean(...))
     │     │               创建完放入 singletonObjects，以后直接取
     │     ├─ prototype → 每次直接 createBean(...)，不缓存
     │     └─ 其他作用域（request / session）→ 由对应的 Scope 对象管理
     │
     └─ 5. 指定了类型时，检查并转换类型后返回
```

`getBean(Class)` 按类型获取时，会先根据类型找出所有匹配的 beanName：

- 正好 1 个：按名字走上面的流程；
- 有多个：抛 `NoUniqueBeanDefinitionException`，除非其中一个标了 `@Primary`；
- 一个都没有：抛 `NoSuchBeanDefinitionException`。

### 2.4 创建一个 bean：`createBean()` → `doCreateBean()`

这就是 Bean 生命周期在源码中的样子：

```
createBean()
 ├─ resolveBeforeInstantiation()        InstantiationAwareBeanPostProcessor 可以直接返回一个对象，跳过后面的步骤（很少用）
 └─ doCreateBean()
     ├─ 1. 实例化  createBeanInstance()          反射调用构造器 / 工厂方法
     ├─ 2. 收集注入点                             AutowiredAnnotationBeanPostProcessor 找出 @Autowired 字段和方法
     ├─ 3. 提前暴露  addSingletonFactory()         把半成品放进三级缓存，用于解决单例循环依赖
     ├─ 4. 属性填充  populateBean()               setter 注入、autowire、@Autowired / @Resource 注入
     ├─ 5. 初始化  initializeBean()
     │     ├─ a. Aware 回调                      BeanNameAware、BeanFactoryAware ...
     │     ├─ b. BeanPostProcessor Before        ApplicationContextAware、@PostConstruct 在这里执行
     │     ├─ c. 初始化方法                      afterPropertiesSet() → init-method
     │     └─ d. BeanPostProcessor After         AOP 在这里返回代理对象
     └─ 6. 注册销毁回调                          有销毁方法的 bean 登记下来，容器关闭时调用
```

最终放进单例池的是第 5d 步的返回值，所以被 AOP 切到的 bean，池里存的是代理对象（见第 5 节）。

### 2.5 容器关闭

```java
((ConfigurableApplicationContext) ioc).close();
```

- 单例 bean 按顺序执行销毁方法：`@PreDestroy` → `DisposableBean.destroy()` → `destroy-method`。
- **多例 bean 不会被容器销毁**：容器只负责创建，不保存它的引用。

### 2.6 为什么后置处理器必须先于普通 bean 创建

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

![img.png](img.png)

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
2. `refresh()` 中哪一步创建后置处理器、哪一步创建普通单例 bean？为什么后置处理器必须先于普通 bean 创建？
3. `BeanFactoryPostProcessor` 和 `BeanPostProcessor` 有什么区别？
4. `getBean` 时单例和多例的处理有什么不同？三级缓存分别存什么？
5. 写出 `doCreateBean` 的主要步骤，AOP 代理在哪一步产生？
6. `@Autowired` 和 `@PostConstruct` 分别由哪个内置后置处理器处理？是谁把它们注册进容器的？
7. `@PostConstruct`、`afterPropertiesSet()`、`init-method` 同时存在时的执行顺序？
8. 为什么自定义后置处理器的 After 中，`smartDog` 的类型已经是 `$ProxyXX`？
9. AOP 代理为什么在 After 而不是 Before 中创建？
10. 多个后置处理器的执行顺序由什么决定？
11. `@EnableAspectJAutoProxy` 要怎么用才能生效？怎样强制使用 CGLIB 代理？
