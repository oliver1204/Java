# 手写 Spring 底层机制 知识点总结

> 主线：扫描包 → BeanDefinition → 单例池 / 多例 → 依赖注入 `@Autowired` → 初始化 `InitializingBean` → 后置处理器 `BeanPostProcessor` → 在后置处理器里返回代理对象实现 AOP
>
> 本笔记只讲本模块的手写实现。Spring 的通用概念（生命周期、后置处理器、动态代理、AOP 通知等）见 `spring/Spring知识点总结.md`。

---

## 目录

1. [模块简介](#1-模块简介)
2. [整体架构与执行流程](#2-整体架构与执行流程)
3. [阶段 1：自定义注解 + 配置类](#3-阶段-1自定义注解--配置类)
4. [阶段 2：扫描包，封装 BeanDefinition](#4-阶段-2扫描包封装-beandefinition)
5. [阶段 3：单例池与 getBean（singleton / prototype）](#5-阶段-3单例池与-getbeansingleton--prototype)
6. [阶段 4：依赖注入 @Autowired](#6-阶段-4依赖注入-autowired)
7. [阶段 5：初始化方法 InitializingBean](#7-阶段-5初始化方法-initializingbean)
8. [阶段 6：后置处理器 BeanPostProcessor](#8-阶段-6后置处理器-beanpostprocessor)
9. [阶段 7：AOP —— 在后置处理器 After 中返回代理对象](#9-阶段-7aop--在后置处理器-after-中返回代理对象)
10. [手写版与原生 Spring 的差异](#10-手写版与原生-spring-的差异)
11. [易错点 & 可改进的地方](#11-易错点--可改进的地方)
12. [自测题](#12-自测题)
13. [附：文件对照表](#附文件对照表)

---

## 1. 模块简介

- 不依赖 Spring，只引入 `commons-lang`（用 `StringUtils.uncapitalize` 生成默认 beanName）。
- 用自定义注解 + 反射，实现一个最小的 IoC 容器：扫描、单例 / 多例、依赖注入、初始化方法、后置处理器，最后在后置处理器里用 JDK 动态代理实现 AOP。
- 测试入口 `AppMain`：`monsterService.m1()` 验证依赖注入，`smartDog.getSum / getSub` 验证 AOP。

---

## 2. 整体架构与执行流程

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

---

## 3. 阶段 1：自定义注解 + 配置类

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

## 4. 阶段 2：扫描包，封装 BeanDefinition

### 4.1 为什么要有 BeanDefinition

扫描时**不直接创建对象**，而是先把 bean 的信息记下来。因为：

- prototype 的 bean 每次 `getBean` 都要重新创建，需要保存 `Class` 才能反复反射；
- 后续可以扩展更多信息（懒加载、初始化方法名……），原生 Spring 的 `BeanDefinition` 字段很多。

```java
public class BeanDefinition {
    private String scope;   // singleton / prototype
    private Class clazz;    // 反射创建对象用
}
```

### 4.2 扫描步骤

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

### 4.3 后置处理器在扫描时就单独处理

```java
if (BeanPostProcessor.class.isAssignableFrom(clazz)) {
    beanPostProcessorList.add((BeanPostProcessor) clazz.newInstance());
    continue;   // 不放入 beanDefinitionMap
}
```

- `clazz` 是**类对象**不是实例，不能用 `instanceof`，要用 `A.class.isAssignableFrom(B.class)`（B 是不是 A 或 A 的子类 / 实现类）。

---

## 5. 阶段 3：单例池与 getBean（singleton / prototype）

| scope | 什么时候创建 | `getBean` 行为 | 结果 |
|---|---|---|---|
| `singleton`（默认） | 容器构造器里**提前创建**，放进 `singletonObjects` | 直接从单例池取 | 多次 getBean 是同一个对象 |
| `prototype` | 容器启动时**不创建** | 每次调用 `createBean` | 每次都是新对象 |

验证方法（`AppMain` 中被注释掉的那段）：对 `monsterService`（prototype）和 `monsterDao`（singleton）各 `getBean` 两次，打印对象地址比较。

---

## 6. 阶段 4：依赖注入 @Autowired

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

## 7. 阶段 5：初始化方法 InitializingBean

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

---

## 8. 阶段 6：后置处理器 BeanPostProcessor

### 8.1 接口

```java
public interface BeanPostProcessor {
    default Object postProcessBeforeInitialization(Object bean, String beanName) { return bean; }
    default Object postProcessAfterInitialization(Object bean, String beanName)  { return bean; }
}
```

- 用 `default` 方法，实现类可以只重写需要的那一个。

### 8.2 在 createBean 中的调用位置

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

---

## 9. 阶段 7：AOP —— 在后置处理器 After 中返回代理对象

### 9.1 核心思想

> **AOP = 后置处理器 + 动态代理**。在 `postProcessAfterInitialization` 中，如果 bean 需要被增强，就返回它的 **JDK 动态代理对象**；容器放进单例池的就是代理对象，用户 `getBean` 拿到的也是代理对象。

### 9.2 当前实现（"先死后活"版）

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

### 9.3 切面类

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

### 9.4 "后活"的方向：用注解驱动（`HspTest` 演示的思路）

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

## 10. 手写版与原生 Spring 的差异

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

## 11. 易错点 & 可改进的地方

1. **AOP 后 getBean 拿到的是代理对象**，只能强转成**接口** `SmartAnimalable`，强转成 `SmartDog` 会 `ClassCastException`。
2. **类名截取只适配 Windows**：`fileAbsolutePath.lastIndexOf("\\")` 在 macOS / Linux 路径分隔符是 `/`，截出来的 className 会是整段路径，导致 `loadClass` 失败。改成 `f.getName()` 再去掉 `.class`，或用 `File.separator`。
3. **单例创建顺序问题**：构造器按 `beanDefinitionMap` 的遍历顺序创建单例，而 `getBean` 对 singleton 只查单例池。如果一个**单例** A 注入了**单例** B，而 A 先于 B 创建，`getBean("b")` 会返回 `null`，注入失败。当前能跑通是因为 `MonsterService` 是 prototype（在容器启动完成后才创建）。改进：`getBean` 时单例池没有就先 `createBean` 再放入池中。
4. **只扫描一层目录**：子包下的类不会被扫描，可以改成递归遍历。
5. **后置处理器自己不是完整的 bean**：直接 `newInstance()`，不会被依赖注入，也不在 `beanDefinitionMap` 中，`getBean("hspBeanPostProcessor")` 会抛异常。
6. **`Class.newInstance()` 已过时**，推荐 `clazz.getDeclaredConstructor().newInstance()`（`createBean` 里已经这样写了，扫描处理后置处理器时还是旧写法）。
7. **切面方法是 static 且写死**：注解里的切入点表达式没有被解析，换一个类 / 方法就要改后置处理器代码。
8. `getBean` 找不到时抛 `NullPointerException` 语义不准确，原生 Spring 抛 `NoSuchBeanDefinitionException`，可以自定义异常。

---

## 12. 自测题

1. `beanDefinitionMap` 和 `singletonObjects` 分别存什么？为什么不在扫描时直接创建对象？
2. 判断一个 `Class` 是否实现了某接口，为什么用 `isAssignableFrom` 而不是 `instanceof`？
3. 写出 `createBean` 中一个 bean 经历的 5 个步骤，后置处理器 Before / After 分别在哪？
4. 为什么说 `BeanPostProcessor` 已经是切面编程的思想？
5. AOP 为什么放在 `postProcessAfterInitialization` 而不是 Before？（提示：要代理的是已经完成注入和初始化的完整对象；且如果在 Before 中换成代理，初始化方法的 `instanceof InitializingBean` 判断会作用在代理上）
6. 为什么 `getBean("smartDog")` 不能强转成 `SmartDog`？
7. 如果要支持 `@Before` 注解里的切入点表达式，需要在哪个阶段解析？解析结果存在哪里？

---

## 附：文件对照表

| 文件 | 说明 |
|---|---|
| `src/main/java/com/hspedu/spring/ioc/HspSpringApplicationContext.java` | 容器核心：扫描、createBean、getBean |
| `src/main/java/com/hspedu/spring/ioc/BeanDefinition.java` | bean 定义信息 |
| `src/main/java/com/hspedu/spring/ioc/HspSpringConfig.java` | 配置类，`@ComponentScan` |
| `src/main/java/com/hspedu/spring/annotation/*` | `@Component @ComponentScan @Scope @Autowired @Aspect @Before @After @AfterReturning` |
| `src/main/java/com/hspedu/spring/processor/BeanPostProcessor.java` | 后置处理器接口 |
| `src/main/java/com/hspedu/spring/processor/InitializingBean.java` | 初始化接口 |
| `src/main/java/com/hspedu/spring/component/HspBeanPostProcessor.java` | 自定义后置处理器 + AOP 代理 |
| `src/main/java/com/hspedu/spring/component/SmartAnimalAspect.java` | 切面类 |
| `src/main/java/com/hspedu/spring/component/MonsterService.java` / `MonsterDao.java` | 演示依赖注入、prototype、初始化 |
| `src/main/java/com/hspedu/spring/component/SmartDog.java` / `SmartAnimalable.java` | AOP 目标对象 + 接口 |
| `src/main/java/com/hspedu/spring/AppMain.java` | 测试入口 |
| `src/main/java/com/hspedu/spring/HspTest.java` | 反射读取切面注解的演示 |
