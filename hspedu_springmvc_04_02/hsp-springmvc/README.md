# 手写 SpringMVC（HspSpringMVC）学习笔记

> 本项目是韩顺平 SpringMVC 课程中的**手写 SpringMVC 底层机制**实战。目标不是做一个能用的框架，而是**用 Java 基础知识（Servlet + 注解 + 反射 + IO + 集合 + dom4j 解析 XML + Jackson）亲手实现 SpringMVC 最核心的流程**：
>
> **Tomcat 启动 → 创建前端控制器 → 读取配置文件 → 扫描包 → 反射创建 Controller/Service 放入 IoC 容器 → 依赖注入 → 建立 url 与方法的映射 → 请求到来时按 url 找方法 → 封装参数 → 反射调用 → 解析返回值（转发/重定向/JSON）**
>
> 与本目录下的 `springmvc`（使用篇）配套：那边学"怎么用"，这里学"为什么能这样用"。
>
> 实现按任务递进：
>
> | 任务 | 内容 | 对应类 |
> | --- | --- | --- |
> | 1 | 自定义前端控制器 HspDispatcherServlet | `servlet/HspDispatcherServlet` |
> | 2 | 自定义注解 @Controller、@RequestMapping，解析配置文件得到要扫描的包 | `annotation/*`、`xml/XMLParser` |
> | 3 | 扫描包，反射创建 Controller 放入 IoC 容器 | `context/HspWebApplicationContext` |
> | 4 | 建立 url → 控制器方法的映射 HandlerMapping | `handler/HspHandler` |
> | 5 | 完成请求分发，反射调用目标方法 | `HspDispatcherServlet.executeDispatch` |
> | 6 | 动态获取 spring 配置文件（web.xml 的 contextConfigLocation） | `HspDispatcherServlet.init` |
> | 7 | 自定义 @Service，把 Service 注入容器 | `annotation/Service` |
> | 8 | 自定义 @AutoWired，完成属性自动装配 | `annotation/AutoWired` |
> | 9 | 自定义 @RequestParam，封装请求参数 | `annotation/RequestParam` |
> | 10 | 视图解析：forward / redirect | `executeDispatch` 返回值处理 |
> | 11 | 自定义 @ResponseBody，返回 JSON | `annotation/ResponseBody` + Jackson |

---

## 目录

