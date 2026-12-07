# 手写 Spring 底层机制 知识点总结

> 主线：容器创建、初始化与获取 bean 的过程（原生 Spring 对照）→ 扫描包 → BeanDefinition → 单例池 / 多例 → 依赖注入 `@Autowired` → 初始化 `InitializingBean` → 后置处理器 `BeanPostProcessor` → 在后置处理器里返回代理对象实现 AOP
>
> 本笔记讲手写实现，以及与之对应的原生 Spring 容器源码流程。Spring 的通用概念（生命周期、后置处理器、动态代理、AOP 通知等）见 `spring/Spring知识点总结.md`。

---

## 目录

1. [Spring 容器创建、初始化与获取 bean 的过程](#1-spring-容器创建初始化与获取-bean-的过程)
2. [自定义注解：用注解 + 反射代替 XML](#2-自定义注解用注解--反射代替-xml)
3. [BeanDefinition：先登记 bean 信息，再创建对象](#3-beandefinition先登记-bean-信息再创建对象)
4. [单例池与作用域的实现](#4-单例池与作用域的实现)
5. [依赖注入的实现：反射给字段赋值](#5-依赖注入的实现反射给字段赋值)
6. [初始化方法的实现：接口编程](#6-初始化方法的实现接口编程)
7. [后置处理器的实现：用返回值替换 bean](#7-后置处理器的实现用返回值替换-bean)
8. [AOP 的实现：后置处理器 + 动态代理](#8-aop-的实现后置处理器--动态代理)
9. [手写版与原生 Spring 的差异](#9-手写版与原生-spring-的差异)
10. [易错点 & 可改进的地方](#10-易错点--可改进的地方)
11. [自测题](#11-自测题)

---

## 1. Spring 容器创建、初始化与获取 bean 的过程

### 1.1 总览

![img_1.png](img_1.png)

不管是原生 Spring 还是手写版，从创建容器到 `getBean` 拿到对象，都分三步：

1. **登记**：读配置 / 扫描包，把每个 bean 的信息记成 `BeanDefinition`，这时还不创建对象。
2. **初始化容器**：先创建后置处理器，再把所有（非懒加载的）单例 bean 创建好，放进单例池。
3. **获取**：`getBean` 时，单例直接从池里取，多例每次新建。

**容器预创建单例时调用的也是 `getBean` / `createBean`**，所以"创建"和"获取"走的是同一套流程。

### 1.2 手写版的实现流程
```
new HspSpringApplicationContext(HspSpringConfig.class)
│
├─ ① beanDefinitionsByScan(configClass)            // 扫描
│     ├─ 读 @ComponentScan 的 value → 要扫描的包
│     ├─ 包名 . → /，classLoader.getResource(path) 得到目录
│     ├─ 遍历 .class 文件 → 拼全类名 → loadClass
│     ├─ 有 @Component？
│     │    ├─ 是 BeanPostProcessor 实现类 → newInstance 放入 beanPostProcessorList（continue）
│     │    └─ 普通 bean → beanName + BeanDefinition(clazz, scope) 放入 beanDefinitionMap
│     └─ 没有 → 跳过
│
└─ ② 遍历 beanDefinitionMap
      └─ scope == singleton → createBean() → 放入 singletonObjects

createBean(beanName, beanDefinition)               // 一个 bean 的"生命周期"
  1. 反射创建实例         clazz.getDeclaredConstructor().newInstance()
  2. 依赖注入            遍历字段，@Autowired → getBean(字段名) → field.set()
  3. 后置处理器 Before    postProcessBeforeInitialization(instance, beanName)
  4. 初始化方法           instance instanceof InitializingBean → afterPropertiesSet()
  5. 后置处理器 After     postProcessAfterInitialization(instance, beanName)  ← AOP 在这里换成代理对象
  6. 返回 instance（可能已经是代理对象）

getBean(name)
  ├─ beanDefinitionMap 中不存在 → 抛 NullPointerException("没有该bean")
  ├─ singleton → singletonObjects.get(name)
  └─ prototype → createBean(name, beanDefinition)   // 每次都新建
```

容器里的三个核心集合：

| 属性 | 类型 | 存什么 |
|---|---|---|
| `beanDefinitionMap` | `ConcurrentHashMap<String, BeanDefinition>` | 所有 bean 的"图纸"（Class + scope） |
| `singletonObjects` | `ConcurrentHashMap<String, Object>` | 单例池，存创建好的单例对象 |
| `beanPostProcessorList` | `List<BeanPostProcessor>` | 所有后置处理器 |

### 1.3 原生 Spring 的容器创建：`refresh()` 方法
以 `new ClassPathXmlApplicationContext("beans.xml")` 为例（Spring 5.3 源码方法名）。构造器的主要工作是记下配置文件路径，然后调用 `refresh()`。整个启动过程都在这个方法里：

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

### 1.4 原生 Spring 的获取 bean：`getBean()` → `doGetBean()`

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

### 1.5 原生 Spring 的创建 bean：`createBean()` → `doCreateBean()`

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

最终放进单例池的是第 5d 步的返回值，所以被 AOP 切到的 bean，池里存的是代理对象。

### 1.6 容器关闭

```java
((ConfigurableApplicationContext) ioc).close();
```

- 单例 bean 按顺序执行销毁方法：`@PreDestroy` → `DisposableBean.destroy()` → `destroy-method`。
- **多例 bean 不会被容器销毁**：容器只负责创建，不保存它的引用。

### 1.7 手写版与原生 Spring 的流程对应

| 原生 Spring | 手写版 |
|---|---|
| `loadBeanDefinitions` → `beanDefinitionMap` | `beanDefinitionsByScan` → `beanDefinitionMap` |
| `registerBeanPostProcessors` | 扫描时直接放进 `beanPostProcessorList` |
| `preInstantiateSingletons` | 构造器里遍历 `beanDefinitionMap`，创建单例 |
| `doGetBean`：先查三级缓存，没有就创建 | `getBean`：单例从 `singletonObjects` 取，多例调用 `createBean` |
| `doCreateBean`：实例化 → 填充 → Aware → Before → 初始化 → After | `createBean`：实例化 → `@Autowired` → Before → `afterPropertiesSet` → After |

两者的具体差异见第 9 节。

---

## 2. 自定义注解：用注解 + 反射代替 XML

所有注解都要 `@Retention(RetentionPolicy.RUNTIME)`，否则运行时反射读不到。

| 注解 | `@Target` | 属性 | 作用 |
|---|---|---|---|
| `@ComponentScan` | `TYPE` | `value` = 要扫描的包 | 标在配置类上 |
| `@Component` | `TYPE` | `value` = beanName（可省略） | 标记是 Spring bean |
| `@Scope` | `TYPE` | `value` = `singleton` / `prototype` | 作用域，不写默认单例 |
| `@Autowired` | `METHOD, FIELD` | （`required` 留作练习） | 依赖注入 |
| `@Aspect` | `TYPE` | `value` | 标记切面类 |
| `@Before` / `@After` / `@AfterReturning` | `METHOD` | `value` = 切入点表达式 | 通知类型 |

配置类相当于原生的 `beans.xml`：

```java
@ComponentScan(value = "com.hspedu.spring.component")
public class HspSpringConfig { }
```

---

## 3. BeanDefinition：先登记 bean 信息，再创建对象

### 3.1 为什么要有 BeanDefinition

扫描时**不直接创建对象**，而是先把 bean 的信息记下来。因为：

- prototype 的 bean 每次 `getBean` 都要重新创建，需要保存 `Class` 才能反复反射；
- 后续可以扩展更多信息（懒加载、初始化方法名……），原生 Spring 的 `BeanDefinition` 字段很多。

```java
public class BeanDefinition {
    private String scope;   // singleton / prototype
    private Class clazz;    // 反射创建对象用
}
```

### 3.2 扫描步骤

读 `@ComponentScan` → 包名 `.` 换 `/` → `classLoader.getResource` 得到目录 → 遍历 `.class` 拼全类名 → `loadClass` 判断 `@Component`，以及 beanName 的默认规则（类名首字母小写），都和 `spring` 模块的注解版容器相同，见 `spring/Spring知识点总结.md` 7.2 节。

本模块的不同之处：扫描到 bean 后**不直接创建对象**，而是读取 `@Scope`（没有就默认 `singleton`），封装成 `BeanDefinition` 放入 `beanDefinitionMap`。

```java
BeanDefinition beanDefinition = new BeanDefinition();
beanDefinition.setClazz(clazz);
if (clazz.isAnnotationPresent(Scope.class)) {
    beanDefinition.setScope(clazz.getDeclaredAnnotation(Scope.class).value());
} else {
    beanDefinition.setScope("singleton");
}
beanDefinitionMap.put(beanName, beanDefinition);
```

### 3.3 后置处理器在扫描时就单独处理

```java
if (BeanPostProcessor.class.isAssignableFrom(clazz)) {
    beanPostProcessorList.add((BeanPostProcessor) clazz.newInstance());
    continue;   // 不放入 beanDefinitionMap
}
```

- `clazz` 是**类对象**不是实例，不能用 `instanceof`，要用 `A.class.isAssignableFrom(B.class)`（B 是不是 A 或 A 的子类 / 实现类）。

---

## 4. 单例池与作用域的实现

| scope | 什么时候创建 | `getBean` 行为 | 结果 |
|---|---|---|---|
| `singleton`（默认） | 容器构造器里**提前创建**，放进 `singletonObjects` | 直接从单例池取 | 多次 getBean 是同一个对象 |
| `prototype` | 容器启动时**不创建** | 每次调用 `createBean` | 每次都是新对象 |

验证方法（`AppMain` 中被注释掉的那段）：对 `monsterService`（prototype）和 `monsterDao`（singleton）各 `getBean` 两次，打印对象地址比较。

---

## 5. 依赖注入的实现：反射给字段赋值

```java
for (Field declaredField : clazz.getDeclaredFields()) {
    if (declaredField.isAnnotationPresent(Autowired.class)) {
        String name = declaredField.getName();       // 按【字段名】作为 beanName
        Object bean = getBean(name);                 // 从容器拿要组装的对象
        declaredField.setAccessible(true);           // private 字段需要暴破
        declaredField.set(instance, bean);
    }
}
```

- 手写版只**按名字装配**（字段名 = beanName）。
- `required` 属性可扩展：取 `declaredField.getAnnotation(Autowired.class).required()`，为 true 且找不到时抛异常。

---

## 6. 初始化方法的实现：接口编程

```java
public interface InitializingBean {
    void afterPropertiesSet() throws Exception;   // 在属性注入（setter）完成之后调用
}

// createBean 中
if (instance instanceof InitializingBean) {
    ((InitializingBean) instance).afterPropertiesSet();
}
```

- 这里用的是**接口编程**：容器不关心具体类，只看它是否实现了约定接口。

### 6.1 什么是接口编程

**调用方只依赖接口，不依赖具体的实现类**：只知道"你能做什么"（接口里的方法），不关心"你是谁"（具体是哪个类）。

手写 Spring 里有三处典型的接口编程：

**① `InitializingBean`：容器不认识你的类，只认接口**

- 容器写好时，`MonsterService`、`MonsterDao`、`Car` 甚至可能还不存在，但容器照样能调用它们的初始化方法。
- 想让一个类有初始化方法，只要 `implements InitializingBean`，**容器代码一行都不用改**。
- 反例：如果不用接口，容器就只能这样写：

```java
if (instance instanceof MonsterService) ((MonsterService) instance).init();
else if (instance instanceof Car)       ((Car) instance).init();
// 每加一个类，就要改一次容器代码
```

**② `BeanPostProcessor`：容器只管调用，不管具体做什么**

```java
private List<BeanPostProcessor> beanPostProcessorList = new ArrayList<>();

for (BeanPostProcessor p : beanPostProcessorList) {
    instance = p.postProcessAfterInitialization(instance, beanName);
}
```

- 列表里放的可能是 `HspBeanPostProcessor`，也可能是以后写的日志处理器、权限处理器。容器只知道它们都是 `BeanPostProcessor`。
- 加一个新的处理器，只要写一个实现类并加上 `@Component`，容器代码不用改。
- 这就是"对扩展开放，对修改关闭"（开闭原则）。

**③ `SmartAnimalable`：JDK 代理必须依赖接口**

```java
Proxy.newProxyInstance(loader, bean.getClass().getInterfaces(), handler);
```

- JDK 生成的代理类只实现了 `SmartAnimalable` 接口，和 `SmartDog` 是"兄弟"关系，不是父子关系。
- 所以使用方必须面向接口：

```java
SmartAnimalable smartDog = (SmartAnimalable) ioc.getBean("smartDog");   // 正确
SmartDog smartDog = (SmartDog) ioc.getBean("smartDog");                 // ClassCastException
```

- 使用方面向接口编程，容器才能在背后**悄悄把真实对象换成代理对象**，使用方的代码不用改。这正是 AOP 能做到"无侵入"的前提。

### 6.2 小结

| | 面向实现类 | 面向接口 |
|---|---|---|
| 调用方依赖 | 具体的类 | 接口 |
| 新增一个实现 | 要改调用方代码 | 调用方不用改 |
| 能否替换成代理 / 其他实现 | 不能 | 能 |
| 项目中的例子 | — | `InitializingBean`、`BeanPostProcessor`、`SmartAnimalable` |

- **接口是调用方和实现方之间的约定**。容器（调用方）按约定调用，业务类（实现方）按约定实现，双方可以独立变化。
- 判断对象时用 `instance instanceof 接口`，判断 `Class` 时用 `接口.class.isAssignableFrom(clazz)`：问的都是"你有没有遵守这个约定"。

---

## 7. 后置处理器的实现：用返回值替换 bean

### 7.1 接口

```java
public interface BeanPostProcessor {
    default Object postProcessBeforeInitialization(Object bean, String beanName) { return bean; }
    default Object postProcessAfterInitialization(Object bean, String beanName)  { return bean; }
}
```

- 用 `default` 方法，实现类可以只重写需要的那一个。

### 7.2 在 createBean 中的调用位置

```
反射创建 → 依赖注入 → 【Before】 → 初始化方法 → 【After】 → 返回
```

```java
for (BeanPostProcessor p : beanPostProcessorList) {
    Object current = p.postProcessBeforeInitialization(instance, beanName);
    if (current != null) instance = current;   // 处理器返回 null 时保留原对象
}
```

要点：

- 返回值会**替换**原来的 instance —— 这就是"可以对 bean 进行包装"的入口，AOP 正是利用这一点。
- 多个后置处理器按 list 顺序**链式**处理，上一个的返回值是下一个的输入。
- 返回 `null` 时沿用原对象。
- 可以在处理器里按类型做定制处理：`if (bean instanceof Car) { ... }`。

### 7.3 bean 没有初始化方法，后置处理器还会调用吗？

**会**。后置处理器不是"挂"在初始化方法上的，而是写在 `createBean` 流程中的**固定位置**：

```java
// 1. Before：无条件执行，对每个 bean 都调用
for (BeanPostProcessor p : beanPostProcessorList) {
    Object current = p.postProcessBeforeInitialization(instance, beanName);
    if (current != null) instance = current;
}

// 2. 初始化方法：有条件执行，只有实现了 InitializingBean 才调用
if (instance instanceof InitializingBean) {
    ((InitializingBean) instance).afterPropertiesSet();
}

// 3. After：无条件执行，对每个 bean 都调用
for (BeanPostProcessor p : beanPostProcessorList) {
    Object current = p.postProcessAfterInitialization(instance, beanName);
    if (current != null) instance = current;
}
```

- 只有第 2 步有 `if` 判断；第 1、3 步对每个 bean 都执行。
- bean 没有初始化方法时，第 2 步被跳过，Before 和 After **紧挨着**执行。
- "初始化前 / 后"指的是**流程中的位置**，不是"在初始化方法的前后各插一刀"。初始化这一步就算是空的，前后两个位置也还在。
- 初始化方法不一定叫 `init`：`MonsterService`、`MonsterDao`、`Car` 的初始化方法是 `afterPropertiesSet()`（实现了 `InitializingBean`）。
- 例子：`SmartDog` 没有初始化方法，但它的 AOP 代理正是在 After 中生成的。如果"没有初始化方法就不调用后置处理器"，`SmartDog` 就拿不到代理了。
- 原生 Spring 也一样：`initializeBean()` 中依次是 Before（无条件）→ `invokeInitMethods()`（没有初始化方法就什么都不做）→ After（无条件）。

---

## 8. AOP 的实现：后置处理器 + 动态代理

### 8.1 核心思想

> **AOP = 后置处理器 + 动态代理**。在 `postProcessAfterInitialization` 中，如果 bean 需要被增强，就返回它的 **JDK 动态代理对象**；容器放进单例池的就是代理对象，用户 `getBean` 拿到的也是代理对象。

### 8.2 当前实现（"先死后活"版）

```java
@Override
public Object postProcessAfterInitialization(Object bean, String beanName) {
    if ("smartDog".equals(beanName)) {                         // 写死：只代理 smartDog
        return Proxy.newProxyInstance(
                HspBeanPostProcessor.class.getClassLoader(),
                bean.getClass().getInterfaces(),               // JDK 代理必须基于接口
                (proxy, method, args) -> {
                    Object result;
                    if ("getSum".equals(method.getName())) {   // 写死：只增强 getSum
                        SmartAnimalAspect.showBeginLog();      // 前置通知
                        result = method.invoke(bean, args);    // 目标方法
                        SmartAnimalAspect.showSuccessLog();    // 返回通知
                    } else {
                        result = method.invoke(bean, args);
                    }
                    return result;
                });
    }
    return bean;                                               // 不需要 AOP 的原样返回
}
```

运行效果：`getSum(10, 2)` 前后打印"前置通知.. / 返回通知.."，`getSub(10, 2)` 不被增强。

### 8.3 切面类

```java
@Aspect
@Component
public class SmartAnimalAspect {
    @Before(value = "execution com.hspedu.spring.aop.aspectj.SmartDog getSum")
    public static void showBeginLog()   { System.out.println("前置通知.."); }

    @AfterReturning(value = "execution com.hspedu.spring.aop.aspectj.SmartDog getSum")
    public static void showSuccessLog() { System.out.println("返回通知.."); }
}
```

目前注解上的 `value` 只是"摆设"，后置处理器里直接写死调用静态方法。

### 8.4 "后活"的方向：用注解驱动（`HspTest` 演示的思路）

```java
for (Method m : SmartAnimalAspect.class.getDeclaredMethods()) {
    if (m.isAnnotationPresent(Before.class)) {
        String pointcut = m.getAnnotation(Before.class).value();  // 读切入点表达式
        m.invoke(SmartAnimalAspect.class.newInstance());          // 反射调用通知方法
    } else if (m.isAnnotationPresent(AfterReturning.class)) {
        ...
    }
}
```

完整的灵活版思路：

1. 扫描时识别 `@Aspect` 类，解析每个通知方法上的切入点表达式（类名 + 方法名）；
2. 存成映射：`目标类.方法 → {before: [...], afterReturning: [...]}`；
3. 在 `postProcessAfterInitialization` 中，判断当前 bean 的类是否命中任一切入点，命中才创建代理；
4. 在 `invoke` 中，按方法名查映射，依次反射调用前置 → 目标方法 → 返回通知（异常通知放 catch，最终通知放 finally）。

---

## 9. 手写版与原生 Spring 的差异

只列手写版做了简化或没做的地方：

| 能力 | 手写版 | 原生 Spring |
|---|---|---|
| 依赖注入 | 只按字段名 | `@Autowired` 先类型后名字 |
| 初始化方法 | 只支持 `InitializingBean` | 还有 `@PostConstruct`、`init-method` |
| 后置处理器 | 扫描时直接 `newInstance`，不是完整 bean | 也走 `getBean / createBean`，优先创建 |
| AOP 入口 | 自己写的 `HspBeanPostProcessor` | `AnnotationAwareAspectJAutoProxyCreator`，本质也是一个 BeanPostProcessor |
| 代理方式 | 只有 JDK 代理（必须有接口） | 有接口用 JDK，没接口用 CGLIB |
| 通知 | 前置 + 返回，写死 | 5 种通知，解析切入点表达式 |
| 包扫描 | 只扫一层目录 | 递归扫描子包 |
| 循环依赖 | 未处理 | 三级缓存解决 |

---

## 10. 易错点 & 可改进的地方

1. **AOP 后 getBean 拿到的是代理对象**，只能强转成**接口** `SmartAnimalable`，强转成 `SmartDog` 会 `ClassCastException`。
2. **类名截取只适配 Windows**：`fileAbsolutePath.lastIndexOf("\\")` 在 macOS / Linux 路径分隔符是 `/`，截出来的 className 会是整段路径，导致 `loadClass` 失败。改成 `f.getName()` 再去掉 `.class`，或用 `File.separator`。
3. **单例创建顺序问题**：构造器按 `beanDefinitionMap` 的遍历顺序创建单例，而 `getBean` 对 singleton 只查单例池。如果一个**单例** A 注入了**单例** B，而 A 先于 B 创建，`getBean("b")` 会返回 `null`，注入失败。当前能跑通是因为 `MonsterService` 是 prototype（在容器启动完成后才创建）。改进：`getBean` 时单例池没有就先 `createBean` 再放入池中。
4. **只扫描一层目录**：子包下的类不会被扫描，可以改成递归遍历。
5. **后置处理器自己不是完整的 bean**：直接 `newInstance()`，不会被依赖注入，也不在 `beanDefinitionMap` 中，`getBean("hspBeanPostProcessor")` 会抛异常。
6. **`Class.newInstance()` 已过时**，推荐 `clazz.getDeclaredConstructor().newInstance()`（`createBean` 里已经这样写了，扫描处理后置处理器时还是旧写法）。
7. **切面方法是 static 且写死**：注解里的切入点表达式没有被解析，换一个类 / 方法就要改后置处理器代码。
8. `getBean` 找不到时抛 `NullPointerException` 语义不准确，原生 Spring 抛 `NoSuchBeanDefinitionException`，可以自定义异常。

---

## 11. 自测题

1. `beanDefinitionMap` 和 `singletonObjects` 分别存什么？为什么不在扫描时直接创建对象？
2. 判断一个 `Class` 是否实现了某接口，为什么用 `isAssignableFrom` 而不是 `instanceof`？
3. 写出 `createBean` 中一个 bean 经历的 5 个步骤，后置处理器 Before / After 分别在哪？
4. 为什么说 `BeanPostProcessor` 已经是切面编程的思想？
5. `createBean` 中调用后置处理器时，为什么要先判断返回值是否为 `null` 再替换 instance？多个后置处理器是怎样串起来的？
6. 一个 bean 没有初始化方法，后置处理器的 Before / After 还会被调用吗？为什么？
7. 为什么 `getBean("smartDog")` 不能强转成 `SmartDog`？
8. 如果要支持 `@Before` 注解里的切入点表达式，需要在哪个阶段解析？解析结果存在哪里？
9. `refresh()` 中哪一步创建后置处理器、哪一步创建普通单例 bean？
10. `BeanFactoryPostProcessor` 和 `BeanPostProcessor` 有什么区别？
11. 原生 Spring 中 `getBean` 时单例和多例的处理有什么不同？三级缓存分别存什么？
12. 写出原生 Spring `doCreateBean` 的主要步骤，AOP 代理在哪一步产生？
13. 什么是接口编程？手写 Spring 里哪几处用到了？如果不用接口，容器调用初始化方法的代码会变成什么样？
