# Spring 上 知识点总结

> 主线：**IoC 容器（XML → 注解 → 手写容器）→ 动态代理 → AOP（注解 / XML）→ JdbcTemplate → 声明式事务**

---

## 目录

1. [Spring 核心概念](#1-spring-核心概念)
2. [IOC 容器基本使用](#2-ioc-容器基本使用)
3. [XML 配置 Bean 的各种方式](#3-xml-配置-bean-的各种方式)
4. [Bean 的高级配置：继承、顺序、作用域、生命周期、后置处理器](#4-bean-的高级配置)
5. [属性文件、自动装配、SpEL](#5-属性文件自动装配spel)
6. [基于注解配置 Bean](#6-基于注解配置-bean)
7. [手写 Spring 容器](#7-手写-spring-容器)
8. [动态代理（AOP 的底层）](#8-动态代理aop-的底层)
9. [AOP（AspectJ 注解方式）](#9-aopaspectj-注解方式)
10. [AOP（XML 配置方式）](#10-aopxml-配置方式)
11. [JdbcTemplate](#11-jdbctemplate)
12. [声明式事务](#12-声明式事务)
13. [易错点 & 复习自测](#13-易错点--复习自测)

---

## 1. Spring 核心概念

| 概念 | 含义 |
|---|---|
| IOC（控制反转） | 对象的创建、管理由 Spring 容器负责，程序员不再 `new`，而是从容器里 `getBean` |
| DI（依赖注入） | IOC 的实现方式：容器在创建对象时，把它依赖的对象/属性值“注入”进去 |
| Bean | 由 Spring 容器管理的 Java 对象 |
| AOP（面向切面编程） | 把日志、事务、权限等“横切关注点”从业务代码中抽离，统一织入 |
| 容器底层 | 读取配置（XML / 注解）→ **反射**创建对象 → 放入 `ConcurrentHashMap`（如 `singletonObjects`）|

---

## 2. IOC 容器基本使用

```java
// 1. 创建容器，并关联配置文件（配置文件放在 src 下，即类路径下）
ApplicationContext ioc = new ClassPathXmlApplicationContext("beans.xml");

// 2. 按 id 获取：返回 Object，需要强转
Monster m1 = (Monster) ioc.getBean("monster01");

// 3. 按 id + 类型获取：不用强转
Monster m2 = ioc.getBean("monster01", Monster.class);

// 4. 按类型获取：要求容器中该类型的 bean 只能有一个，否则报错
Monster m3 = ioc.getBean(Monster.class);

// 5. 查看容器中所有 bean 的 id
String[] names = ioc.getBeanDefinitionNames();
```

- `<bean class="..." id="...">`：`class` 是全类名（底层反射创建），`id` 是容器中的唯一标识。
- **没写 id** 时，Spring 自动分配 id：`全类名#0`、`全类名#1`……（见 `homework/Homework01.java`）
- `<property name="xxx">` 底层调用 **setter** 方法（`setXxx`），没有 setter 会报错。
- 类加载路径查看：`this.getClass().getResource("/").getPath()` → 即 `out/production/spring`。

---

## 3. XML 配置 Bean 的各种方式

### 3.1 setter 注入（`<property>`）

```xml
<bean class="com.hspedu.spring.bean.Monster" id="monster01">
    <property name="monsterId" value="100"/>
    <property name="name" value="牛魔王"/>
    <property name="skill" value="芭蕉扇"/>
</bean>
```

### 3.2 构造器注入（`<constructor-arg>`）

三种指定参数的方式：

```xml
<!-- index：第几个参数，从 0 开始 -->
<constructor-arg value="200" index="0"/>
<!-- name：按参数名 -->
<constructor-arg value="200" name="monsterId"/>
<!-- type：按参数类型（一个类不能有类型和顺序完全相同的两个构造器，所以 type 可以唯一确定） -->
<constructor-arg value="300" type="java.lang.Integer"/>
```

### 3.3 p 名称空间

```xml
<bean id="monster06" class="com.hspedu.spring.bean.Monster"
      p:monsterId="500" p:name="红孩儿" p:skill="吐火"/>
```

> 需要引入 `xmlns:p` 名称空间（IDEA 中 alt+enter 自动引入）。

### 3.4 引用其他 bean（`ref`）与内部 bean

```xml
<!-- ref：引用容器中 id=memberDAO 的对象 —— 这就是依赖注入 -->
<bean class="com.hspedu.spring.dao.MemberDAOImpl" id="memberDAO"/>
<bean class="com.hspedu.spring.service.MemberServiceImpl" id="memberService">
    <property name="memberDAO" ref="memberDAO"/>
</bean>

<!-- 内部 bean：直接在 property 里写 bean -->
<property name="memberDAO">
    <bean class="com.hspedu.spring.dao.MemberDAOImpl"/>
</property>
```

> Spring 容器是**整体解析**的，`ref` 引用的 bean 写在后面也没问题（但建议按顺序写，方便阅读）。

### 3.5 集合 / 数组 / Properties 注入（`Master.java`）

| 属性类型 | 标签 | 元素写法 |
|---|---|---|
| `List` | `<list>` | `<ref bean=""/>`、`<bean>`、`<value>` |
| `Map` | `<map>` → `<entry>` | `<key><value>k</value></key>` + `<ref bean=""/>` |
| `Set` | `<set>` | 同 list |
| 数组 | `<array>` | `<value>` / `<ref>` / `<bean>` 按业务决定 |
| `Properties` | `<props>` | `<prop key="username">root</prop>`（k、v 都是 String） |

### 3.6 util:list —— 集合复用

```xml
<util:list id="myBookList">
    <value>三国演义</value>
    <value>红楼梦</value>
</util:list>
<bean class="com.hspedu.spring.bean.BookStore" id="bookStore">
    <property name="bookList" ref="myBookList"/>
</bean>
```

### 3.7 级联属性赋值

```xml
<bean class="com.hspedu.spring.bean.Emp" id="emp">
    <property name="dept" ref="dept"/>
    <property name="dept.name" value="Java开发部门"/>   <!-- 给 dept 的 name 赋值 -->
</bean>
```

### 3.8 通过工厂获取 Bean（三种）

| 方式 | 配置要点 | 特点 |
|---|---|---|
| **静态工厂** | `class=静态工厂类` + `factory-method="getMonster"` + `<constructor-arg value="key"/>` | 静态 Map 在 `static{}` 中初始化，**只执行一次** → 不同 bean 拿同一个 key，得到**同一个对象**（`==` 为 true） |
| **实例工厂** | 先配置工厂 bean，再用 `factory-bean="myInstanceFactory"` + `factory-method` | 普通代码块 `{}` 每创建一个工厂对象执行一次 → 两个不同工厂实例拿到的**不是同一个对象**（`==` 为 false） |
| **FactoryBean** | `class=实现了 FactoryBean<T> 的类` + `<property name="key" .../>` | 实现 `getObject()`、`getObjectType()`、`isSingleton()`；`getBean` 返回的是 `getObject()` 的结果，而不是 FactoryBean 本身 |

```xml
<!-- 静态工厂 -->
<!-- class 写工厂类，factory-method 写静态方法名 -->
<bean id="my_monster01" class="com.hspedu.spring.factory.MyStaticFactory" factory-method="getMonster">
    <constructor-arg value="monster02"/> <!-- 传给 getMonster 的参数 -->
</bean>
<!--
    - getBean("my_monster01") 拿到的是 Monster，不是工厂。
    - 工厂类本身不会放进容器。
    - 调用静态方法不需要 new，静态代码块在类加载时执行。
-->
<!-- 实例工厂 -->
<!-- 第一步：先把工厂自己配置成 bean -->
<bean class="com.hspedu.spring.factory.MyInstanceFactory" id="myInstanceFactory"/>
<!-- 第二步：用 factory-bean 指定工厂对象，不写 class -->
<bean id="my_monster02" factory-bean="myInstanceFactory" factory-method="getMonster">
    <constructor-arg value="monster03"/>
</bean>
<!--
    - 工厂本身也是容器里的一个 bean。
    - 可以配置多个工厂实例，每个实例各自持有不同的数据。
-->

<!-- FactoryBean -->
<!-- 写法和普通 bean 一样，不需要 factory-method -->
<bean id="my_monster05" class="com.hspedu.spring.factory.MyFactoryBean">
    <property name="key" value="monster04"/>
</bean>
<!--
    - class 写的是 MyFactoryBean，但 getBean 返回的是 getObject() 的结果。这是它和普通 bean 最大的不同。
    - 名字前面加 &，拿到的是工厂对象本身。
    - 参数通过 property（setter）注入，不使用 constructor-arg。
-->
```

工厂类实现 Spring 提供的 FactoryBean<T> 接口，Spring 会识别出它是工厂，并自动调用它的 getObject()。
```java
public class MyFactoryBean implements FactoryBean<Monster> {
private String key;   // 通过 property 注入
private Map<String, Monster> monsterMap;
{
monsterMap = new HashMap<>();
monsterMap.put("monster04", new Monster(400, "唐僧", "紧箍咒"));
}
public void setKey(String key) { this.key = key; }

    @Override
    public Monster getObject() {          // 真正返回给使用者的对象
        return monsterMap.get(key);
    }
    @Override
    public Class<?> getObjectType() {     // 产品的类型
        return Monster.class;
    }
    @Override
    public boolean isSingleton() {        // 产品是否单例
        return true;
    }
}
```
怎么选
- 第三方类本来就提供静态方法（例如 Xxx.getInstance()），用静态工厂，直接配置 factory-method。
- 工厂需要先配置或注入状态，再生产对象，用实例工厂。
- 写框架或整合组件、创建逻辑复杂、希望使用方像配置普通 bean 一样简单，用 FactoryBean。例如 MyBatis 的 SqlSessionFactoryBean、Spring AOP 的 ProxyFactoryBean。

> Java 基础回顾：`static {}` 静态代码块随**类加载**执行，只执行一次；普通代码块 `{}` 每次**创建对象**都执行。

---

## 4. Bean 的高级配置

### 4.1 Bean 配置继承（`parent` / `abstract`）

```xml
<!-- abstract="true"：只用于被继承，本身不能被获取/实例化 -->
<bean id="monster12" class="com.hspedu.spring.bean.Monster" abstract="true"> ...属性... </bean>
<!-- parent：属性值从 monster12 继承 -->
<bean id="monster13" class="com.hspedu.spring.bean.Monster" parent="monster12"/>
```

### 4.2 Bean 创建顺序（`depends-on`）

- 默认按**配置顺序**创建。
- `depends-on="department01"`：先创建 `department01`，再创建当前 bean。

### 4.3 作用域（`scope`）与懒加载（`lazy-init`）

| 配置                                   | 何时创建 | getBean 结果 |
|--------------------------------------|---|---|
| `scope="singleton"`（默认，单例）           | 容器启动时就创建 | 每次返回**同一个**对象 |
| `scope="singleton" lazy-init="true"` | 第一次 `getBean` 时才创建 | 同一个对象 |
| `scope="prototype"` 多例               | 每次 `getBean` 时才创建 | 每次都是**新对象** |

### 4.4 Bean 生命周期

```xml
<bean class="com.hspedu.spring.bean.House" id="house"
      init-method="init" destroy-method="destroy">
    <property name="name" value="北京豪宅"/>
</bean>
```

执行顺序：

```
1. 构造器（反射创建对象）
2. setter（属性注入）
3. [后置处理器] BeanPostProcessor.postProcessBeforeInitialization()  ← 前置
4. init-method（初始化方法，方法名自定义）
5. [后置处理器] BeanPostProcessor.postProcessAfterInitialization()  ← 后置
6. 使用 bean
7. 容器关闭时 → destroy-method（销毁方法，方法名自定义）
```

关闭容器：`ApplicationContext` 接口没有 `close()`，需要强转：

```java
((ConfigurableApplicationContext) ioc).close();
// 编译类型 ApplicationContext，运行类型 ClassPathXmlApplicationContext（实现了 ConfigurableApplicationContext）
```

#### `@PostConstruct` / `@PreDestroy`：注解版的初始化 / 销毁方法

- `@PostConstruct`：标记初始化方法，在**对象创建、依赖注入完成之后**自动调用一次，作用等同于 `init-method`。
- `@PreDestroy`：标记销毁方法，容器关闭时调用，作用等同于 `destroy-method`。
- **为什么不把初始化逻辑写在构造器里**：执行构造器时还没有注入依赖，`@Resource` / `@Autowired` 标注的字段和 setter 注入的属性都是 `null`。

```java
public class LifeBean implements InitializingBean, DisposableBean {
    @PostConstruct
    public void postConstruct() { ... }   // 常用来加载缓存、预热数据、检查配置

    @PreDestroy
    public void preDestroy() { ... }      // 释放资源
}
```

**三种初始化 / 销毁方式对比**（同时配置时按表中顺序执行）

| 方式 | 初始化 | 销毁 | 特点 |
|---|---|---|---|
| JSR-250 注解 | `@PostConstruct` | `@PreDestroy` | 最常用，和 Spring 解耦 |
| Spring 接口 | `InitializingBean.afterPropertiesSet()` | `DisposableBean.destroy()` | 和 Spring 接口耦合 |
| 配置指定 | XML `init-method` / `@Bean(initMethod=...)` | `destroy-method` / `@Bean(destroyMethod=...)` | 适合改不了源码的第三方类 |

**完整生命周期**（demo：`lifecycle/LifecycleTest`，配置 `beans13.xml`，实际运行输出）：

```
1. 构造器 LifeBean(), 此时 name=null
2. setter 注入 setName(生命周期演示)
3. 自定义后置处理器 postProcessBeforeInitialization
4. @PostConstruct, 此时 name=生命周期演示(已注入, 可以使用)
5. InitializingBean.afterPropertiesSet()
6. init-method initMethod()
7. 自定义后置处理器 postProcessAfterInitialization       ← AOP 代理在这一步生成
8. 使用 bean
===== 关闭容器 =====
9. @PreDestroy
10. DisposableBean.destroy()
11. destroy-method destroyMethod()
```

**底层原理**

- 和 `@Resource` 一样来自 **JSR-250**（`javax.annotation.PostConstruct`），不是 Spring 的注解。
- 由 `CommonAnnotationBeanPostProcessor`（父类 `InitDestroyAnnotationBeanPostProcessor`）在 **`postProcessBeforeInitialization()` 中反射调用** → 本质就是一个后置处理器的应用（见 4.5）。
- 为什么"3."先于"4."：`CommonAnnotationBeanPostProcessor` 实现了 `MergedBeanDefinitionPostProcessor`，Spring 5.3 注册后置处理器时会把这类内部处理器重新注册到列表**末尾**，所以排在自定义后置处理器之后。

**易错点**

1. **必须开启注解处理**：`<context:annotation-config/>` 或 `<context:component-scan>`（后者包含前者）。demo 中去掉 `annotation-config` 后，"4."和"9."都不再打印。
2. 方法签名：返回 `void`、无参数、非 `static`，访问修饰符不限。
3. **prototype 的 bean 不会调用销毁方法**：Spring 创建后就不再管理它的生命周期。
4. 容器要正常 `close()` 才会执行销毁方法。
5. JDK 8 自带这两个注解；JDK 11+ 需引入 `javax.annotation-api` 依赖；Spring 6 / Spring Boot 3 改用 `jakarta.annotation.*`。

### 4.5 后置处理器 `BeanPostProcessor`

```java
public class MyBeanPostProcessor implements BeanPostProcessor {
    // init 方法前调用
    public Object postProcessBeforeInitialization(Object bean, String beanName) {...}
    // init 方法后调用
    public Object postProcessAfterInitialization(Object bean, String beanName) {...}
}
```

- 在 XML 中配置成一个普通 bean 即可生效。
- 会作用于**该容器中所有的 bean** → 对多个对象统一处理，这就是**切面编程**思想的雏形。
- 示例：`if (bean instanceof House)` 统一把名字改成“上海豪宅~”。

BeanPostProcessor 是 Spring 提供的一个扩展接口。它会作用于容器中的所有 bean，在每个 bean 初始化方法前后各执行一次你写的逻辑。
```java
public interface BeanPostProcessor {
    // 初始化方法（init-method / @PostConstruct / afterPropertiesSet）之前调用
    default Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
      return bean;
    }
    // 初始化方法之后调用
    default Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
      return bean;
    }
}
```
两个方法都要返回一个对象，容器最终保存的就是这个返回值。所以你可以直接返回原 bean，也可以返回包装过的对象（比如代理对象）。

---

## 5. 属性文件、自动装配、SpEL

### 5.1 通过属性文件给 bean 赋值

```xml
<context:property-placeholder location="classpath:my.properties"/>
<bean class="com.hspedu.spring.bean.Monster" id="monster1000">
    <property name="monsterId" value="${monsterId}"/>
    <property name="name" value="${name}"/>
</bean>
```

- `location` 要带 `classpath:`。
- 属性文件中有**中文**要转成 Unicode（如 `name=乌龟精`）。

### 5.2 XML 自动装配（`autowire`）

| 方式 | 规则 | 注意 |
|---|---|---|
| `autowire="byType"` | 按属性的**类型**在容器中找 bean | 容器中该类型只能有**一个** bean |
| `autowire="byName"` | 按 **setXxx 方法的 xxx** 作为 id 去找 bean | 找不到就装配失败（属性为 null） |

### 5.3 SpEL 表达式 `#{}`

| 用法 | 示例 |
|---|---|
| 字面量 | `#{'韩顺平教育'}` |
| 引用其他 bean | `#{monster01}` |
| 引用 bean 的属性 | `#{monster01.name}` |
| 调用普通方法 | `#{spELBean.cry('喵喵的..')}` |
| 调用静态方法 | `#{T(com.hspedu.spring.bean.SpELBean).read('天龙八部')}` |
| 运算 | `#{89*1.2}` |

> 区分：`${}` 读属性文件，`#{}` 是 SpEL 表达式。

---

## 6. 基于注解配置 Bean

### 6.1 四个组件注解

| 注解 | 用途 |
|---|---|
| `@Component` | 通用组件 |
| `@Controller` | 控制器（Web 层，如 Servlet / Action） |
| `@Service` | 业务层 |
| `@Repository` | 持久层（DAO） |

持久化层又叫 DAO 层（Data Access Object）或数据访问层，负责和数据库打交道，也就是对数据做增删改查（CRUD）。持久化层的类就是专门写这些数据库操作的类。

"持久化"的意思是把内存里的数据保存到数据库、文件这类不会因断电而丢失的地方。

在三层架构中的位置

```
浏览器请求
  ↓
Controller（表现层 / Web 层）   接收请求、返回响应
  ↓
Service（业务层）               处理业务逻辑、事务
  ↓
DAO / Repository（持久化层）    执行 SQL，读写数据库
  ↓
数据库
```

> 四个注解在 Spring 眼里功能一样，区分只是为了可读性。
> **默认 id = 类名首字母小写**（如 `UserDao` → `userDao`）；可用 `@Repository(value = "hspUserDao")` 指定 id。

在 Spring 中怎么标注

持久化层的类用 `@Repository` 注解，Spring 扫描时会把它放进容器：

```java
// 接口：定义能做哪些数据操作
public interface UserDao {
void save(User user);
User findById(Integer id);
}

// 实现类：真正操作数据库
@Repository
public class UserDaoImpl implements UserDao {
    @Override
    public void save(User user) {
      System.out.println("保存用户到数据库：" + user);
    }
    @Override
    public User findById(Integer id) {
        // 执行 SQL 查询...
        return null;
    }
}
```
业务层把它注入进来使用：
```java
@Service
public class UserService {
    @Autowired
    private UserDao userDao;   // 注入持久化层对象

    public void register(User user) {
        // 业务判断……
        userDao.save(user);
    }
}
```
配置包扫描（XML 写法）：
```xml
<context:component-scan base-package="com.hspedu.spring.component"/>
```
### 6.2 组件扫描

```xml
<!-- 扫描包及其子包中带以上注解的类，并创建对象放入容器 -->
<context:component-scan base-package="com.hspedu.spring.component"/>

<!-- resource-pattern：只扫描 User 开头的类 -->
<!-- 真正引用的文件是spring编译后的out文件夹，
在out文件中，这些类已经不是xx.java了，而是 xx.class
例如：[MyComponent.class](out/production/spring/com/hspedu/spring/component/MyComponent.class)
-->
<context:component-scan base-package="..." resource-pattern="User*.class"/>

<!-- 
排除某种注解 type="annotation" 注解 
排除Service类
-->
<context:component-scan base-package="...">
    <context:exclude-filter type="annotation" expression="org.springframework.stereotype.Service"/>
</context:component-scan>

<!-- 只扫描指定注解：必须先关闭默认过滤 use-default-filters="false" -->
<context:component-scan base-package="..." use-default-filters="false">
    <context:include-filter type="annotation" expression="org.springframework.stereotype.Service"/>
</context:component-scan>
```

### 6.3 自动装配注解：`@Autowired` vs `@Resource`

**为什么会有两个注解：来源不同（标准 vs 框架）**

- `@Resource` 是 **Java 标准**（JSR-250）里的注解，Spring、Java EE 容器都认识。理论上换一个容器也能用，代码不绑定 Spring。
- `@Autowired` 是 **Spring 自己的**注解，只有 Spring 认识，但功能更多（构造器注入、`required = false`、注入集合、泛型依赖注入等）。
- 历史原因：Spring 早期先有了 `@Autowired`，后来 Java 出了标准注解，Spring 为了兼容标准也支持了 `@Resource`，所以两者并存。
- 两者都能完成注入，但**匹配规则决定注入的是哪个 bean，功能差异决定某个场景能不能用**，所以需要区分（见下表）。

| | `@Autowired`（Spring 提供） | `@Resource`（JDK 提供） |
|---|---|---|
| 默认策略 | 先 **byType**；同类型有多个时，再用**属性名**作为 id 查找，找不到抛异常 | 先 **byName**（属性名），匹配不上再 **byType**，都不成功报错 |
| 指定 id | `@Autowired` + `@Qualifier(value = "userService02")`，两个都要写 | `@Resource(name = "userService")` |
| 指定类型 | — | `@Resource(type = UserService.class)`，要求该类型只有一个 bean |
| 允许注入失败 | `@Autowired(required = false)` | 不支持 |
| 可用位置 | 字段、setter、构造器、普通方法、参数 | 字段、setter 方法（**不能用在构造器上**） |

#### `@Resource` 补充

- **来源**：属于 Java 规范 JSR-250，全名 `javax.annotation.Resource`，由 Spring 的 `CommonAnnotationBeanPostProcessor` 解析（开启组件扫描后自动注册）。
- **javax → jakarta**：JDK 11 之后 `javax.annotation` 从 JDK 中移除，需要单独引入依赖；Spring 6 / Spring Boot 3 改用 `jakarta.annotation.Resource`。
- **装配规则细分**：

| 写法 | 装配策略 |
|---|---|
| `@Resource`（不指定属性） | 先按**名称**（字段名）找 bean；找不到再按**类型**找 |
| `@Resource(name = "xxx")` | 只按名称找，找不到直接报 `NoSuchBeanDefinitionException`，**不会退回按类型找** |
| `@Resource(type = Xxx.class)` | 按类型找，要求该类型只有一个 bean |
| `@Resource(name = "xxx", type = Xxx.class)` | 名称和类型都要匹配 |

- **示例**（`GoodsService`）：`@Resource private GoodsDao goodsDao;` 会先找 id 为 `goodsDao` 的 bean（`@Repository` 默认 id 是类名首字母小写），所以能直接找到；即使把字段改名为 `dao`，也会退回按类型找到唯一的 `GoodsDao`。
- **易错**：按类型找时，如果同类型 bean 有多个且名称匹配不上，会抛 `NoUniqueBeanDefinitionException`，这时用 `name` 明确指定。

### 6.4 泛型依赖注入

```java
public class BaseService<T> {
    @Autowired
    private BaseDao<T> baseDao;      // 根据泛型 T 注入对应的 Dao
}
@Service public class PhoneService extends BaseService<Phone> {}
@Repository public class PhoneDao extends BaseDao<Phone> {}
```

`PhoneService` 继承 `BaseService<Phone>`，Spring 会自动给它注入 `BaseDao<Phone>` 的实现 `PhoneDao`（子类本身不需要写属性）。

---

## 7. 手写 Spring 容器

### 7.1 XML 版（`HspApplicationContext`）

```
1. 得到类加载路径：this.getClass().getResource("/").getPath()
2. dom4j 的 SAXReader 读取 beans.xml → Document → rootElement
3. 获取 <bean> 元素的 id、class、<property> 的值
4. Class.forName(全类名).newInstance() 反射创建对象
5. 调用 setter 赋值
6. 放入 ConcurrentHashMap<String, Object> singletonObjects
7. getBean(id) 从 Map 中取
```

### 7.2 注解版（`HspSpringApplicationContext`）

```
1. 自定义注解 @ComponentScan（@Target(TYPE)、@Retention(RUNTIME)、String value() default ""）
2. 配置类 HspSpringConfig 上标注 @ComponentScan("com.hspedu.spring.component")  —— 相当于 beans.xml
3. configClass.getDeclaredAnnotation(ComponentScan.class).value() 得到要扫描的包
4. 包名 "." 替换成 "/" → classLoader.getResource(path) 得到目录
5. 遍历目录下的 .class 文件，拼出全类名
6. classLoader.loadClass(全类名) → isAnnotationPresent(Component/Controller/Service/Repository)
7. 有注解就反射创建实例，id = StringUtils.uncapitalize(类名)（@Component 指定了 value 则用 value）
8. 放入 ConcurrentHashMap ioc
```

> `Class.forName()` vs `classLoader.loadClass()`：前者会**初始化类**（执行静态代码块），后者只加载不初始化。

---
### 7.3 @Target
@Target 是 Java 的元注解（用来修饰注解的注解），作用是规定一个注解能标注在哪些位置，比如只能加在类上，或者只能加在方法上。

它位于 java.lang.annotation.Target 包下。

示例

```java
import java.lang.annotation.*;

@Target({ElementType.TYPE, ElementType.METHOD})  // 只能用在类/接口和方法上
@Retention(RetentionPolicy.RUNTIME)              // 运行时保留，反射可以读到
public @interface MyLog {
  String value() default "";
}

@MyLog              // ✅ 加在类上
public class UserService {

    @MyLog          // ✅ 加在方法上
    public void save() {}

    @MyLog          // ❌ 编译报错：不允许加在字段上
    private String name;
}
```
如果不写 @Target，这个注解几乎可以加在任何声明上。

ElementType 取值

| 取值 | 能标注的位置 | 例子 |
|---|---|---|
| `TYPE` | 类、接口、枚举、注解 | `@Component`、`@Service` |
| `FIELD` | 成员变量（包括枚举常量） | `@Autowired`（也能用在字段上） |
| `METHOD` | 方法 | `@Override`、`@Before` |
| `PARAMETER` | 方法参数 | `@RequestParam` |
| `CONSTRUCTOR` | 构造器 | `@Autowired`（也能用在构造器上） |
| `LOCAL_VARIABLE` | 局部变量 | 很少用 |
| `ANNOTATION_TYPE` | 注解（用来定义元注解） | `@Target`、`@Retention` 本身 |
| `PACKAGE` | 包（写在 `package-info.java` 里） | 很少用 |
| `TYPE_PARAMETER` | 泛型参数（Java 8+） | `class A<@NotNull T>` |
| `TYPE_USE` | 任何使用类型的地方（Java 8+） | `@NotNull String s` |

看看 Spring 源码
```java
@Target(ElementType.TYPE)            // @Component 只能加在类上
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Indexed
public @interface Component { ... }

@Target({ElementType.CONSTRUCTOR, ElementType.METHOD, ElementType.PARAMETER,
ElementType.FIELD, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Autowired { ... }  // 所以 @Autowired 能加在字段、setter、构造器上
```
四个元注解

| 元注解 | 作用 |
|---|---|
| `@Target` | 注解能用在哪里 |
| `@Retention` | 注解保留到什么时候：`SOURCE`（只在源码中）、`CLASS`（保留到字节码，默认值）、`RUNTIME`（运行时可以通过反射读取） |
| `@Documented` | 生成 javadoc 时包含这个注解 |
| `@Inherited` | 子类会继承父类上的这个注解（只对类上的注解有效） |

自定义注解如果想在运行时通过反射读取（Spring 就是这样处理注解的），一定要写上 @Retention(RetentionPolicy.RUNTIME)。

**注意别和 AOP 里的 `@target` 混淆**

学 AOP 时会碰到小写开头的 `@target(...)`。它是 AspectJ 切入点表达式里的写法，和上面的元注解没有关系：

```java
// 匹配目标类上标注了 @MyLog 的所有方法
@Before("@target(com.hspedu.spring.aop.mylog.MyLog)")
public void before() { ... }
```

- `@Target`（大写 T）：Java 元注解，规定注解能用在哪里。
- `@target(...)`（小写 t）：AspectJ 切入点表达式，按目标类上的注解匹配方法。

> `@MyLog` 结合 AOP 实现日志记录的完整示例见 9.8。

---

## 8. 动态代理（AOP 的底层）

### 8.1 JDK 动态代理三要素

```java
Proxy.newProxyInstance(
    ClassLoader loader,          // 被代理对象的类加载器
    Class<?>[] interfaces,       // 被代理对象实现的接口（JDK 代理基于接口）
    InvocationHandler h          // 调用处理器，核心是 invoke 方法
);
```

```java
InvocationHandler h = new InvocationHandler() {
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        Object result = null;
        try {
            System.out.println("前置通知");                 // 横切关注点
            result = method.invoke(target_obj, args);    // 反射 + 动态绑定 调用目标方法
            System.out.println("返回通知");
        } catch (Exception e) {
            System.out.println("异常通知");
        } finally {
            System.out.println("最终通知");
        }
        return result;
    }
};
```

- 代理对象的**编译类型**是接口（如 `Vehicle`），**运行类型**是 `com.sun.proxy.$Proxy9` 这样的代理类。
- 调用 `proxy.run()` → 进入 `invoke()` → `method.invoke(target, args)` 执行真正对象的方法。
- “动态”体现在：**被代理的对象**和**被调用的方法**都是动态的。
- `invoke` 中的 try / catch / finally 四个位置，正好对应 AOP 的**前置 / 返回 / 异常 / 最终**四种通知。

### 8.2 演进思路

`proxy2`（交通工具：前后打印）→ `aop/proxy`（计算器日志写死在 invoke 里）→ `aop/proxy3`（抽出 `HspAOP.before()/after()` 静态方法，极简 AOP）→ Spring AOP（用注解声明切面，不再自己写代理）。

---

## 9. AOP（AspectJ 注解方式）

### 9.1 开启方式

```xml
<context:component-scan base-package="com.hspedu.spring.aop.aspectj"/>
<aop:aspectj-autoproxy/>   <!-- 开启基于注解的 AOP -->
```

切面类：`@Aspect` + `@Component`。

### 9.2 五种通知

| 注解 | 执行时机 | 对应 invoke 中的位置 |
|---|---|---|
| `@Before` | 目标方法执行前 | try 开头 |
| `@AfterReturning(returning = "res")` | 正常返回后，可拿到返回值 | try 结尾 |
| `@AfterThrowing(throwing = "throwable")` | 发生异常时，可拿到异常 | catch |
| `@After` | 不管是否异常都执行 | finally |
| `@Around` | 包含以上四种，用 `ProceedingJoinPoint` | 整个 try-catch-finally |

- `returning = "res"` 必须和方法参数 `Object res` **同名**；`throwing` 同理。
- 环绕通知**必须调用** `joinPoint.proceed()` 来执行目标方法，并返回结果。

```java
@Around("execution(public float com.hspedu.spring.aop.aspectj.SmartDog.getSum(float, float))")
public Object doAround(ProceedingJoinPoint joinPoint) {
    Object result = null;
    try {
        // 前置
        result = joinPoint.proceed();
        // 返回
    } catch (Throwable t) {
        // 异常
    } finally {
        // 最终
    }
    return result;
}
```

### 9.3 切入点表达式

```
execution(访问修饰符 返回类型 全类名.方法名(形参类型列表))
例：execution(public float com.hspedu.spring.aop.aspectj.SmartDog.getSum(float, float))
```

- 通配：`MyCal.*(int)` 表示 `MyCal` 类中参数为一个 int 的所有方法。
- 切面类和目标类在**同一个包**时，可以省略包名：`execution(public void Car.run())`。
- 可以用 `||` 组合多个表达式。
- **可以切接口的方法**：`execution(public void ...UsbInterface.work())` 会对所有实现类（`Phone`、`Camera`）生效。
- **没有实现接口的类也能被切**（如 `Car`）：此时 Spring 用 **CGLIB** 代理，`car.getClass()` 是 CGLIB 生成的子类。

### 9.4 切入点复用 `@Pointcut`

```java
@Pointcut("execution(public float com.hspedu.spring.aop.aspectj.SmartDog.getSum(float, float))")
public void myPointCut() {}

@Before("myPointCut()")
public void showBeginLog(JoinPoint joinPoint) {...}
```

### 9.5 JoinPoint 常用方法

| 方法 | 作用 |
|---|---|
| `getSignature().getName()` | 目标方法名 |
| `getSignature().getDeclaringType().getSimpleName()` | 目标方法所属类的简单类名 |
| `getSignature().getDeclaringTypeName()` | 目标方法所属类的全类名 |
| `getSignature().getModifiers()` | 方法修饰符（int 值） |
| `getArgs()` | 方法参数数组 |
| `getTarget()` | 被代理的目标对象 |
| `getThis()` | 代理对象自己 |

### 9.6 获取被代理对象的注意点

- 有接口时，要用**接口类型**获取：`ioc.getBean(SmartAnimalable.class)`。
  用实现类 `SmartDog.class` 获取会失败，因为容器中放的是 JDK 代理对象（`$ProxyXX`），它不是 `SmartDog` 类型。

### 9.7 多个切面的执行顺序 `@Order`

- `@Order(value = 1)`：**值越小优先级越高**。
- 执行顺序类似 Filter 链 / 洋葱模型：

```
Order(1).Before → Order(2).Before → 目标方法 → Order(2).AfterReturning/After → Order(1).AfterReturning/After
```

### 9.8 自定义注解 + AOP：`@MyLog` 日志示例

实际开发中常用"自定义注解 + 切面"实现日志、权限、限流等功能：哪个方法加了注解，哪个方法就被增强，业务代码不用改。

**① 定义注解**（`aop/mylog/MyLog.java`）

```java
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)   // 必须是 RUNTIME，切面运行时才能读到
public @interface MyLog {
    String value() default "";        // 日志描述
}
```

**② 写切面**（`aop/mylog/MyLogAspect.java`）

```java
@Aspect
@Component
public class MyLogAspect {
    // @annotation(myLog)：匹配方法上标注了 @MyLog 的方法，并把注解对象绑定到参数 myLog
    @Around("@annotation(myLog)")
    public Object log(ProceedingJoinPoint joinPoint, MyLog myLog) throws Throwable {
        System.out.println("[MyLog] " + myLog.value() + " 开始, 方法=" + joinPoint.getSignature().getName()
                + " 参数=" + Arrays.toString(joinPoint.getArgs()));
        try {
            Object result = joinPoint.proceed();   // 执行目标方法
            System.out.println("[MyLog] " + myLog.value() + " 结束, 返回=" + result);
            return result;
        } catch (Throwable e) {
            System.out.println("[MyLog] " + myLog.value() + " 异常: " + e.getMessage());
            throw e;   // 一定要重新抛出，否则调用方和 @Transactional 感知不到异常
        }
    }
}
```

**③ 使用**（`aop/mylog/OrderService.java`，配置文件 `beans12.xml`：组件扫描 + `<aop:aspectj-autoproxy/>`）

```java
@MyLog("下单")
public String createOrder(int userId, int goodsId) { ... }
```

**运行结果**（`MyLogTest`）：

```
orderService 运行类型=class ...OrderService$$EnhancerBySpringCGLIB$$...   // 没实现接口 → CGLIB 代理
[MyLog] 下单 开始, 方法=createOrder 参数=[1, 100]
  执行业务: 用户1 购买商品100
[MyLog] 下单 结束, 返回=order-1-100 耗时=6ms
  执行业务: 查询订单 order-1-100                                      // 没有 @MyLog，不打印日志
[MyLog] 取消订单 开始, 方法=cancelOrder 参数=[order-1-100]
[MyLog] 取消订单 异常: 订单 order-1-100 已发货, 不能取消                // 异常重新抛出，调用方能捕获
[MyLog] 批量下单 开始, 方法=batchOrder 参数=[2]
  执行业务: 用户2 购买商品1                                            // this 内部调用，createOrder 的日志没打印
  执行业务: 用户2 购买商品2
[MyLog] 批量下单 结束, 返回=null 耗时=0ms
```

**按注解匹配的切入点表达式**

| 表达式 | 匹配规则 |
|---|---|
| `@annotation(MyLog)` | **方法上**标注了 @MyLog 的方法（最常用） |
| `@target(MyLog)` | **运行时目标对象的类上**标注了 @MyLog，则该类的所有方法都匹配 |
| `@within(MyLog)` | **声明方法的类上**标注了 @MyLog，则该类的方法都匹配 |
| `@args(MyLog)` | 方法**参数的类型**上标注了 @MyLog |

- `@annotation(...)` 里写**参数名**（如 `myLog`）时，会按参数类型找注解，并把注解对象传入通知方法；只匹配不读取时写全类名即可：`@annotation(com.hspedu.spring.aop.mylog.MyLog)`。

**注意点**

1. 必须加 `@Retention(RUNTIME)`，否则切面永远匹配不上。
2. 同类内部 `this.xxx()` 调用不经过代理，注解不生效（与 `@Transactional` 失效原因相同，见 12.7）。
3. 环绕通知捕获异常后要重新抛出，否则异常被吞掉。

---

## 10. AOP（XML 配置方式）

切面类就是普通类（不加注解），全部在 XML 中配置：

```xml
<bean class="com.hspedu.spring.aop.xml.SmartAnimalAspect" id="smartAnimalAspect"/>
<bean class="com.hspedu.spring.aop.xml.SmartDog" id="smartDog"/>

<aop:config>
    <aop:pointcut id="myPointCut"
                  expression="execution(public float com.hspedu.spring.aop.xml.SmartDog.getSum(float, float))"/>
    <aop:aspect ref="smartAnimalAspect" order="10">
        <aop:before          method="showBeginLog"      pointcut-ref="myPointCut"/>
        <aop:after-returning method="showSuccessEndLog" pointcut-ref="myPointCut" returning="res"/>
        <aop:after-throwing  method="showExceptionLog"  pointcut-ref="myPointCut" throwing="throwable"/>
        <aop:after           method="showFinallyEndLog" pointcut-ref="myPointCut"/>
        <!-- <aop:around method="..."/> -->
    </aop:aspect>
</aop:config>
```

| 注解方式 | XML 方式 |
|---|---|
| `@Aspect` + `@Component` | `<bean>` + `<aop:aspect ref="">` |
| `@Pointcut` | `<aop:pointcut id="" expression=""/>` |
| `@Before` 等 | `<aop:before method="" pointcut-ref=""/>` 等 |
| `@Order(n)` | `<aop:aspect order="n">` |
| `<aop:aspectj-autoproxy/>` | `<aop:config>` |

---

## 11. JdbcTemplate

### 11.1 配置（`JdbcTemplate_ioc.xml`）

```xml
<context:property-placeholder location="classpath:jdbc.properties"/>

<!-- 数据源 c3p0 -->
<bean class="com.mchange.v2.c3p0.ComboPooledDataSource" id="dataSource">
    <property name="user" value="${jdbc.user}"/>
    <property name="password" value="${jdbc.pwd}"/>
    <property name="driverClass" value="${jdbc.driver}"/>
    <property name="jdbcUrl" value="${jdbc.url}"/>
</bean>

<!-- JdbcTemplate：setter 注入数据源 -->
<bean class="org.springframework.jdbc.core.JdbcTemplate" id="jdbcTemplate">
    <property name="dataSource" ref="dataSource"/>
</bean>

<!-- NamedParameterJdbcTemplate：构造器注入数据源 -->
<bean class="org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate" id="namedParameterJdbcTemplate">
    <constructor-arg name="dataSource" ref="dataSource"/>
</bean>
```

### 11.2 常用 API

| 需求 | API | 返回 |
|---|---|---|
| 执行任意 SQL | `execute(sql)` | void |
| 增 / 删 / 改 | `update(sql, Object... args)` | 受影响行数 int |
| 批量增删改 | `batchUpdate(sql, List<Object[]> batchArgs)` | `int[]`，每条 SQL 的影响行数 |
| 查询单行 → 对象 | `queryForObject(sql, RowMapper<T>, args...)` | T |
| 查询多行 → List | `query(sql, RowMapper<T>, args...)` | `List<T>` |
| 查询单行单列 | `queryForObject(sql, Class<T> requiredType, args...)` | 如 `String.class`、`Float.class` |
| 具名参数（Map） | `namedParameterJdbcTemplate.update(sql, Map<String,?>)` | int |
| 具名参数（对象） | `namedParameterJdbcTemplate.update(sql, new BeanPropertySqlParameterSource(obj))` | int |

```java
// 结果封装成对象：底层反射 + setter，列名要和属性名一致，不一致就用别名
String sql = "SELECT id AS monsterId, NAME, skill FROM monster WHERE id = ?";
RowMapper<Monster> rowMapper = new BeanPropertyRowMapper<>(Monster.class);
Monster monster = jdbcTemplate.queryForObject(sql, rowMapper, 100);

// 具名参数：:name 形式
String sql2 = "INSERT INTO monster VALUES(:monsterId, :name, :skill)";
```

- 使用 `BeanPropertySqlParameterSource` 时，`:xxx` 名字要和对象**属性名**一致。
- 老韩学 API 的技巧：① 先确定 API 名 ② 按 API 组织参数 ③ 理清调用思路 ④ 由一个 API 推测类似 API。

### 11.3 在 DAO 中使用

```java
@Repository
public class MonsterDao {
    @Resource
    private JdbcTemplate jdbcTemplate;
    public void save(Monster monster) {
        jdbcTemplate.update("INSERT INTO monster VALUES(?,?,?)",
                monster.getMonsterId(), monster.getName(), monster.getSkill());
    }
}
```

**为什么 `jdbcTemplate` 要靠注入，而不是自己 `new`？**

- **不注入就是 `null`**：`save()` 靠 `jdbcTemplate.update(...)` 执行 SQL，字段没被赋值，一调用就抛 `NullPointerException`。
- **`JdbcTemplate` 依赖数据源**：它本身连不上数据库，要有配置好驱动、url、账号密码的 `DataSource`（见 11.1）。自己 `new JdbcTemplate()` 就得在每个 DAO 里再建一个数据源，配置分散、多个连接池浪费资源，还用不上 Spring 的声明式事务（事务要求操作用的是容器里同一个 `DataSource`）。
- **IoC / DI 的体现**：容器里只有一个配置好的 `jdbcTemplate` bean，所有 DAO 共用它。DAO 只管写 SQL，不关心连接从哪来。
- **`@Resource` 的查找顺序**：先按名称找（字段名 `jdbcTemplate` → id 为 `jdbcTemplate` 的 bean），找不到再按类型找 `JdbcTemplate`（与 `@Autowired` 的对比见 6.3）。

> ⚠️ 注入只对容器管理的对象生效：`MonsterDao` 要加 `@Repository` 并配置组件扫描（或在 XML 里配成 `<bean>`），并且要通过 `ioc.getBean(MonsterDao.class)` 获取。自己 `new MonsterDao()` 得到的对象不在容器里，`jdbcTemplate` 仍然是 `null`。

---

## 12. 声明式事务

### 12.1 事务概念与两种实现方式

- **为什么需要事务**：以 `buyGoods` 为例，购买商品 = 查价格 → 扣余额 → 减库存。如果扣完余额后减库存失败，没有事务就会出现"钱扣了、货没少"。事务保证这几步**要么全部成功，要么全部回滚**（ACID：原子性、一致性、隔离性、持久性）。
- **编程式事务**：手动写 `conn.setAutoCommit(false)`、`commit()`、`rollback()`，代码侵入性强，而且每个方法都要重复写。
- **声明式事务**：在方法上加 `@Transactional`，由 Spring 通过 AOP 自动完成 begin / commit / rollback，是主流用法。

### 12.2 配置（`tx_ioc.xml`）

```xml
<!-- 1. 数据源 + JdbcTemplate（见第 11 节） -->

<!-- 2. 事务管理器：必须指定数据源，表示对哪个数据源做事务控制 -->
<bean class="org.springframework.jdbc.datasource.DataSourceTransactionManager" id="transactionManager">
    <property name="dataSource" ref="dataSource"/>
</bean>

<!-- 3. 开启基于注解的声明式事务 -->
<tx:annotation-driven transaction-manager="transactionManager"/>
```

> 注意引入的是 `tx` 名称空间（`http://www.springframework.org/schema/tx`），不要选成 cache 的 annotation-driven。

配好后，在 Service 的方法（或类）上加 `@Transactional` 即可。

### 12.3 `@Transactional` 原理

- 标注在方法（或类）上，方法内所有数据库操作作为**一个事务**。
- 底层仍是 **AOP + 动态代理**：
  ```
  调用 goodsService.buyGoodsByTx()
     ↓ 实际调用的是代理对象
  TransactionInterceptor
     → 事务管理器 doBegin()      // 获取连接，setAutoCommit(false)
     → 执行目标方法 buyGoodsByTx()
     → 正常结束：doCommit()
     → 抛出异常：doRollback()
  ```
- 重点：**只有通过代理对象调用，事务才会生效**（失效场景见 12.7）。

### 12.4 事务传播机制 `propagation`

传播属性决定：一个事务方法被另一个事务方法调用时，事务该怎么处理。

| 传播属性 | 含义 | 常用度 |
|---|---|---|
| `REQUIRED`（默认） | 外层有事务就加入，没有就新建 | ★★★ |
| `REQUIRES_NEW` | 总是新建事务，外层事务先挂起 | ★★★ |
| `SUPPORTS` | 外层有事务就加入，没有就以非事务方式运行 | ★ |
| `NOT_SUPPORTED` | 以非事务方式运行，外层事务先挂起 | ★ |
| `MANDATORY` | 外层必须有事务，否则抛异常 | ★ |
| `NEVER` | 外层不能有事务，否则抛异常 | ★ |
| `NESTED` | 嵌套事务（savepoint）：外层回滚它也回滚；它自己回滚不影响外层 | ★ |

示例：`MultiplyService.multiBuyGoodsByTx()`（本身是 `@Transactional`）中依次调用 `buyGoodsByTx` 和 `buyGoodsByTx2`：

| 两个内层方法的传播属性 | `buyGoodsByTx2` 失败时 |
|---|---|
| `REQUIRED` | 两个方法属于同一个整体事务，`buyGoodsByTx` 也会回滚 |
| `REQUIRES_NEW` | 两个事务相互独立，`buyGoodsByTx` 已提交，**不会回滚** |

```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void buyGoodsByTx(int userId, int goodsId, int amount) {
  // ……
}
```

### 12.5 隔离级别 `isolation`

| 隔离级别 | 脏读 | 不可重复读 | 幻读 |
|---|---|---|---|
| `READ_UNCOMMITTED`（读未提交） | 可能 | 可能 | 可能 |
| `READ_COMMITTED`（读已提交） | 不会 | 可能 | 可能 |
| `REPEATABLE_READ`（可重复读，MySQL 默认） | 不会 | 不会 | 可能（InnoDB 基本可避免） |
| `SERIALIZABLE`（串行化） | 不会 | 不会 | 不会 |

- `Isolation.DEFAULT`：使用数据库自己的默认隔离级别，MySQL 下就是 `REPEATABLE_READ`。
- 示例 `buyGoodsByTxISOLATION()`：同一事务内查两次价格，中途在别处修改并提交。`REPEATABLE_READ` 下第二次读到的仍然是旧值；改成 `READ_COMMITTED` 后能读到新值。

### 12.6 其他常用属性（含超时回滚 `timeout`）

| 属性 | 说明 |
|---|---|
| `timeout` | 超时时间（秒），超时就回滚；默认 -1 表示使用数据库默认值 / 不限制 |
| `readOnly` | 只读事务，用于查询方法的优化 |
| `rollbackFor` | 指定哪些异常要回滚，常写 `rollbackFor = Exception.class` |
| `noRollbackFor` | 指定哪些异常不回滚 |

```java
@Transactional(timeout = 2)   // 超过 2 秒则回滚
```

示例 `buyGoodsByTxTimeout()`：方法中 `Thread.sleep(4000)`，超过 2 秒，整个事务回滚（余额不会被扣）。

### 12.7 事务失效的常见场景（面试高频）

1. **同类内部调用**：在同一个类里用 `this.buyGoodsByTx()` 调用，没有经过代理，事务不生效。`MultiplyService` 是注入 `GoodsService` 后再调用，所以事务是生效的。
2. **方法不是 public**：`@Transactional` 默认只对 public 方法生效。
3. **抛出受检异常**：默认只对 `RuntimeException` 和 `Error` 回滚，受检异常（比如 `IOException`）不回滚，需要加 `rollbackFor = Exception.class`。
4. **异常被 try-catch 吞掉**：Spring 感知不到异常，就不会回滚。
5. **类没有被 Spring 管理**：没加 `@Service`，或者不在组件扫描的包里，或者是自己 `new` 出来的对象。
6. **数据库引擎不支持事务**：比如 MySQL 的 MyISAM。

---

## 13. 易错点 & 复习自测

### 易错点（含本项目代码里值得注意的地方）

1. **按类型 getBean / byType 装配**：容器中同类型 bean 只能有一个。
2. **AOP 代理对象要用接口类型获取**，用实现类类型获取 JDK 代理对象会报错。
3. `MyBeanPostProcessor.postProcessBeforeInitialization` 中 `return null`：Spring 5.3 遇到 null 会沿用原 bean，所以没出错，但**规范写法应 `return bean`**。
4. `GoodsService` 中查价格原来写成了 `goodsDao.queryPriceById(userId)`，应传 `goodsId`（测试数据都是 1，所以没暴露）。**已修正**。
5. `HspSpringApplicationContext` 用 `lastIndexOf("\\")` 截取类名，只适用于 Windows 路径；macOS 下要改成 `File.separator` 或 `"/"`。
6. 作业 `Goods2Service.shopping()` 的 `@Transactional` 被注释掉了，此时多表操作**没有事务保护**。
7. 补充（课程外常考）：同一个类中 `this.方法()` 自调用不会经过代理，`@Transactional` / AOP 会**失效**（更多失效场景见 12.7）。
8. `@Transactional` 默认只对 `RuntimeException` 和 `Error` 回滚，受检异常需要 `rollbackFor` 指定。

### 自测题

1. `ApplicationContext` 有哪几种 `getBean` 方式？各有什么限制？
2. 静态工厂和实例工厂拿到的对象，为什么一个 `==` 为 true，一个为 false？
3. 写出带后置处理器的 Bean 生命周期完整顺序。
4. `singleton`、`prototype`、`lazy-init` 分别在什么时候创建对象？
5. `byName` 自动装配是根据什么找 bean 的？
6. `@Autowired` 和 `@Resource` 的装配策略有什么区别？
7. 手写注解版容器的步骤？`Class.forName` 和 `loadClass` 的区别？
8. `Proxy.newProxyInstance` 三个参数分别是什么？代理对象的运行类型是什么？
9. AOP 五种通知分别对应 `invoke` 里的哪个位置？
10. 多个切面时 `@Order` 值越小越先还是越后？执行顺序是怎样的？
11. 没有实现接口的类能被 AOP 切入吗？底层用什么？
12. `JdbcTemplate` 查询单个对象、多个对象、单行单列分别用什么 API？
13. `@Transactional` 底层原理？`REQUIRED` 和 `REQUIRES_NEW` 的区别？
14. MySQL 默认隔离级别是什么？`READ_COMMITTED` 会出现什么现象？

---

## 附：项目文件对照表

| 知识点 | 配置文件 | 主要代码 |
|---|---|---|
| XML 配置 bean / 工厂 / 继承 / 作用域 / 生命周期 | `beans.xml` | `test/SpringBeanTest.java`、`bean/`、`factory/` |
| 后置处理器 | `beans02.xml` | `bean/MyBeanPostProcessor.java` |
| 生命周期顺序 / `@PostConstruct` / `@PreDestroy` | `beans13.xml` | `lifecycle/` |
| 自动装配 / 属性文件 | `beans03.xml`、`my.properties` | `service/OrderService`、`web/OrderAction` |
| SpEL | `beans04.xml` | `bean/SpELBean.java` |
| 注解 + 组件扫描 | `beans05.xml`、`beans06.xml` | `component/` |
| 泛型依赖注入 | `beans07.xml` | `depinjection/` |
| 手写容器 | `beans.xml` | `hspapplicationcontext/`、`annotation/` |
| 动态代理 | — | `proxy2/`、`aop/proxy/`、`aop/proxy3/` |
| AOP 注解 | `beans08.xml`、`beans10.xml` | `aop/aspectj/`、`aop/homework/` |
| 自定义注解 + AOP（@MyLog） | `beans12.xml` | `aop/mylog/` |
| AOP XML | `beans09.xml`、`beans11.xml` | `aop/xml/`、`aop/homework/xml/` |
| JdbcTemplate | `JdbcTemplate_ioc.xml`、`jdbc.properties` | `test/JdbcTemplateTest.java`、`jdbctemplate/dao/` |
| 声明式事务 | `tx_ioc.xml`、`shopping_ioc.xml` | `tx/` |