1. [项目结构与运行方式](#1-项目结构与运行方式)
2. [pom.xml 中的依赖和编译参数](#2-pomxml-中的依赖和编译参数)
3. [整体架构：手写版组件与原生 SpringMVC 的对应关系](#3-整体架构手写版组件与原生-springmvc-的对应关系)
4. [任务 1：自定义前端控制器 HspDispatcherServlet](#4-任务-1自定义前端控制器-hspdispatcherservlet)
5. [任务 2：自定义注解与 XMLParser 解析配置文件](#5-任务-2自定义注解与-xmlparser-解析配置文件)
6. [任务 3：扫描包并反射创建对象放入 IoC 容器](#6-任务-3扫描包并反射创建对象放入-ioc-容器)
7. [任务 4：url 与控制器方法的映射 HspHandler](#7-任务-4url-与控制器方法的映射-hsphandler)
8. [任务 5：请求分发与反射调用](#8-任务-5请求分发与反射调用)
9. [任务 6：动态读取 contextConfigLocation](#9-任务-6动态读取-contextconfiglocation)
10. [任务 7：@Service 注入容器](#10-任务-7service-注入容器)
11. [任务 8：@AutoWired 自动装配](#11-任务-8autowired-自动装配)
12. [任务 9：@RequestParam 与请求参数封装](#12-任务-9requestparam-与请求参数封装)
13. [任务 10：视图解析 forward / redirect](#13-任务-10视图解析-forward--redirect)
14. [任务 11：@ResponseBody 返回 JSON](#14-任务-11responsebody-返回-json)
15. [一次完整请求的执行流程](#15-一次完整请求的执行流程)
16. [手写版 vs 原生 SpringMVC](#16-手写版-vs-原生-springmvc)
17. [源码中的问题与改进方向](#17-源码中的问题与改进方向)
18. [面试重点](#面试重点)

---

## 1. 项目结构与运行方式

Maven Web 项目（`packaging` 为 `war`）。

```text
hsp-springmvc
├── pom.xml
└── src
    ├── main
    │   ├── java/com/hspedu
    │   │   ├── hspspringmvc                     # ===== 手写的"框架"部分 =====
    │   │   │   ├── annotation                   # @Controller @Service @RequestMapping
    │   │   │   │                                # @RequestParam @AutoWired @ResponseBody
    │   │   │   ├── xml/XMLParser.java           # dom4j 解析 hspspringmvc.xml
    │   │   │   ├── context/HspWebApplicationContext.java   # 自己的 Spring 容器
    │   │   │   ├── handler/HspHandler.java      # url ↔ 控制器方法 的映射对象
    │   │   │   └── servlet/HspDispatcherServlet.java       # 前端控制器
    │   │   ├── controller                       # ===== 用框架写的"业务"部分 =====
    │   │   │   ├── MonsterController.java
    │   │   │   ├── OrderController.java
    │   │   │   └── xx/GoodsController.java      # 验证子包递归扫描
    │   │   ├── service
    │   │   │   ├── MonsterService.java
    │   │   │   └── impl/MonsterServiceImpl.java
    │   │   ├── entity/Monster.java
    │   │   └── HspTest.java                     # Jackson 把 List 转 JSON 的小测试
    │   ├── resources/hspspringmvc.xml           # 自己的 spring 配置文件
    │   └── webapp
    │       ├── WEB-INF/web.xml
    │       ├── login.jsp login_ok.jsp login_error.jsp
    │       └── index.jsp
    └── test/java/com/hspedu/test/HspSpringMVCTest.java   # 测试 XMLParser
```

运行：IDEA 配置 Tomcat，部署 `hsp-springmvc:war exploded`，**Application context 设为 `/`**（原因见第 8.1 节），启动后访问：

| url | 效果 |
| --- | --- |
| `/monster/list` | 表格显示妖怪列表 |
| `/monster/find?name=精` | 按名字模糊查询 |
| `/order/list`、`/order/add` | 订单信息 |
| `/login.jsp` → 提交到 `/monster/login` | 输入"白骨精"登录成功，其他失败 |
| `/monster/list/json` | 返回妖怪列表的 JSON |
| 不存在的路径 | 显示 `404 NOT FOUND` |

---

## 2. pom.xml 中的依赖和编译参数

```xml
<!-- 原生 Servlet，provided：编译时用，打包不带上，运行时用 Tomcat 自带的，防止版本冲突 -->
<dependency>
    <groupId>javax.servlet</groupId>
    <artifactId>javax.servlet-api</artifactId>
    <version>3.1.0</version>
    <scope>provided</scope>
</dependency>

<!-- dom4j：解析 XML 配置文件 -->
<dependency>
    <groupId>dom4j</groupId>
    <artifactId>dom4j</artifactId>
    <version>1.6.1</version>
</dependency>

<!-- commons-lang3：常用工具类 -->
<dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-lang3</artifactId>
    <version>3.5</version>
</dependency>

<!-- jackson：对象 ↔ JSON -->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
    <version>2.12.4</version>
</dependency>
```

### 2.1 scope 的含义

| scope | 编译 | 测试 | 打包/运行 | 例子 |
| --- | --- | --- | --- | --- |
| `compile`（默认） | ✔ | ✔ | ✔ | dom4j、jackson |
| `provided` | ✔ | ✔ | ✘（由容器提供） | servlet-api |
| `test` | ✘ | ✔ | ✘ | junit |

### 2.2 `-parameters` 编译参数

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <compilerArgs>
            <arg>-parameters</arg>
        </compilerArgs>
    </configuration>
</plugin>
```

默认情况下 `.class` 文件不保存方法的形参名，反射 `parameter.getName()` 得到的是 `arg0, arg1, arg2...`。Java 8 加了 `-parameters` 编译选项，会把真实形参名写进字节码。**任务 9 按形参名匹配请求参数时必须靠它**。

> 如果用 IDEA 自带的构建（而不是 Maven）编译，也要在 *Settings → Build → Compiler → Java Compiler → Additional command line parameters* 中加上 `-parameters`，并 rebuild。

---

## 3. 整体架构：手写版组件与原生 SpringMVC 的对应关系

| 手写版 | 原生 SpringMVC | 作用 |
| --- | --- | --- |
| `HspDispatcherServlet` | `DispatcherServlet` | 前端控制器，接管所有请求并分发 |
| `hspspringmvc.xml` | `applicationContext-mvc.xml` / `xxx-servlet.xml` | 配置要扫描的包 |
| `XMLParser` | Spring 的 XML BeanDefinitionReader | 解析配置文件 |
| `HspWebApplicationContext` | `WebApplicationContext` | IoC 容器 |
| `ioc`（`ConcurrentHashMap`） | 单例池 `singletonObjects` | 保存 bean |
| `HspHandler` | `HandlerMethod` | 记录 url、控制器对象、方法 |
| `handlerList` + `getHspHandler()` | `HandlerMapping` | 根据请求找到 Handler |
| `executeDispatch()` 中的参数封装 + `method.invoke` | `HandlerAdapter` | 封装参数、反射调用目标方法 |
| 解析 `forward:` / `redirect:` | `ViewResolver` + `View` | 视图解析和渲染 |
| `@ResponseBody` + `ObjectMapper` | `HttpMessageConverter` | 返回 JSON |

核心思想就一句话：**注解只是标记，真正干活的是反射**。框架在启动时用反射读注解、建对象、建映射；请求时用反射调方法。

---

## 4. 任务 1：自定义前端控制器 HspDispatcherServlet

```java
public class HspDispatcherServlet extends HttpServlet {

    private List<HspHandler> handlerList = new ArrayList<>();   // url 映射
    HspWebApplicationContext hspWebApplicationContext = null;  // 自己的 spring 容器

    @Override
    public void init(ServletConfig servletConfig) throws ServletException {
        String configLocation = servletConfig.getInitParameter("contextConfigLocation");
        hspWebApplicationContext = new HspWebApplicationContext(configLocation);
        hspWebApplicationContext.init();   // 扫描、创建 bean、依赖注入
        initHandlerMapping();              // 建立 url → 方法 映射
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) ... {
        doPost(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) ... {
        executeDispatch(req, resp);        // 分发请求
    }
}
```

`web.xml`：

```xml
<servlet>
    <servlet-name>HspDispatcherServlet</servlet-name>
    <servlet-class>com.hspedu.hspspringmvc.servlet.HspDispatcherServlet</servlet-class>
    <init-param>
        <param-name>contextConfigLocation</param-name>
        <param-value>classpath:hspspringmvc.xml</param-value>
    </init-param>
    <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
    <servlet-name>HspDispatcherServlet</servlet-name>
    <url-pattern>/</url-pattern>
</servlet-mapping>
```

知识点：

- **前端控制器本质就是一个 Servlet**，继承 `HttpServlet`，复用 JavaWeb 学过的 Servlet 生命周期：
  - `init()`：只执行一次，用来初始化容器和映射，相当于框架的"启动"。
  - `service()` → `doGet/doPost`：每个请求执行一次，负责分发。
- `<load-on-startup>1</load-on-startup>`：Tomcat 启动时就创建该 Servlet 并调用 `init()`，容器提前初始化好。
- `<url-pattern>/</url-pattern>`：拦截所有请求（除 jsp），所以所有 url 都会进入 `doPost`。
- **注意**：这里重写的是带参的 `init(ServletConfig)`，没有调用 `super.init(servletConfig)`，所以之后在 Servlet 中调用 `getServletConfig()` / `getServletContext()` 会得到 null。规范写法是重写无参 `init()`，或在第一行调用 `super.init(servletConfig)`。

---

## 5. 任务 2：自定义注解与 XMLParser 解析配置文件

### 5.1 六个自定义注解

```java
@Target(ElementType.TYPE)       @Retention(RetentionPolicy.RUNTIME)
public @interface Controller   { String value() default ""; }

@Target(ElementType.TYPE)       @Retention(RetentionPolicy.RUNTIME)
public @interface Service      { String value() default ""; }

@Target(ElementType.METHOD)     @Retention(RetentionPolicy.RUNTIME)
public @interface RequestMapping { String value() default ""; }

@Target(ElementType.FIELD)      @Retention(RetentionPolicy.RUNTIME)
public @interface AutoWired    { String value() default ""; }

@Target(ElementType.PARAMETER)  @Retention(RetentionPolicy.RUNTIME)
public @interface RequestParam { String value() default ""; }

@Target(ElementType.METHOD)     @Retention(RetentionPolicy.RUNTIME)
public @interface ResponseBody { }
```

注解基础回顾：

| 元注解 | 作用 | 本项目用法 |
| --- | --- | --- |
| `@Target` | 注解能标在哪里 | `TYPE` 类、`METHOD` 方法、`FIELD` 属性、`PARAMETER` 形参 |
| `@Retention` | 注解保留到什么阶段 | 必须是 **`RUNTIME`**，否则运行时反射读不到 |
| `@Documented` | 生成 javadoc 时保留 | 无实际作用 |

- 注解中只有一个名为 `value` 的属性时，使用时可以省略 `value =`，如 `@RequestMapping("/monster/login")`。
- `default ""` 让属性可以不写；框架代码里用 `"".equals(value)` 判断用户是否指定了值。

### 5.2 配置文件 hspspringmvc.xml

```xml
<beans>
    <component-scan base-package="com.hspedu.controller,com.hspedu.service"/>
</beans>
```

模仿 Spring 的 `<context:component-scan>`，多个包用逗号分隔。

### 5.3 XMLParser：用 dom4j 读取 base-package

```java
public static String getBasePackage(String xmlFile) {
    SAXReader saxReader = new SAXReader();
    // 从类路径加载配置文件
    InputStream inputStream = XMLParser.class.getClassLoader().getResourceAsStream(xmlFile);
    Document document = saxReader.read(inputStream);
    Element rootElement = document.getRootElement();               // <beans>
    Element componentScanElement = rootElement.element("component-scan");
    Attribute attribute = componentScanElement.attribute("base-package");
    return attribute.getText();   // "com.hspedu.controller,com.hspedu.service"
}
```

- dom4j 解析步骤：`SAXReader` → `read()` 得到 `Document` → `getRootElement()` → `element("子元素名")` → `attribute("属性名")` → `getText()`。
- `ClassLoader.getResourceAsStream("hspspringmvc.xml")` 从**类路径根目录**找文件。`src/main/resources` 下的文件编译后在 `WEB-INF/classes/` 下，即类路径根目录。
- `HspSpringMVCTest.readXML()` 用 JUnit 测试这个方法，确认能解析出包名。

---

## 6. 任务 3：扫描包并反射创建对象放入 IoC 容器

`HspWebApplicationContext` 就是自己的 Spring 容器：

```java
public class HspWebApplicationContext {
    private List<String> classFullPathList = new ArrayList<>();          // 扫描到的类全路径
    public ConcurrentHashMap<String, Object> ioc = new ConcurrentHashMap<>();  // IoC 容器

    public void init() {
        String basePackage = XMLParser.getBasePackage(configLocation.split(":")[1]);
        String[] basePackages = basePackage.split(",");
        for (String pack : basePackages) {
            scanPackage(pack);        // 1. 扫描
        }
        executeInstance();            // 2. 反射创建对象放入 ioc
        executeAutoWired();           // 3. 依赖注入
    }
}
```

### 6.1 scanPackage：递归扫描包

```java
public void scanPackage(String pack) {
    // "com.hspedu.controller" → "/com/hspedu/controller" → 得到磁盘上的绝对路径
    URL url = this.getClass().getClassLoader().getResource("/" + pack.replaceAll("\\.", "/"));
    String path = url.getFile();
    File dir = new File(path);            // 在 IO 中，目录也是 File
    for (File f : dir.listFiles()) {
        if (f.isDirectory()) {
            scanPackage(pack + "." + f.getName());       // 子包：递归
        } else {
            String classFullPath = pack + "." + f.getName().replaceAll(".class", "");
            classFullPathList.add(classFullPath);        // com.hspedu.controller.MonsterController
        }
    }
}
```

要点：

- **包名 → 路径**：`replaceAll("\\.", "/")`。`replaceAll` 的第一个参数是**正则**，`.` 在正则中表示任意字符，所以要转义为 `\\.`。
- **类加载器的 `getResource`** 能拿到类路径下资源的真实磁盘路径，比如 `.../target/hsp-springmvc/WEB-INF/classes/com/hspedu/controller`。
- **递归**处理子包：`controller/xx/GoodsController` 就是用来验证递归扫描的。
- 此时只是收集类的全路径字符串，**是否要放入容器留到下一步判断**（扫描到的可能不是 `.class`，也可能没有注解）。
- **必须启动 Tomcat 测试，不能用 JUnit**：路径前面加了 `/`，Tomcat 的 `WebappClassLoader` 能处理，但普通的 `AppClassLoader` 对以 `/` 开头的资源名返回 null，于是 `url.getFile()` 空指针。

### 6.2 executeInstance：反射创建 Controller

```java
for (String classFullPath : classFullPathList) {
    Class<?> clazz = Class.forName(classFullPath);
    if (clazz.isAnnotationPresent(Controller.class)) {
        // 类名首字母小写作为 beanName：MonsterController → monsterController
        String beanName = clazz.getSimpleName().substring(0, 1).toLowerCase()
                        + clazz.getSimpleName().substring(1);
        ioc.put(beanName, clazz.newInstance());
    } else if (clazz.isAnnotationPresent(Service.class)) {
        ... // 见任务 7
    }
}
```

反射知识点：

| API | 作用 |
| --- | --- |
| `Class.forName("全类名")` | 加载类，得到 Class 对象 |
| `clazz.isAnnotationPresent(Xxx.class)` | 判断类上是否有某注解 |
| `clazz.getAnnotation(Xxx.class)` | 取得注解对象，进而读取属性值 |
| `clazz.newInstance()` | 调用无参构造器创建对象（Java 9 后推荐 `getDeclaredConstructor().newInstance()`） |
| `clazz.getSimpleName()` | 简单类名，不含包名 |

- 容器用 `ConcurrentHashMap`：线程安全，Spring 的单例池也是用它。
- **beanName 默认是类名首字母小写**，与 Spring 的默认规则一致。

---

## 7. 任务 4：url 与控制器方法的映射 HspHandler

### 7.1 HspHandler：一个映射关系

```java
public class HspHandler {
    private String url;          // "/monster/list"
    private Object controller;   // MonsterController 对象
    private Method method;       // listMonster 方法
}
```

反射调用一个方法需要两样东西：**方法对象 `Method`** 和 **调用它的对象 `controller`**，再加上 url 用于匹配，就组成了一个 Handler。对应原生 SpringMVC 的 `HandlerMethod`。

### 7.2 initHandlerMapping：遍历容器建立映射

```java
private void initHandlerMapping() {
    if (hspWebApplicationContext.ioc.isEmpty()) return;
    for (Map.Entry<String, Object> entry : hspWebApplicationContext.ioc.entrySet()) {
        Class<?> clazz = entry.getValue().getClass();
        if (clazz.isAnnotationPresent(Controller.class)) {               // 只处理 Controller
            for (Method declaredMethod : clazz.getDeclaredMethods()) {
                if (declaredMethod.isAnnotationPresent(RequestMapping.class)) {
                    String url = declaredMethod.getAnnotation(RequestMapping.class).value();
                    handlerList.add(new HspHandler(url, entry.getValue(), declaredMethod));
                }
            }
        }
    }
}
```

- `getDeclaredMethods()`：本类声明的所有方法（含 private，不含继承的）；`getMethods()`：所有 public 方法（含继承的）。
- Map 遍历：`entrySet()` + `Map.Entry`。
- 启动时控制台输出 `handlerList初始化的结果=...`，可以检查映射是否正确。

---

## 8. 任务 5：请求分发与反射调用

### 8.1 getHspHandler：按 uri 找 Handler

```java
private HspHandler getHspHandler(HttpServletRequest request) {
    String requestURI = request.getRequestURI();   // 例如 /monster/list
    for (HspHandler hspHandler : handlerList) {
        if (requestURI.equals(hspHandler.getUrl())) {
            return hspHandler;
        }
    }
    return null;
}
```

**工程路径问题**：`getRequestURI()` 返回的是**带工程路径**的 uri，如 `/springmvc/monster/list`，而注解里保存的是 `/monster/list`，两者对不上。两种解决方案：

1. 简单：Tomcat 部署时把 Application context 配置为 `/`，uri 就不带工程路径（本项目采用）。
2. 规范：建立映射时把 url 拼上 `getServletContext().getContextPath()`；或者匹配时先把 uri 中的 contextPath 去掉。

### 8.2 executeDispatch：反射调用目标方法

```java
HspHandler hspHandler = getHspHandler(request);
if (null == hspHandler) {
    response.getWriter().print("<h1>404 NOT FOUND</h1>");
} else {
    hspHandler.getMethod().invoke(hspHandler.getController(), request, response);
}
```

- 最初版本目标方法固定是 `m(HttpServletRequest, HttpServletResponse)`，直接把 request、response 传进去即可。
- `Method.invoke(Object obj, Object... args)`：第一个参数是调用方法的对象，后面是可变参数（**可以直接传一个 `Object[]`**），这是任务 9 封装参数数组的基础。
- 控制器方法里通过 `response.setContentType("text/html;charset=utf-8")` + `getWriter().write(...)` 输出 HTML，和原生 Servlet 一样。

---

## 9. 任务 6：动态读取 contextConfigLocation

最初 `HspWebApplicationContext.init()` 中配置文件名是写死的 `"hspspringmvc.xml"`。改进为从 web.xml 读取：

```java
// HspDispatcherServlet.init
String configLocation = servletConfig.getInitParameter("contextConfigLocation"); // "classpath:hspspringmvc.xml"
hspWebApplicationContext = new HspWebApplicationContext(configLocation);

// HspWebApplicationContext.init
String basePackage = XMLParser.getBasePackage(configLocation.split(":")[1]);     // "hspspringmvc.xml"
```

- `ServletConfig.getInitParameter()` 读取 `<servlet>` 中的 `<init-param>`，JavaWeb 中学过。
- `split(":")[1]` 去掉 `classpath:` 前缀。
- 容器通过**构造器传入配置文件位置**，不再依赖固定名字，这就是"做活"。

---

## 10. 任务 7：@Service 注入容器

```java
@Service
public class MonsterServiceImpl implements MonsterService { ... }
```

```java
else if (clazz.isAnnotationPresent(Service.class)) {
    Service serviceAnnotation = clazz.getAnnotation(Service.class);
    String beanName = serviceAnnotation.value();
    if ("".equals(beanName)) {
        // 没有指定 value：用每个接口名首字母小写作为 beanName
        Class<?>[] interfaces = clazz.getInterfaces();
        Object instance = clazz.newInstance();
        for (Class<?> anInterface : interfaces) {
            String beanName2 = anInterface.getSimpleName().substring(0, 1).toLowerCase()
                             + anInterface.getSimpleName().substring(1);
            ioc.put(beanName2, instance);            // monsterService → MonsterServiceImpl 对象
        }
    } else {
        ioc.put(beanName, clazz.newInstance());      // 指定了 value 就用 value
    }
}
```

要点：

- `@Service("xxx")` 指定了名字就用指定的名字。
- 没指定时，**按实现的接口名（首字母小写）注入**，`MonsterServiceImpl` 实现了 `MonsterService`，所以 key 是 `monsterService`。
- 实现多个接口时，**同一个对象**以多个名字放入容器（先 `newInstance()` 一次，再循环 put），保证是单例。
- `clazz.getInterfaces()` 得到类直接实现的接口数组。
- 课后作业：同时按类名首字母小写（`monsterServiceImpl`）也注入一份。

---

## 11. 任务 8：@AutoWired 自动装配

```java
@Controller
public class MonsterController {
    @AutoWired
    private MonsterService monsterService;
}
```

```java
public void executeAutoWired() {
    for (Map.Entry<String, Object> entry : ioc.entrySet()) {
        Object bean = entry.getValue();
        for (Field declaredField : bean.getClass().getDeclaredFields()) {
            if (declaredField.isAnnotationPresent(AutoWired.class)) {
                String beanName = declaredField.getAnnotation(AutoWired.class).value();
                if ("".equals(beanName)) {
                    // 没指定 value：用字段类型的简单名首字母小写
                    Class<?> type = declaredField.getType();     // MonsterService
                    beanName = type.getSimpleName().substring(0, 1).toLowerCase()
                             + type.getSimpleName().substring(1); // monsterService
                }
                if (null == ioc.get(beanName)) {
                    throw new RuntimeException("ioc容器中, 不存在你要装配的bean");
                }
                declaredField.setAccessible(true);               // 暴力破解 private
                declaredField.set(bean, ioc.get(beanName));
            }
        }
    }
}
```

要点：

- **必须在所有 bean 都创建完之后再装配**，否则要注入的 bean 可能还没放入容器，所以 `init()` 中是先 `executeInstance()` 再 `executeAutoWired()`。
- 默认按**字段类型名首字母小写**查找 bean，正好与任务 7 中"按接口名注入"对应：字段类型是接口 `MonsterService` → 找 `monsterService`。
- 反射操作属性：`getDeclaredFields()` → `isAnnotationPresent` → `setAccessible(true)` → `field.set(对象, 值)`。
- private 属性必须 `setAccessible(true)`，否则 `IllegalAccessException`。
- 找不到 bean 时直接抛异常，与 Spring 中 `@Autowired` 默认 `required=true` 的行为一致。
- 装配好后，`MonsterController.listMonster()` 就能调用 `monsterService.listMonster()` 了（不装配会空指针）。

---

## 12. 任务 9：@RequestParam 与请求参数封装

目标：让目标方法支持这样的形参：

```java
@RequestMapping(value = "/monster/find")
public void findMonsterByName(HttpServletRequest request, HttpServletResponse response, String name)

// 或
public void findMonsterByName(HttpServletRequest request, HttpServletResponse response,
                              @RequestParam("name") String mName)
```

核心思路：**根据目标方法的形参信息，构造一个实参数组 `Object[] params`，再 `method.invoke(controller, params)`**。实参在数组中的位置必须与形参一一对应。

### 12.1 第一步：按类型填充 request / response

```java
Class<?>[] parameterTypes = hspHandler.getMethod().getParameterTypes();
Object[] params = new Object[parameterTypes.length];
for (int i = 0; i < parameterTypes.length; i++) {
    Class<?> parameterType = parameterTypes[i];
    if ("HttpServletRequest".equals(parameterType.getSimpleName())) {
        params[i] = request;
    } else if ("HttpServletResponse".equals(parameterType.getSimpleName())) {
        params[i] = response;
    }
}
```

原生 SpringMVC 是**按类型**匹配的（如 `HttpServletRequest.class.isAssignableFrom(type)`），这里简化成按简单类名匹配。

### 12.2 第二步：把 http 请求参数填充到对应位置

```java
request.setCharacterEncoding("utf-8");          // 处理 POST 中文乱码
Map<String, String[]> parameterMap = request.getParameterMap();
for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
    String name = entry.getKey();               // 请求参数名
    String value = entry.getValue()[0];         // 只考虑单值
    // ① 先找有没有 @RequestParam("name") 的形参
    int index = getIndexRequestParameterIndex(hspHandler.getMethod(), name);
    if (index != -1) {
        params[index] = value;
    } else {
        // ② 没有注解，就按形参名匹配
        List<String> parameterNames = getParameterNames(hspHandler.getMethod());
        for (int i = 0; i < parameterNames.size(); i++) {
            if (name.equals(parameterNames.get(i))) {
                params[i] = value;
                break;
            }
        }
    }
}
```

- `request.getParameterMap()` 返回 `Map<String, String[]>`：值是数组，因为同名参数可以有多个值（如 checkbox：`hobby=打篮球&hobby=喝酒`）。这里简化只取 `[0]`。
- `setCharacterEncoding` 必须在第一次读取参数前调用。

### 12.3 按 @RequestParam 找形参位置

```java
public int getIndexRequestParameterIndex(Method method, String name) {
    Parameter[] parameters = method.getParameters();
    for (int i = 0; i < parameters.length; i++) {
        Parameter parameter = parameters[i];
        if (parameter.isAnnotationPresent(RequestParam.class)) {
            String value = parameter.getAnnotation(RequestParam.class).value();
            if (name.equals(value)) {
                return i;
            }
        }
    }
    return -1;
}
```

`java.lang.reflect.Parameter`（Java 8 新增）表示方法的一个形参，可以读形参上的注解、类型、名字。

### 12.4 按形参名匹配

```java
public List<String> getParameterNames(Method method) {
    List<String> parametersList = new ArrayList<>();
    for (Parameter parameter : method.getParameters()) {
        parametersList.add(parameter.getName());
    }
    return parametersList;
}
```

**默认 `parameter.getName()` 得到的是 `arg0, arg1...`**，必须加上 `-parameters` 编译参数（见第 2.2 节）才能拿到真实形参名 `name`、`mName`。原生 SpringMVC 早期是用 ASM 读取字节码中的局部变量表来获得参数名的。

### 12.5 匹配优先级

1. 形参类型是 `HttpServletRequest` / `HttpServletResponse` → 直接填入。
2. 请求参数名与某个形参的 `@RequestParam` 的 value 相同 → 填到该位置。
3. 否则与某个形参名相同 → 填到该位置。
4. 都不匹配 → 该位置为 `null`。

---

## 13. 任务 10：视图解析 forward / redirect

```java
@RequestMapping("/monster/login")
public String login(HttpServletRequest request, HttpServletResponse response, String mName) {
    request.setAttribute("mName", mName);
    if (monsterService.login(mName)) {
        return "/login_ok.jsp";                  // 默认转发
        // return "forward:/login_ok.jsp";
        // return "redirect:/login_ok.jsp";
    } else {
        return "forward:/login_error.jsp";
    }
}
```

反射调用后解析返回值：

```java
Object result = hspHandler.getMethod().invoke(hspHandler.getController(), params);

if (result instanceof String) {
    String viewName = (String) result;
    if (viewName.contains(":")) {
        String viewType = viewName.split(":")[0];     // forward | redirect
        String viewPage = viewName.split(":")[1];     // /login_ok.jsp
        if ("forward".equals(viewType)) {
            request.getRequestDispatcher(viewPage).forward(request, response);
        } else if ("redirect".equals(viewType)) {
            response.sendRedirect(viewPage);
        }
    } else {
        request.getRequestDispatcher(viewName).forward(request, response);   // 默认转发
    }
}
```

要点：

- **方法的返回值会回到框架中反射调用的位置**（`invoke` 的返回值），框架拿到后决定怎么处理，这就是视图解析的本质。
- 转发与重定向的区别（JavaWeb 回顾）：

  | 对比点 | 请求转发 forward | 重定向 redirect |
  | --- | --- | --- |
  | 发生在 | 服务器内部 | 浏览器重新发请求 |
  | 浏览器地址栏 | 不变 | 变成新地址 |
  | 请求次数 | 1 次 | 2 次 |
  | request 域数据 | 共享 | 丢失 |
  | 能否访问 WEB-INF | 能 | 不能 |
  | 路径中的 `/` | 代表工程根目录 | 代表服务器根目录（要自己带工程路径） |

- 所以 `redirect:/login_ok.jsp` 时页面上 `${requestScope.mName}` 取不到值，forward 则可以。
- 原生 SpringMVC 中这部分由 `ViewResolver` 和 `View` 完成，还会处理前缀后缀，并且 `redirect:` 会自动补上工程路径。

---

## 14. 任务 11：@ResponseBody 返回 JSON

```java
@RequestMapping("/monster/list/json")
@ResponseBody
public List<Monster> listMonsterByJson(HttpServletRequest request, HttpServletResponse response) {
    return monsterService.listMonster();
}
```

```java
else if (result instanceof ArrayList) {
    Method method = hspHandler.getMethod();
    if (method.isAnnotationPresent(ResponseBody.class)) {
        ObjectMapper objectMapper = new ObjectMapper();
        String resultJson = objectMapper.writeValueAsString(result);
        response.setContentType("text/html;charset=utf-8");
        PrintWriter writer = response.getWriter();
        writer.write(resultJson);
        writer.flush();
        writer.close();
    }
}
```

- 判断目标方法上有 `@ResponseBody`，就不走视图跳转，而是把返回值转成 JSON 写进响应体。
- Jackson 的 `ObjectMapper`：
  - `writeValueAsString(obj)`：Java 对象 / 集合 → JSON 字符串（依赖 getter）。
  - `readValue(json, Xxx.class)`：JSON → Java 对象（依赖无参构造器和 setter）。
- `HspTest.java` 单独测试了 `List<Monster>` 转 JSON：
  ```text
  [{"id":100,"name":"牛魔王","skill":"芭蕉扇","age":400},{"id":200,"name":"老猫妖怪","skill":"抓老鼠","age":200}]
  ```
- 原生 SpringMVC 用 `HttpMessageConverter` 完成这件事，支持任意返回类型，并根据请求的 `Accept` 选择格式。

---

## 15. 一次完整请求的执行流程

以 `GET /monster/find?name=精` 为例：

```text
【Tomcat 启动阶段】
web.xml: load-on-startup=1
  └─ HspDispatcherServlet.init(servletConfig)
       ├─ 读 contextConfigLocation = "classpath:hspspringmvc.xml"
       ├─ new HspWebApplicationContext(configLocation).init()
       │    ├─ XMLParser 解析出 "com.hspedu.controller,com.hspedu.service"
       │    ├─ scanPackage() 递归扫描 → classFullPathList
       │    ├─ executeInstance()
       │    │     monsterController / orderController / goodsController → @Controller
       │    │     monsterService → MonsterServiceImpl 对象（@Service，按接口名）
       │    └─ executeAutoWired()  MonsterController.monsterService ← ioc.get("monsterService")
       └─ initHandlerMapping()
             /monster/list, /monster/find, /monster/login, /monster/list/json,
             /order/list, /order/add → handlerList

【请求阶段】
浏览器 GET /monster/find?name=精
  └─ HspDispatcherServlet.doGet → doPost → executeDispatch
       ├─ getHspHandler(): uri 匹配到 HspHandler(/monster/find, monsterController, findMonsterByName)
       ├─ 构造 params[3]
       │     params[0] = request（按类型）
       │     params[1] = response（按类型）
       │     params[2] = "精"（无 @RequestParam，按形参名 name 匹配）
       ├─ method.invoke(monsterController, params)
       │     → monsterService.findMonsterByName("精") → 大象精、白骨精
       │     → 控制器自己用 response 写出 HTML 表格
       └─ 返回值为 null（void 方法），不做视图解析
```

---

## 16. 手写版 vs 原生 SpringMVC

| 功能 | 手写版 | 原生 SpringMVC |
| --- | --- | --- |
| 配置文件 | dom4j 只读 `component-scan` | 完整的 Spring XML / 注解配置 |
| IoC 容器 | 一个 `ConcurrentHashMap`，只支持单例 | BeanDefinition、作用域、生命周期、后置处理器、AOP |
| @RequestMapping | 只能标在方法上，只有 value | 可标在类上做前缀；支持 method、params、通配符、占位符 |
| url 匹配 | `equals` 精确匹配，不处理工程路径 | 支持 Ant 通配符、`{id}` 占位符、自动去掉 contextPath |
| 参数封装 | request、response、String 单值 | 任意类型自动转换、JavaBean 级联封装、`@PathVariable`、`@RequestBody`、数据校验 |
| 视图解析 | 字符串 forward / redirect | ViewResolver 链、前缀后缀、自定义视图、order |
| JSON | 只处理 `ArrayList` | HttpMessageConverter 处理任意类型，按 Accept 协商 |
| 404 | 打印一句话，状态码仍是 200 | 返回真正的 404 状态码 |
| 拦截器、异常处理、文件上传 | 无 | 都有 |

---

## 17. 源码中的问题与改进方向

学习时可以对照思考这些简化带来的问题，也可以作为练习自己改进：

1. **`replaceAll(".class", "")` 的正则问题**：`.` 匹配任意字符，类名中含有 `xclass` 这样的片段时会被误删（如 `Subclass.class` → `Su`）。应写成 `replaceAll("\\.class$", "")` 或 `f.getName().substring(0, f.getName().lastIndexOf("."))`。
2. **扫描到非 `.class` 文件**：没有过滤文件后缀，`Class.forName` 会抛 `ClassNotFoundException`。并且 `executeInstance` 的 `try` 包在 `for` 循环**外面**，一个类出错，后面所有类都不会被创建。应只收集 `.class` 结尾的文件，并把 try-catch 放进循环。
3. **工程路径**：url 匹配不处理 contextPath，只能部署在 `/` 下。
4. **`init(ServletConfig)` 没有调用 `super.init(servletConfig)`**：之后 `getServletContext()` 会返回 null。
5. **@Service 没指定 value 且类没有实现接口**：不会被放入容器（循环一次都不执行），应补上按类名首字母小写注入。
6. **参数只支持 String 单值**：形参写 `Integer age` 时，把字符串 `"18"` 直接塞进去会在 `invoke` 时抛 `IllegalArgumentException`。需要按形参类型做转换。
7. **请求参数名与 request/response 形参名冲突**：例如请求带 `?request=xx`，会按形参名覆盖掉 `params[0]`。
8. **JSON 只判断 `ArrayList`**：返回单个对象、`Map`、`LinkedList` 都不会处理。应改成判断 `@ResponseBody` 后对任意返回值序列化，并设置 `application/json;charset=utf-8`。
9. **404 只输出文字**：应 `response.setStatus(404)` 或 `response.sendError(404)`。
10. **`redirect:` 不会补工程路径**：部署在非 `/` 路径下会跳错。
11. **url 重复映射没有检测**：两个方法写同一个 url 时，只有先加入 list 的生效，原生 SpringMVC 会在启动时报错。
12. **`handlerList` 线性遍历**：可以改成 `Map<String, HspHandler>`，按 url O(1) 查找。

---

## 面试重点

1. **说说 SpringMVC 的核心原理 / 你会怎么实现一个简单的 SpringMVC？**
   一个 Servlet 作为前端控制器；启动时读配置 → 扫描包 → 反射创建带注解的对象放入容器 → 依赖注入 → 遍历 Controller 的方法建立 url 与 Method 的映射；请求时按 uri 找到 Method，按形参构造实参数组，`method.invoke` 调用，再根据返回值和注解决定转发、重定向或输出 JSON。

2. **注解是怎么"生效"的？**
   注解本身只是元数据，`@Retention(RUNTIME)` 让它保留到运行时，框架通过反射（`isAnnotationPresent`、`getAnnotation`）读取，再执行对应逻辑。

3. **SpringMVC 怎么知道方法的形参名？**
   编译时加 `-parameters`，用 `Parameter.getName()` 获取；没有该参数时 Spring 用 ASM 读取字节码的局部变量表（`LocalVariableTableParameterNameDiscoverer`），或者通过 `@RequestParam` 显式指定。

4. **@Autowired 默认按什么装配？**
   Spring 的 `@Autowired` 默认**按类型**装配，有多个同类型 bean 时再按名字（或配合 `@Qualifier`）；本项目简化为按"类型名首字母小写"的名字查找。`@Resource` 默认按名字装配。

5. **为什么 DispatcherServlet 要配置 `load-on-startup`？**
   让容器在 Tomcat 启动时就初始化，避免第一次请求时才初始化，导致第一个请求很慢；同时启动时就能暴露配置错误。

6. **请求转发和重定向的区别？**
   见第 13 节表格。
