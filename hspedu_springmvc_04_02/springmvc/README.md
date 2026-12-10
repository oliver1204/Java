# SpringMVC 使用篇学习笔记（springmvc）

> 一句话理解 SpringMVC：**用一个 `DispatcherServlet` 接管所有请求，再根据注解把请求分发给普通 Java
类（Handler/Controller）的方法，方法的返回值交给视图解析器决定跳到哪个页面或直接返回数据。**
>
> 和原生 Servlet 开发相比：
>
> | 对比点 | 原生 Servlet | SpringMVC |
> | --- | --- | --- |
> | 处理请求的类 | 每个功能写一个 `XxxServlet extends HttpServlet` | 一个普通类加 `@Controller`，一个方法对应一个请求 |
> | url 映射 | `web.xml` 中配 `<url-pattern>` 或 `@WebServlet` | 方法上加 `@RequestMapping` |
> | 取参数 | `request.getParameter("xx")`，再手动转类型 | 形参直接写 `String name`、`Integer age`、`Master master`，自动封装、自动类型转换 |
> | 跳转 | 手动 `getRequestDispatcher().forward()` / `sendRedirect()` | 返回字符串（视图名），由视图解析器处理 |
> | 返回 JSON | 手动拼字符串或调用 Jackson | `@ResponseBody` 自动转换 |
> | 校验、异常、拦截器、文件上传 | 都要自己写 | 框架提供现成机制 |
>
> 与本目录下的 `hsp-springmvc`（手写 SpringMVC）配套学习：先在这里会用，再去那边看底层是怎么实现的。

---

## 目录

1. [项目结构与运行方式](#1-项目结构与运行方式)
2. [核心配置：web.xml](#2-核心配置webxml)
3. [核心配置：springDispatcherServlet-servlet.xml](#3-核心配置springdispatcherservlet-servletxml)
4. [快速入门：@Controller + @RequestMapping](#4-快速入门controller--requestmapping)
5. [@RequestMapping 详解](#5-requestmapping-详解)
6. [Rest 风格请求与 HiddenHttpMethodFilter](#6-rest-风格请求与-hiddenhttpmethodfilter)
7. [获取请求参数](#7-获取请求参数)
8. [中文乱码处理](#8-中文乱码处理)
9. [模型数据：把数据放到 request / session 域](#9-模型数据把数据放到-request--session-域)
10. [@ModelAttribute 前置方法](#10-modelattribute-前置方法)
11. [视图与视图解析器](#11-视图与视图解析器)
12. [数据格式化与数据校验](#12-数据格式化与数据校验)
13. [JSON 处理：@ResponseBody / @RequestBody / @RestController](#13-json-处理responsebody--requestbody--restcontroller)
14. [文件下载：ResponseEntity](#14-文件下载responseentity)
15. [文件上传：MultipartFile](#15-文件上传multipartfile)
16. [自定义拦截器 HandlerInterceptor](#16-自定义拦截器-handlerinterceptor)
17. [异常处理](#17-异常处理)
18. [SpringMVC 执行流程（debug 源码）](#18-springmvc-执行流程debug-源码)
19. [课后作业：用户登录](#19-课后作业用户登录)
20. [易错点汇总](#20-易错点汇总)
21. [面试重点](#面试重点)

---

## 1. 项目结构与运行方式

这是一个 IDEA 普通 Web 项目（不是 Maven），依赖 jar 放在 `web/WEB-INF/lib` 下。

```text
springmvc
├── src
│   ├── i18n.properties                     # 数据校验的国际化错误信息
│   └── com/hspedu/web
│       ├── UserServlet.java                # 快速入门
│       ├── UserHandler.java                # @RequestMapping 各种用法
│       ├── ComputerHandler.java            # 课堂练习：按形参名接收表单数据
│       ├── rest/BookHandler.java           # Rest 风格 CRUD
│       ├── requestparam/VoteHandler.java   # 请求参数、模型数据、@ModelAttribute
│       ├── filter/MyCharacterFilter.java   # 自定义中文乱码过滤器
│       ├── viewresolver/                   # 自定义视图 MyView + GoodsHandler
│       ├── datavalid/                      # 数据格式化与 JSR303 校验
│       ├── json/JsonHandler.java           # JSON 收发 + 文件下载
│       ├── fileupload/FileUploadHandler.java
│       ├── interceptor/                    # 两个自定义拦截器 + FurnHandler
│       ├── exception/                      # 局部 / 全局 / 自定义 / 统一异常处理
│       ├── debug/HelloHandler.java         # debug 执行流程用
│       └── homework/LoginHandler.java      # 课后作业
└── web
    ├── WEB-INF
    │   ├── web.xml
    │   ├── springDispatcherServlet-servlet.xml   # SpringMVC 配置文件（默认位置）
    │   ├── lib/                                  # spring 5.3.8、jackson、hibernate-validator、commons-fileupload 等
    │   └── pages/                                # 视图页面，放在 WEB-INF 下浏览器不能直接访问
    ├── login.jsp request.jsp rest.jsp request_parameter.jsp model_data.jsp
    ├── view.jsp data_valid.jsp json.jsp fileUpload.jsp interceptor.jsp exception.jsp
    ├── homework/login.jsp
    ├── script/jquery-3.6.0.min.js
    └── img/
```

运行：在 IDEA 中配置 Tomcat，部署 `springmvc_war_exploded`，Application context 设为 `/springmvc`
，启动后访问 `http://localhost:8080/springmvc/xxx.jsp`，每个 jsp 是一个知识点的测试入口。

> 目录里带 `(1)` 后缀的文件（如 `UserHandler(1).java`、`xxx(1).jar`）是重复拷贝，学习时忽略即可。

---

## 2. 核心配置：web.xml

```xml
<!-- 1. Spring 提供的编码过滤器，解决 POST 中文乱码 -->
<filter>
    <filter-name>CharacterEncodingFilter</filter-name>
    <filter-class>org.springframework.web.filter.CharacterEncodingFilter</filter-class>
    <init-param>
        <param-name>encoding</param-name>
        <param-value>utf-8</param-value>
    </init-param>
</filter>
<filter-mapping>
<filter-name>CharacterEncodingFilter</filter-name>
<url-pattern>/*</url-pattern>
</filter-mapping>

        <!-- 2. 把 POST + _method 参数转换成 PUT / DELETE / PATCH 请求 -->
<filter>
<filter-name>hiddenHttpMethodFilter</filter-name>
<filter-class>org.springframework.web.filter.HiddenHttpMethodFilter</filter-class>
</filter>
<filter-mapping>
<filter-name>hiddenHttpMethodFilter</filter-name>
<url-pattern>/*</url-pattern>
</filter-mapping>

        <!-- 3. 前端控制器 -->
<servlet>
<servlet-name>springDispatcherServlet</servlet-name>
<servlet-class>org.springframework.web.servlet.DispatcherServlet</servlet-class>
<load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
<servlet-name>springDispatcherServlet</servlet-name>
<url-pattern>/</url-pattern>
</servlet-mapping>
```

### 2.1 DispatcherServlet（前端控制器）

- 本质就是一个 `HttpServlet`，所有请求都先交给它，再由它分发给具体 Handler 的方法。
- **配置文件位置**：
    - 不配 `contextConfigLocation` 时，默认读取 `/WEB-INF/<servlet-name>-servlet.xml`。本项目 servlet-name 是
      `springDispatcherServlet`，所以配置文件就是 `/WEB-INF/springDispatcherServlet-servlet.xml`。
    - 也可以显式指定：

```xml

<servlet>
    <servlet-name>springDispatcherServlet</servlet-name>
    <servlet-class>org.springframework.web.servlet.DispatcherServlet</servlet-class>
    <init-param>
        <param-name>contextConfigLocation</param-name>
        <param-value>classpath:applicationContext-mvc.xml</param-value>
    </init-param>
    <load-on-startup>1</load-on-startup>
</servlet>
```

- `<load-on-startup>1</load-on-startup>`：Tomcat 启动时就创建 DispatcherServlet 并初始化 Spring
  容器，否则要等第一次请求才初始化，第一次访问会很慢。

### 2.2 url-pattern：`/` 与 `/*`

| 配置   | 含义                                              | 说明                                                               |
|------|-------------------------------------------------|------------------------------------------------------------------|
| `/`  | 覆盖 Tomcat 默认的 DefaultServlet，拦截除 `.jsp` 以外的所有请求 | **推荐**。支持 Rest 风格 url；静态资源需要 `<mvc:default-servlet-handler/>` 放行 |
| `/*` | 拦截所有请求，**包括 `.jsp`**                            | 不要用于 DispatcherServlet：视图解析器转发到 jsp 时又会被拦截，导致 404                |

### 2.3 过滤器顺序

过滤器按 `<filter-mapping>` 在 web.xml 中出现的顺序执行。**编码过滤器要放在最前面**：一旦有别的过滤器先调用了
`request.getParameter()`，再设置编码就无效了（`HiddenHttpMethodFilter` 内部就会读 `_method` 参数）。

---

## 3. 核心配置：springDispatcherServlet-servlet.xml

```xml
<!-- 扫描包，@Controller、@Component 等注解的类注入容器 -->
<context:component-scan base-package="com.hspedu.web"/>

        <!-- 默认视图解析器：视图名 → 前缀 + 视图名 + 后缀 -->
<bean class="org.springframework.web.servlet.view.InternalResourceViewResolver">
<property name="prefix" value="/WEB-INF/pages/"/>
<property name="suffix" value=".jsp"/>
<property name="order" value="10"/>
</bean>

        <!-- 自定义视图解析器：按 bean 的名字找视图 -->
<bean class="org.springframework.web.servlet.view.BeanNameViewResolver">
<property name="order" value="99"/>
</bean>

        <!-- 国际化错误信息，读取 src/i18n.properties -->
<bean id="messageSource" class="org.springframework.context.support.ResourceBundleMessageSource">
<property name="basename" value="i18n"/>
</bean>

        <!-- 文件上传解析器，id 必须是 multipartResolver -->
<bean class="org.springframework.web.multipart.commons.CommonsMultipartResolver" id="multipartResolver"/>

        <!-- 拦截器 -->
<mvc:interceptors>...</mvc:interceptors>

        <!-- 统一异常处理 -->
<bean class="org.springframework.web.servlet.handler.SimpleMappingExceptionResolver">...</bean>

        <!-- 两个常规配置 -->
<mvc:annotation-driven/>
<mvc:default-servlet-handler/>
```

### 3.1 两个"常规配置"为什么一定要加

- **`<mvc:default-servlet-handler/>`**：DispatcherServlet 配成 `/` 后接管了 Tomcat 默认 Servlet 的工作，`.css`、`.js`
  、图片这些静态资源它找不到 Handler 就会 404。加上这个配置后，SpringMVC 处理不了的请求交还给 Tomcat 的 DefaultServlet。
- **`<mvc:annotation-driven/>`**：注册 `RequestMappingHandlerMapping`、`RequestMappingHandlerAdapter`、
  `ExceptionHandlerExceptionResolver` 等组件，并开启：
    - JSR303 数据校验（`@Valid`）
    - 数据格式化（`@DateTimeFormat`、`@NumberFormat`）
    - JSON 转换（`@ResponseBody` / `@RequestBody`，需要 Jackson 包）
- **只加 `default-servlet-handler` 不加 `annotation-driven`，所有 `@RequestMapping` 请求都会 404**。原因：配了
  `default-servlet-handler` 后容器里有了一个 HandlerMapping（`SimpleUrlHandlerMapping`），SpringMVC 就不再加载默认的那套
  HandlerMapping，注解映射就失效了。所以这两个总是成对出现。

---

## 4. 快速入门：@Controller + @RequestMapping

`UserServlet.java`：

```java

@Controller
public class UserServlet {
  @RequestMapping(value = "/login")
  public String login() {
    System.out.println("login ok.......");
    return "login_ok";
  }
}
```

- `@Controller`：把这个类作为控制器注入 Spring 容器。类不需要继承任何父类。
- `@RequestMapping("/login")`：相当于原生 Servlet 的 `<url-pattern>`，访问 `http://localhost:8080/springmvc/login` 就执行
  `login()`。
- `return "login_ok"`：返回的是**视图名**，交给视图解析器 `InternalResourceViewResolver`，拼成
  `/WEB-INF/pages/login_ok.jsp` 后**请求转发**过去。
- 页面放在 `WEB-INF` 下：浏览器无法直接访问，只能经过 Handler 转发，更安全。

`login.jsp` 中表单 `action="login"`（相对路径，不带 `/`）。注意不要写成 `action="/login"`，以 `/`
开头的路径在浏览器端会被解析成 `http://localhost:8080/login`，丢了工程路径。

### 4.1 url 中的 `/springmvc` 是怎么来的：工程路径

`/springmvc` 不是写在代码或 Spring 配置里的，它是**工程路径**（Context Path / Application Context），在部署到 Tomcat 时配置。

**在 IDEA 中配置**：

1. 打开 **Run → Edit Configurations**，选中 Tomcat 配置。
2. 切到 **Deployment** 标签，Deploy at server startup 中能看到部署的 artifact `springmvc:war exploded`。
3. 下方 **Application context** 一栏填 `/springmvc`。

填 `/springmvc`，访问地址就是 `http://localhost:8080/springmvc/xxx`；填 `/
`，访问地址就是 `http://localhost:8080/xxx`。`hsp-springmvc` 手写版要求填 `/`，因为它的 url 匹配没有处理工程路径。

**一个完整 url 的组成**：

```text
http://localhost:8080/springmvc/login
       └──┬────┘└┬─┘└───┬───┘└─┬─┘
        主机    端口  工程路径  @RequestMapping 的路径
```

- `localhost:8080`：Tomcat 监听的地址和端口，端口在 `server.xml` 或 IDEA 的 Tomcat 配置中设置。
- `/springmvc`：工程路径，决定由 Tomcat 中的哪个 Web 应用处理请求。
- `/login`：进入应用后，被 `<url-pattern>/</url-pattern>` 交给 DispatcherServlet，再按 `@RequestMapping("/login")` 找到
  `login()`。

所以 **`@RequestMapping` 中的路径是相对于工程路径的**，SpringMVC 匹配时会自动去掉 `/springmvc`。

**不用 IDEA 时工程路径怎么确定**：

- war 包放到 Tomcat 的 `webapps` 下：**默认工程路径就是 war 包名**，`springmvc.war` 对应 `/springmvc`。
- 在 `conf/server.xml` 中显式配置：`<Context path="/springmvc" docBase="..."/>`。
- Spring Boot 内嵌 Tomcat：在配置文件中写 `server.servlet.context-path=/springmvc`。

**在代码中获取工程路径**：

```java
request.getContextPath();   // "/springmvc"
```

- JSP 中写 `<%=request.getContextPath()%>/login`，即使工程路径改了，链接也不用改。
- 返回 `redirect:/xxx` 时，SpringMVC 会自动补上工程路径。

---

## 5. @RequestMapping 详解

`UserHandler.java` 集中演示了 `@RequestMapping` 的各种用法。

### 5.1 修饰类和方法

```java

@RequestMapping(value = "/user")
@Controller
public class UserHandler {
  @PostMapping(value = "/buy")
  public String buy() { ...}
}
```

类上的 `@RequestMapping` 是公共前缀，最终 url = 类上路径 + 方法上路径，即 `/springmvc/user/buy`。

### 5.2 指定请求方式 method

```java
@RequestMapping(value = "/buy", method = RequestMethod.POST)
// 等价于
@PostMapping(value = "/buy")
```

- `RequestMethod` 常用值：`GET`、`POST`、`PUT`、`DELETE`。
- 不写 `method` 时，GET、POST 等方式都能访问。
- 写了 `method = POST` 却用 GET 访问，会报 **405 Request method 'GET' not supported**。
- 简写注解：`@GetMapping`、`@PostMapping`、`@PutMapping`、`@DeleteMapping`。

### 5.3 指定请求参数 params

```java

@RequestMapping(value = "/find", params = "bookId=100", method = RequestMethod.GET)
public String search(String bookId) { ...}
```

| 写法                       | 含义                    |
|--------------------------|-----------------------|
| `params = "bookId"`      | 必须带 `bookId` 参数，值不限   |
| `params = "!bookId"`     | 不能带 `bookId` 参数       |
| `params = "bookId=100"`  | 必须带 `bookId` 且值等于 100 |
| `params = "bookId!=100"` | 带 `bookId` 时值不能是 100  |

不满足条件会报 **400**。`request.jsp` 中的链接是 `user/find?bookId=200`，配合 `params = "bookId=100"` 正好可以看到 400
的效果，改成 100 才能访问成功。

形参 `String bookId` 与请求参数同名，SpringMVC 会自动把参数值赋给它。

### 5.4 Ant 风格通配符

```java
@RequestMapping(value = "/message/**")
```

| 通配符  | 含义           | 例子                                                 |
|------|--------------|----------------------------------------------------|
| `?`  | 匹配一个字符       | `/user/a?c` 匹配 `/user/abc`                         |
| `*`  | 匹配一层路径中的任意字符 | `/user/*/x` 匹配 `/user/aa/x`                        |
| `**` | 匹配多层路径       | `/message/**` 匹配 `/message/aa`、`/message/aa/bb/cc` |

### 5.5 路径占位符 @PathVariable

```java

@RequestMapping(value = "/reg/{username}/{userid}")
public String register(@PathVariable("username") String name,
                       @PathVariable("userid") String id) { ...}
```

请求 `user/reg/kristina/300` 时，`kristina` 赋给 `name`，`300` 赋给 `id`。这是 Rest 风格 url 的基础。

### 5.6 映射 url 不能重复

两个方法配同一个 url（注释掉的 `hi2()`），**Tomcat 启动时**就会报错 `Ambiguous mapping`。

### 5.7 形参名与参数名一致即可接收

```java

@GetMapping(value = "/hello3")
public String hello3(String email) { ...}
```

请求 `?email=xx` 会自动赋值给 `email`；名字不一致则为 `null`。
`ComputerHandler.info(String brand, String price, String nums)` 是同样的课堂练习。

---

## 6. Rest 风格请求与 HiddenHttpMethodFilter

### 6.1 什么是 Rest 风格

用 **url 表示资源**，用 **HTTP 请求方式表示操作**：

| 操作 | 传统风格               | Rest 风格          |
|----|--------------------|------------------|
| 查询 | `/getBook?id=1`    | `GET /book/1`    |
| 添加 | `/addBook`         | `POST /book`     |
| 删除 | `/deleteBook?id=1` | `DELETE /book/1` |
| 修改 | `/updateBook?id=1` | `PUT /book/1`    |

`BookHandler.java`：

```java

@RequestMapping(value = "/book/{id}", method = RequestMethod.GET)
public String getBook(@PathVariable("id") String id) { ...}

@PostMapping(value = "/book")
public String addBook(String bookName) { ...}

@RequestMapping(value = "/book/{id}", method = RequestMethod.DELETE)
public String delBook(@PathVariable("id") String id) {
  return "redirect:/user/success";
}

@PutMapping(value = "/book/{id}")
public String updateBook(@PathVariable("id") String id) {
  return "redirect:/user/success";
}
```

### 6.2 HiddenHttpMethodFilter 原理

浏览器的表单只支持 GET 和 POST。SpringMVC 用 `HiddenHttpMethodFilter` 做转换，核心源码：

```java
public static final String DEFAULT_METHOD_PARAM = "_method";
private static final List<String> ALLOWED_METHODS = Arrays.asList("PUT", "DELETE", "PATCH");

if("POST".

equals(request.getMethod())&&...){
String paramValue = request.getParameter(this.methodParam);   // 读 _method
    if(StringUtils.

hasLength(paramValue)){
String method = paramValue.toUpperCase(Locale.ENGLISH);    // 大小写都行
        if(ALLOWED_METHODS.

contains(method)){
requestToUse =new

HttpMethodRequestWrapper(request, method); // 包装成新的请求方式
        }
            }
            }
```

要点：

1. 只对 **POST** 请求生效。
2. 需要一个名为 **`_method`** 的参数，值为 `PUT` / `DELETE` / `PATCH`（不区分大小写）。
3. 必须在 web.xml 中配置该过滤器。

### 6.3 页面写法

PUT：表单加隐藏域即可。

```html

<form action="user/book/666" method="post">
    <input type="hidden" name="_method" value="PUT">
    <input type="submit" value="修改书籍~">
</form>
```

DELETE：超链接默认是 GET，需要用 jQuery 拦截点击，改成 POST 提交一个隐藏表单。

```html
<a href="user/book/600" id="deleteBook">删除指定id的书</a>
<form action="" method="post" id="hiddenForm">
    <input type="hidden" name="_method"/>
</form>
<script>
    $("#deleteBook").click(function () {
        $("#hiddenForm").attr("action", this.href);
        $(":hidden").val("DELETE");
        $("#hiddenForm").submit();
        return false;   // 阻止超链接默认跳转
    })
</script>
```

### 6.4 为什么 DELETE / PUT 要用 redirect 返回

如果 `delBook()` 直接 `return "success"`，会请求转发到 `success.jsp`。**转发时请求方式仍然是 DELETE**，而 JSP 只支持
GET、POST、HEAD，于是报 **405 JSPs only permit GET POST or HEAD**。

解决：重定向到一个普通的 Handler 方法，再由它转发到页面。

```java
return"redirect:/user/success";   // 浏览器重新发 GET 请求 /springmvc/user/success

@RequestMapping(value = "/success")
public String successGenecal() {
  return "success";              // 转发到 /WEB-INF/pages/success.jsp
}
```

`redirect:/user/success` 中开头的 `/` 会被 SpringMVC 自动加上工程路径，变成 `/springmvc/user/success`。

---

## 7. 获取请求参数

`VoteHandler.java` + `request_parameter.jsp`。

### 7.1 @RequestParam：参数名和形参名不一致时

```java

@RequestMapping(value = "/vote01")
public String test01(@RequestParam(value = "name", required = false) String username) { ...}
```

- `value = "name"`：请求参数名是 `name`，赋给形参 `username`。
- `required`：默认 `true`，必须带这个参数，否则 **400**；设为 `false` 表示可以不带，此时形参为 `null`。
- 还有 `defaultValue` 属性，可以给默认值。

### 7.2 @RequestHeader：获取请求头

```java

@RequestMapping(value = "/vote02")
public String test02(@RequestHeader("Accept-Encoding") String ae,
                     @RequestHeader("Host") String host) { ...}
```

### 7.3 自动封装成 JavaBean（含级联属性）

Entity（实体）就是「和数据库里一张表对应的 Java 类」：一个对象对应表里的一行，一个属性对应一列。

前端类比 —— 你在前端给接口返回的数据定义过 TS 类型：

```js
interface Monster { id: number; name: string; age: number }
```

Entity 就是后端版本的这个东西，只不过它描述的是数据库表的结构, *JavaBean、POJO、domain 或 model，Entity 基本是同一个意思*。

```java
public class Master {
  private Integer id;
  private String name;
  private Pet pet;      // 属性是另一个对象
}

@RequestMapping(value = "/vote03")
public String test03(Master master) { ...}
```

表单：

```html

<form action="vote/vote03" method="post">
    主人号:<input type="text" name="id"><br>
    主人名:<input type="text" name="name"><br>
    宠物号:<input type="text" name="pet.id"><br>
    宠物名:<input type="text" name="pet.name"><br>
</form>
```

规则：

1. 形参直接写 JavaBean 类型，SpringMVC 自动创建对象并封装。
2. **参数名要与字段名一致**（实际是调用 setter，所以准确说是与 setter 对应的属性名一致），不一致则该属性为 `null`。
3. 属性是对象时，参数名写成 `属性.属性`（如 `pet.id`），这就是**级联封装**。
4. 字符串会自动转换成 `Integer` 等类型；转换失败时（比如 id 输入 `abc`）报 400。
5. 底层仍是反射 + 注解，手写篇里会实现一个简化版。

### 7.4 使用原生 Servlet API

```java

@RequestMapping(value = "/vote04")
public String test04(HttpServletRequest request, HttpServletResponse response, HttpSession hs) {
  HttpSession session = request.getSession();
  // session 和 hs 是同一个对象
  String username = request.getParameter("username");
    ...
}
```

形参可以直接声明 `HttpServletRequest`、`HttpServletResponse`、`HttpSession`、`Reader`、`Writer` 等，SpringMVC **按类型**自动传入。

---

## 8. 中文乱码处理

POST 提交中文出现乱码，原因是请求体默认按 ISO-8859-1 解码。两种方案：

### 8.1 自定义过滤器 MyCharacterFilter

```java
public class MyCharacterFilter implements Filter {
  public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain) ...

  {
    req.setCharacterEncoding("utf-8");
    chain.doFilter(req, resp);   // 放行
  }
}
```

### 8.2 使用 Spring 提供的 CharacterEncodingFilter（推荐）

见第 2 节 web.xml 配置，只需要配置 `encoding` 参数为 `utf-8`。还可以加 `forceEncoding=true`，同时设置响应编码。

注意：`setCharacterEncoding` 必须在**第一次调用 `getParameter` 之前**执行，所以编码过滤器要配在所有过滤器的最前面。

---

## 9. 模型数据：把数据放到 request / session 域

`VoteHandler.java` 的 vote05 ~ vote08，统一跳转到 `vote_ok.jsp`，用 EL 表达式取值。

### 9.1 JavaBean 形参会自动放入 request 域

```java

@RequestMapping(value = "/vote05")
public String test05(Master master, HttpServletRequest request) {
  request.setAttribute("address", "beijing");
  master.setName("nono");    // 修改会生效，页面上看到的是 nono
  return "vote_ok";
}

// master： {
//   id=1, 
//   name='fd', 
//   pet=Pet{id=1, name='mouse'}
// }
```

- SpringMVC 会自动把 `master` 放入 request 域，**key 是类型名首字母小写**，即 `master`（与形参名无关）。
- 页面：`${requestScope.master.name}`、`${requestScope.master.pet.name}`。
- 在方法中修改对象属性，页面拿到的是修改后的值，因为放入域中的是同一个对象。

### 9.2 通过 Map 放入 request 域

```java

@RequestMapping(value = "/vote06")
public String test06(Master master, Map<String, Object> map) {
  map.put("address", "beijing...");
  // map.put("master", null);   // 会覆盖自动放入的 master，页面就取不到了
  return "vote_ok";
}
```

原理：SpringMVC 在渲染视图前遍历 map（实际是 `BindingAwareModelMap`），把每个 k-v 放入 request 域。形参也可以写成 `Model` 或
`ModelMap`，效果相同。

### 9.3 返回 ModelAndView

```java

@RequestMapping(value = "/vote07")
public ModelAndView test07(Master master) {
  ModelAndView modelAndView = new ModelAndView();
  modelAndView.addObject("address", "shanghai");
  modelAndView.setViewName("vote_ok");
  return modelAndView;
}
// Master{
//   id=1, 
//   name='fd', 
//   pet=Pet{id=1, name='mouse'}
// }
// ModelAndView [
//   view="vote_ok"; 
//   model={address=shanghai}
// ]
```

`ModelAndView` = 模型数据（放入 request 域）+ 视图名。SpringMVC 底层不管 Handler 返回的是 String 还是 Map，最后都会统一封装成
`ModelAndView`。

### 9.4 放入 session 域

```java

@RequestMapping(value = "/vote08")
public String test08(Master master, HttpSession httpSession) {
  httpSession.setAttribute("master", master);
  httpSession.setAttribute("address", "guangzhou");
  return "vote_ok";
}

</*
    Master{
      id=1, 
      name='TEST 206 CP Mattress Quiz - Drawer vs. Expand on arrival ', 
      pet=Pet{id=1, name='mouse'}
    }
    org.apache.catalina.session.StandardSessionFacade@d2c9a4e
 **/>
```

页面用 `${sessionScope.master}` 取。也可以在类上用 `@SessionAttributes` 注解声明哪些模型数据同时放入 session。

小结：

| 方式                              | 数据放到哪里                 |
|---------------------------------|------------------------|
| JavaBean 形参                     | request 域，key 为类名首字母小写 |
| `request.setAttribute`          | request 域              |
| `Map` / `Model` / `ModelMap` 形参 | request 域              |
| 返回 `ModelAndView`               | request 域              |
| `HttpSession.setAttribute`      | session 域              |

---

## 10. @ModelAttribute 前置方法

```java

@ModelAttribute
public void prepareModel() {
  System.out.println("prepareModel()-----完成准备工作-----");
}
```

- 方法上标注 `@ModelAttribute`，它就成为当前 Handler 的**前置方法**。
- 调用这个 Handler 的**任意一个**目标方法之前，都会先执行它（访问 vote01 ~ vote08 都会先打印这句话）。
- 思想类似 Spring AOP 的前置通知。
- 典型用途：修改操作时先从数据库查出原对象放入模型，表单只提交部分字段，没提交的字段保留数据库原值。

---

## 11. 视图与视图解析器

`viewresolver` 包 + `view.jsp`。

### 11.1 视图解析的过程

Handler 返回的 String / ModelAndView → **ViewResolver**（视图解析器）根据视图名得到 **View**（视图对象）→ 调用
`View.render()` 渲染（如 JSP 就是请求转发）。

### 11.2 默认视图解析器 InternalResourceViewResolver

视图名 `xxx` → `prefix + xxx + suffix` → `/WEB-INF/pages/xxx.jsp`，然后**请求转发**。

### 11.3 自定义视图

```java

@Component(value = "hspView")            // bean 的名字就是视图名
public class MyView extends AbstractView {
  @Override
  protected void renderMergedOutputModel(Map<String, Object> model,
                                         HttpServletRequest request,
                                         HttpServletResponse response) throws Exception {
    System.out.println("进入到自己的视图..");
    request.getRequestDispatcher("/WEB-INF/pages/my_view.jsp").forward(request, response);
  }
}

@RequestMapping("/goods")
@Controller
public class GoodsHandler {
  @RequestMapping(value = "/buy")
  public String buy() {
    return "hspView";    // 自定义视图的 bean 名
  }
}
```

步骤：

1. 自定义视图类继承 `AbstractView`，重写 `renderMergedOutputModel`，在里面决定如何渲染（转发、重定向、直接输出等）。
2. 用 `@Component("hspView")` 注入容器，**bean 名字就是视图名**。
3. 配置 `BeanNameViewResolver`：它拿视图名去容器里找同名的 bean，找到的 bean 是 View 类型就用它渲染。
4. Handler 返回 `"hspView"`。
5. `model` 参数里就是模型数据，可以从中取值。

### 11.4 多个视图解析器的 order

- `order` 越小**优先级越高**，默认值是 `Integer.MAX_VALUE`（最低优先级）。
- 多个视图解析器按 order 依次尝试，某个解析器返回 `null` 才交给下一个。
- **`InternalResourceViewResolver` 永远不会返回 null**：不管视图名是否真的有对应 jsp，它都会拼出一个路径返回。所以它必须放在
  **最后**（order 最大）。

> ⚠️ 本项目当前配置是 `InternalResourceViewResolver` 的 order=10、`BeanNameViewResolver` 的 order=99，默认解析器优先。此时访问
`goods/buy`，`"hspView"` 会先被解析成 `/WEB-INF/pages/hspView.jsp`，结果是 **404**，自定义视图不会生效。要演示自定义视图，需要把
`BeanNameViewResolver` 的 order 改得比 10 小（例如 1），或者去掉默认解析器的 order 配置。

### 11.5 在目标方法中直接指定转发 / 重定向

```java

@RequestMapping(value = "/order")
public String order() {
  // return "forward:/WEB-INF/pages/my_view.jsp";
  // return "forward:/aaa/bbb/ok.jsp";
  return "redirect:/login.jsp";
}
```

- 返回值以 `forward:` 或 `redirect:` 开头时，**不走视图解析器的前缀后缀**，直接按指定路径转发 / 重定向。
- 路径开头的 `/` 会被 SpringMVC 解析成 `/工程路径/`，不用自己拼工程路径。
- **重定向不能访问 `/WEB-INF/` 下的资源**：重定向是浏览器重新发请求，浏览器不能直接访问 WEB-INF。
- 不带前缀时默认是请求转发（经视图解析器）。

---

## 12. 数据格式化与数据校验

`datavalid` 包 + `data_valid.jsp` + `WEB-INF/pages/datavalid/monster_addUI.jsp`。

### 12.1 实体类上的注解

```java
public class Monster {
  private Integer id;

  @NotEmpty
  private String email;

  @NotNull(message = "age不能为空")
  @Range(min = 1, max = 100)
  private Integer age;

  @NotEmpty
  private String name;

  @NotNull(message = "生日不能为空")
  @DateTimeFormat(pattern = "yyyy-MM-dd")
  private Date birthday;

  @NotNull(message = "薪水不能为空")
  @NumberFormat(pattern = "###,###.##")
  private Float salary;
}
```

### 12.2 数据格式化

- 基本类型（String → Integer 等）自动转换，转换失败会产生 `typeMismatch` 错误。
- `@DateTimeFormat(pattern = "yyyy-MM-dd")`：把字符串 `2000-11-11` 转换为 `Date`。
- `@NumberFormat(pattern = "###,###.##")`：把 `123,890.12` 转换为 `Float`。
- 依赖 `<mvc:annotation-driven/>` 注册的 `FormattingConversionService`。

### 12.3 JSR303 校验注解

JSR303 是 Java Bean 校验规范（`validation-api`），Hibernate Validator 是它的实现，并扩展了一些注解。需要的 jar：
`validation-api`、`hibernate-validator`、`jboss-logging`、`classmate`。

| 注解                  | 来源        | 作用                   |
|---------------------|-----------|----------------------|
| `@NotNull`          | JSR303    | 不能为 null             |
| `@Null`             | JSR303    | 必须为 null             |
| `@Min` / `@Max`     | JSR303    | 数值最小值 / 最大值          |
| `@Size(min, max)`   | JSR303    | 字符串、集合长度范围           |
| `@Pattern(regexp)`  | JSR303    | 正则匹配                 |
| `@Past` / `@Future` | JSR303    | 过去 / 将来的日期           |
| `@NotEmpty`         | Hibernate | 字符串、集合不能为 null 且不能为空 |
| `@NotBlank`         | Hibernate | 字符串去掉空格后不能为空         |
| `@Email`            | Hibernate | 邮箱格式                 |
| `@Range(min, max)`  | Hibernate | 数值范围                 |
| `@Length(min, max)` | Hibernate | 字符串长度                |

**`@NotNull` 与 `@NotEmpty` 的区别**：表单提交空字符串时，`String` 属性得到的是 `""`，不是 null，所以字符串要用 `@NotEmpty`
才能拦住；而 `Integer`、`Date` 这类属性提交空值时会是 null，用 `@NotNull`。

### 12.4 Handler 中开启校验

```java

@RequestMapping(value = "/save")
public String save(@Valid Monster monster, Errors errors, Map<String, Object> map) {
  if (errors.hasErrors()) {
    for (ObjectError error : errors.getAllErrors()) {
      System.out.println("error=" + error);
    }
    return "datavalid/monster_addUI";   // 校验失败回到添加页面
  }
  return "datavalid/success";
}
```

- `@Valid`：对该参数进行校验。
- `Errors`（或 `BindingResult`）：保存类型转换和校验的错误信息。**必须紧跟在被校验的参数后面**，否则校验失败时直接抛
  400，进不了方法。
- `map` 中也能看到 monster 对象和 `org.springframework.validation.BindingResult.monster` 错误信息。
- 校验时机：SpringMVC 反射调用目标方法前，封装请求参数时就完成了转换和校验，结果填进 errors 和 map。

### 12.5 SpringMVC 表单标签与错误回显

```jsp
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<form:form action="save" method="post" modelAttribute="monster">
    妖怪名字: <form:input path="name"/> <form:errors path="name"/>
    妖怪年龄: <form:input path="age"/>  <form:errors path="age"/>
    ...
</form:form>
```

- 使用 SpringMVC 表单标签的主要目的是**回显**：校验失败回到页面时，之前填的值和错误信息都能显示出来。
- `<form:errors path="xx"/>` 显示该字段的错误信息。
- **request 域中必须有一个 key 为 `modelAttribute` 值的 bean**，即使是空对象也要放，否则页面报错。所以 `addMonsterUI()`
  要先放一个空的：
  ```java
  @RequestMapping(value = "/addMonsterUI")
  public String addMonsterUI(Map<String, Object> map) {
      map.put("monster", new Monster());
      return "datavalid/monster_addUI";
  }
  ```

### 12.6 自定义错误信息（国际化）

配置 `messageSource` bean，`basename=i18n` 表示读取 `src/i18n.properties`：

```properties
NotEmpty.monster.name=用户名不能为空
typeMismatch.monster.age=年龄要求在1-150之间
typeMismatch.monster.birthday=生日格式不正确
typeMismatch.monster.salary=薪水格式不正确
Range.monster.age=这是新的验证错误信息-年龄在1-100之间
```

- key 的格式：**`校验注解名.模型对象名.属性名`**；类型转换失败的 key 前缀是 `typeMismatch`。
- 文件中的中文要写成 Unicode 转义（`用...`），可以在 IDEA 中勾选 *Transparent native-to-ascii conversion* 自动转换。
- 优先级：i18n 文件中有对应 key 时使用文件中的信息；没有时使用注解的 `message` 属性；都没有则使用框架默认信息。

### 12.7 @InitBinder 取消属性绑定

```java

@InitBinder
public void initBinder(WebDataBinder webDataBinder) {
  webDataBinder.setDisallowedFields("name");
}
```

- 表单提交了 `name`，也不会填充到 `monster.name`，`name` 保持默认值 null。
- `setDisallowedFields` 是可变参数，可以写多个字段。
- 取消绑定后对该字段的校验就没有意义了（永远是 null），应把 `@NotEmpty` 去掉，否则一定校验失败。

### 12.8 `@Scope("prototype")`

`MonsterHandler` 上加了 `@Scope(value = "prototype")`，表示每次请求都创建新的 Handler 对象。默认 Handler 是单例，若 Handler
中有成员变量保存了请求相关的数据，多线程下会有线程安全问题。

---

## 13. JSON 处理：@ResponseBody / @RequestBody / @RestController

`json/JsonHandler.java` + `json.jsp`。需要 Jackson 三个 jar：`jackson-core`、`jackson-databind`、`jackson-annotations`。

### 13.1 返回 JSON：@ResponseBody

```java

@RequestMapping(value = "/json/dog")
@ResponseBody
public Dog getJson() {
  Dog dog = new Dog();
  dog.setName("大黄狗");
  dog.setAddress("小新的家");
  return dog;              // → {"name":"大黄狗","address":"小新的家"}
}

@RequestMapping(value = "/json/dogs")
@ResponseBody
public List<Dog> getJsons() { ...}   // → [{...},{...},{...}]
```

- 方法标注 `@ResponseBody` 后，返回值**不再当作视图名**，而是直接写入响应体。
- 返回对象 / 集合时，由 `HttpMessageConverter`（具体是 `MappingJackson2HttpMessageConverter`）用 Jackson 转成 JSON。
- 页面用 jQuery 发 ajax，`dataType` 为 `"json"`，回调中 `data.name` 直接取值。

### 13.2 接收 JSON：@RequestBody

```java

@RequestMapping(value = "/save2")
@ResponseBody
public User save2(@RequestBody User user) {
  System.out.println("user~= " + user);
  return user;
}
```

前端要发送 **JSON 字符串**，并指定 `contentType`：

```js
var args = JSON.stringify({"userName": userName, "age": age});
$.ajax({
    url: "/springmvc/save2",
    data: args,
    type: "POST",
    contentType: "application/json;charset=utf-8",
    success: function (data) { console.log(data); }
})
```

- `@RequestBody` 把请求体中的 JSON 字符串转换为 JavaBean。
- 不写 `contentType: application/json` 会报 **415 Unsupported Media Type**。
- 直接传 JS 对象而不 `JSON.stringify`，jQuery 会把它编码成 `userName=xx&age=xx`，后端解析失败。

### 13.3 @RestController

```java

@RestController   // = @Controller + @ResponseBody
public class JsonHandler { ...
}
```

类上标注 `@ResponseBody`，表示类中所有方法都返回数据；`@RestController` 是两者的合体，前后端分离项目最常用。

### 13.4 HttpMessageConverter 原理

`HttpMessageConverter<T>` 负责请求报文 ↔ Java 对象的转换：

- `@RequestBody`：根据请求头 `Content-Type` 选择 Converter，把请求体**读**成对象。
- `@ResponseBody` / `ResponseEntity`：根据请求头 `Accept` 和返回值类型选择 Converter，把对象**写**到响应体。

SpringMVC 内置了处理 String、byte[]、表单等多种 Converter，加入 Jackson 包后自动注册 JSON 转换器（需要
`<mvc:annotation-driven/>`）。

---

## 14. 文件下载：ResponseEntity

```java

@RequestMapping(value = "/downFile")
public ResponseEntity<byte[]> downFile(HttpSession session) throws Exception {
  // 1. 获取要下载的文件输入流
  InputStream is = session.getServletContext().getResourceAsStream("/img/2.jpg");
  // 2. 读入 byte[]
  byte[] bytes = new byte[is.available()];
  is.read(bytes);
  // 3. 响应头：以附件形式处理
  HttpHeaders headers = new HttpHeaders();
  headers.add("Content-Disposition", "attachment;filename=2.jpg");
  // 4. 构建 ResponseEntity：响应体 + 响应头 + 状态码
  return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
}
```

- `ResponseEntity<T>` 可以完整控制 HTTP 响应：状态码、响应头、响应体。
- `Content-Disposition: attachment` 让浏览器弹出下载而不是直接打开。
- 文件名有中文时需要 `URLEncoder.encode(filename, "utf-8")` 编码。
- 找不到文件时（`is` 为 null），一般是 `img/2.jpg` 没部署到 out 目录，rebuild project 后重启 Tomcat。
- 示例代码没有关闭流，实际开发应在 finally 或 try-with-resources 中关闭；大文件也不宜一次性读入内存。

---

## 15. 文件上传：MultipartFile

### 15.1 配置

1. 引入 `commons-fileupload`、`commons-io`。
2. 配置文件上传解析器，**id 必须是 `multipartResolver`**（DispatcherServlet 按这个固定名字查找）：
   ```xml
   <bean class="org.springframework.web.multipart.commons.CommonsMultipartResolver" id="multipartResolver"/>
   ```
   可以设置 `defaultEncoding`、`maxUploadSize` 等属性。

### 15.2 表单

```html

<form action="<%=request.getContextPath()%>/fileUpload" method="post" enctype="multipart/form-data">
    文件介绍:<input type="text" name="introduce"><br>
    选择文件:<input type="file" name="file"><br>
    <input type="submit" value="上传文件">
</form>
```

必须是 `method="post"` 且 `enctype="multipart/form-data"`。

### 15.3 Handler

```java

@RequestMapping(value = "/fileUpload")
public String fileUpload(@RequestParam(value = "file") MultipartFile file,
                         HttpServletRequest request, String introduce) throws IOException {
  String originalFilename = file.getOriginalFilename();
  String fileFullPath = request.getServletContext().getRealPath("/img/" + originalFilename);
  file.transferTo(new File(fileFullPath));   // 转存到服务器磁盘
  return "success";
}
```

- `MultipartFile` 常用方法：`getOriginalFilename()`、`getSize()`、`getContentType()`、`isEmpty()`、`transferTo(File)`。
- 同一表单中的普通字段（`introduce`）照样可以按形参名接收。
- 文件保存在部署目录（out/artifacts 下的 img），不是源码的 `web/img`，重新部署会丢失。
- 实际开发中应对文件名做唯一化处理（UUID、时间戳），避免同名覆盖。

---

## 16. 自定义拦截器 HandlerInterceptor

`interceptor` 包 + `interceptor.jsp`。

### 16.1 三个方法

```java

@Component
public class MyInterceptor01 implements HandlerInterceptor {

  //  ① Controller 目标方法执行之前。返回 true 表示放行，返回 false 表示拦截（Controller 不会执行）
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    String keyword = request.getParameter("keyword");
    // 跳转指定页面
    if ("病毒".equals(keyword)) {
      request.getRequestDispatcher("/WEB-INF/pages/warning.jsp").forward(request, response);
      return false;
    }
    return true;
  }

  // ② Controller 目标方法执行之后、渲染视图之前（返回 JSON 的接口基本用不到它，可以拿到并修改 ModelAndView
  public void postHandle(HttpServletRequest request, HttpServletResponse response,
                         Object handler, ModelAndView modelAndView) {
  }

  // ③ 整个请求完成之后，无论成功还是抛了异常都会执行。适合做清理工作和统计耗时
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                              Object handler, Exception ex) {
  }
}
```

`handler` 参数是要执行的目标方法（`HandlerMethod` 对象）。

### 16.2 三种配置方式

```xml

<mvc:interceptors>
    <!-- 方式1：拦截所有请求 -->
    <ref bean="myInterceptor01"/>

    <!-- 方式2：只拦截指定路径 -->
    <mvc:interceptor>
        <mvc:mapping path="/hi"/>
        <ref bean="myInterceptor01"/>
    </mvc:interceptor>

    <!-- 方式3：通配符 + 排除（本项目当前使用） -->
    <mvc:interceptor>
        <mvc:mapping path="/h*"/>
        <mvc:exclude-mapping path="/hello"/>
        <ref bean="myInterceptor01"/>
    </mvc:interceptor>
</mvc:interceptors>
```

拦截器类上的 `@Component` 让它注入容器，bean 名为类名首字母小写 `myInterceptor01`，配置中用 `ref` 引用。

当前配置下（`FurnHandler` 有 `/hi`、`/hello`、`/ok` 三个方法）：

| 请求       | MyInterceptor01 | MyInterceptor02 |
|----------|-----------------|-----------------|
| `/hi`    | 拦截              | 拦截              |
| `/hello` | 被 exclude，不拦截   | 拦截              |
| `/ok`    | 不匹配 `/h*`，不拦截   | 不拦截             |

### 16.3 多个拦截器的执行顺序

按配置顺序，01 在前、02 在后，两者 `preHandle` 都返回 true 时：

```text
MyInterceptor01.preHandle
MyInterceptor02.preHandle
    目标方法 FurnHandler.hi()
MyInterceptor02.postHandle
MyInterceptor01.postHandle
    视图渲染
MyInterceptor02.afterCompletion
MyInterceptor01.afterCompletion
```

`preHandle` 正序，`postHandle` 和 `afterCompletion` 倒序，和 Filter 链的嵌套效果一样(*洋葱原理*)。

如果 01 的 `preHandle` 返回 **false**（提交 `keyword=病毒`）：02 的 preHandle、目标方法、所有 postHandle、afterCompletion
都不执行。

如果 01 返回 true、02 返回 false：目标方法和所有 postHandle 都不执行，但**已经放行的 01 的 afterCompletion 仍会执行**
。规则是：preHandle 返回 true 的拦截器，它的 afterCompletion 一定会执行。

### 16.4 拦截器与过滤器的区别

| 对比点              | Filter（过滤器）            | Interceptor（拦截器）                              |
| 规范               | Servlet 规范，Tomcat 管理   | SpringMVC 提供，Spring 容器管理                      |
| 拦截范围             | 所有请求，包括静态资源、jsp        | 只拦截经过 DispatcherServlet 并映射到 Handler 的请求      |
| 执行时机             | 在 DispatcherServlet 之前 | 在 DispatcherServlet 内部，目标方法前后                 |
| 能否注入 Spring bean | 不方便                    | 可以，本身就是 bean                                  |
| 粒度               | 只有 doFilter            | preHandle / postHandle / afterCompletion 三个时机 |

---

```commandline
请求 → [过滤器 Filter] → DispatcherServlet → [拦截器 preHandle] → Controller → [拦截器 afterCompletion] → 响应
       Servlet 规范                           Spring 提供
```

## 17. 异常处理

`exception` 包 + `exception.jsp`

### 17.1 局部异常：@ExceptionHandler

```java

@Controller
public class MyExceptionHandler {
  // ArithmeticException： 算术异常；
  // NullPointerException： 空指针
  // NumberFormatException：字符串转数字失败
  @ExceptionHandler({ArithmeticException.class, NullPointerException.class, NumberFormatException.class})
  public String localException(Exception ex, HttpServletRequest request) {
    request.setAttribute("reason", ex.getMessage());
    return "exception_mes";
  }

  @RequestMapping(value = "/testException01")
  public String test01(Integer num) {
    int i = 9 / num;    // num=0 → ArithmeticException
    return "success";
  }
}
```

- {...} 参数是数组写法，表示一个方法可以同时处理多种异常。
- 写在 `MyExceptionHandler` 内部，只处理 `MyExceptionHandler `当前 Handler** 中抛出的异常。
- 形参 `Exception ex` 接收异常对象，可以把异常信息放入 request 域带到页面。
- 不处理时，异常由 Tomcat 的默认 500 页面显示。

### 17.2 全局异常：@ControllerAdvice

```java

@ControllerAdvice // ① 类上加这个注解，表示「全局的、对所有 Controller 生效」
public class MyGlobalException {  // ② 类名随便起，常见的叫 GlobalExceptionHandler
  @ExceptionHandler({NumberFormatException.class, ClassCastException.class, AgeException.class})  // ③ 方法上声明要处理哪些异常
  public String globalException(Exception ex, HttpServletRequest request) {
    request.setAttribute("reason", ex.getMessage());
    return "exception_mes";
  }
}
```

- 类上标注 `@ControllerAdvice`，它的 `@ExceptionHandler` 方法可以处理**所有 Handler** 抛出的异常。
- **局部优先**：`NumberFormatException` 局部和全局都配置了，`MyExceptionHandler` 中抛出时由局部方法处理。
  `testGlobalException` 演示的 `Integer.parseInt("hello")` 实际是在 `MyExceptionHandler`
  里，所以会被局部异常处理；要看到全局处理的效果，应把这个方法移到其他 Handler 中，或从局部的异常列表中去掉
  `NumberFormatException`。
- 原理：`ExceptionHandlerExceptionResolver` 先在出错 Handler 内找匹配的 `@ExceptionHandler`，找不到再到
  `@ControllerAdvice` 类中找。

```commandline
假设 VoteHandler 的某个方法抛出了 NumberFormatException：

1. 先在 VoteHandler 这个类里找：有没有能处理 NumberFormatException 的 @ExceptionHandler 方法？
   → 有：交给它处理（局部）
   → 没有：继续下一步

2. 再到所有 @ControllerAdvice 类里找：有没有能处理 NumberFormatException 的 @ExceptionHandler 方法？
   → 有：交给它处理（全局）
   → 没有：继续下一步

3. 都没有：交给 Spring Boot 的默认处理，返回 500
```
- 没有 @ControllerAdvice：Spring 不知道这个类里的方法要对所有 Controller 生效。
- 没有 @ExceptionHandler：Spring 不知道这个类里哪个方法是用来处理异常的，也不知道它处理哪些类型的异常。

两个注解回答的是两个不同的问题，一个管「范围」，一个管「处理什么」，所以缺一不可。

### 17.3 自定义异常：@ResponseStatus

```java

@ResponseStatus(reason = "年龄需要在1-120之间", value = HttpStatus.BAD_REQUEST)
public class AgeException extends RuntimeException { ...
}

@RequestMapping(value = "/testException02")
public String test02() {
  throw new AgeException("年龄必须在1-120之间~~~");
}
```

- `@ResponseStatus` 标注在异常类上：没有其他处理器处理它时，SpringMVC 返回指定状态码（400）和 `reason` 信息的错误页。
- 本项目中 `AgeException` 已经被加入全局异常处理的列表，所以会先被 `@ControllerAdvice` 处理，跳到 `exception_mes.jsp`
  ，显示的是构造器中的 message；从全局列表中去掉它，才会看到 `@ResponseStatus` 的 400 页面。

### 17.4 统一异常处理：SimpleMappingExceptionResolver

```xml

<bean class="org.springframework.web.servlet.handler.SimpleMappingExceptionResolver">
    <property name="exceptionMappings">
        <props>
            <prop key="java.lang.ArrayIndexOutOfBoundsException">arrEx</prop>
            <prop key="java.lang.Exception">allEx</prop>
        </props>
    </property>
</bean>
```

- 在配置文件中把**异常类型映射到视图名**（经视图解析器 → `/WEB-INF/pages/arrEx.jsp`），不用写 Java 代码。
- `java.lang.Exception` 兜底所有没有归类的异常（`testException04` 的 `StringIndexOutOfBoundsException`），跳到 `allEx.jsp`。
- 异常对象默认以 `exception` 为 key 放入 request 域，页面用 `${requestScope.exception}` 取。
- 本项目中这两条 `prop` 是注释状态，演示时需要取消注释。

### 17.5 异常处理的优先级

```text
局部 @ExceptionHandler  >  全局 @ControllerAdvice  >  @ResponseStatus 自定义异常
    >  SimpleMappingExceptionResolver 统一处理  >  Tomcat 默认错误页
```

---

## 18. SpringMVC 执行流程（debug 源码）

`debug/HelloHandler.java`：

```java

@RequestMapping(value = "/debug/springmvc")
public ModelAndView hello(User user, HttpServletRequest request, HttpServletResponse response) {
  ModelAndView modelAndView = new ModelAndView();
  modelAndView.setViewName("ok");                 // → /WEB-INF/pages/ok.jsp
  modelAndView.addObject("name", "老王");
  return modelAndView;
}
```

在 `DispatcherServlet.doDispatch()` 打断点，可以看到完整流程：

```text
浏览器请求
  │
  ▼
① Filter 链（CharacterEncodingFilter、HiddenHttpMethodFilter）
  │
  ▼
② DispatcherServlet.doService() → doDispatch()
  │
  ├─ ③ getHandler(request)
  │      遍历 HandlerMapping（RequestMappingHandlerMapping），按 url 找到目标方法，
  │      返回 HandlerExecutionChain = HandlerMethod + 匹配的拦截器列表
  │
  ├─ ④ getHandlerAdapter(handler)
  │      找到能执行该 handler 的适配器 RequestMappingHandlerAdapter
  │
  ├─ ⑤ mappedHandler.applyPreHandle()    → 拦截器 preHandle（正序），返回 false 则结束
  │
  ├─ ⑥ ha.handle(request, response, handler)
  │      参数解析（请求参数 → 形参，类型转换、格式化、校验）
  │      → 反射调用目标方法 → 返回值统一封装成 ModelAndView
  │
  ├─ ⑦ mappedHandler.applyPostHandle()   → 拦截器 postHandle（倒序）
  │
  ├─ ⑧ processDispatchResult()
  │      ├─ 有异常 → processHandlerException()，交给 HandlerExceptionResolver 处理
  │      └─ render(mv, request, response)
  │            resolveViewName() → 遍历 ViewResolver 得到 View
  │            view.render() → 把 model 放入 request 域 → 请求转发到 jsp
  │
  └─ ⑨ triggerAfterCompletion()         → 拦截器 afterCompletion（倒序）
  │
  ▼
响应返回浏览器
```

核心组件：

| 组件                         | 作用                                             |
|----------------------------|------------------------------------------------|
| `DispatcherServlet`        | 前端控制器，统一调度，降低组件耦合                              |
| `HandlerMapping`           | 根据请求找到 Handler 和拦截器，返回 `HandlerExecutionChain` |
| `HandlerAdapter`           | 适配并执行 Handler（参数绑定、反射调用、返回值处理）                 |
| `Handler` / `Controller`   | 程序员写的业务处理方法                                    |
| `ModelAndView`             | 模型数据 + 视图名                                     |
| `ViewResolver`             | 视图名 → View 对象                                  |
| `View`                     | 渲染页面（jsp 转发、自定义视图等）                            |
| `HandlerExceptionResolver` | 异常处理                                           |

---

## 19. 课后作业：用户登录

`homework/LoginHandler.java` + `web/homework/login.jsp`。

```java

@RequestMapping("/user")
@Controller
public class LoginHandler {
  @RequestMapping(value = "/login")
  public String doLogin(User user) {
    if ("hsp".equals(user.getUsername()) && "123".equals(user.getPassword())) {
      return "forward:/WEB-INF/pages/homework/login_ok.jsp";
    } else {
      return "forward:/WEB-INF/pages/homework/login_error.jsp";
    }
  }
}
```

综合用到的知识点：

- 类和方法上的 `@RequestMapping` 组合成 `/user/login`。
- 表单字段 `username`、`password` 自动封装到 `User` 对象。
- `User` 对象自动放入 request 域，页面用 `${requestScope.user.username}` 回显。
- `forward:` 前缀直接指定转发路径，不经过视图解析器的前缀后缀。
- 字符串比较写成 `"hsp".equals(xxx)`，防止 xxx 为 null 时空指针。

---

## 20. 易错点汇总

1. **`url-pattern` 写成 `/*`**：转发到 jsp 也会被 DispatcherServlet 拦截，导致 404。用 `/`。
2. **只配 `<mvc:default-servlet-handler/>` 不配 `<mvc:annotation-driven/>`**：所有注解映射都失效。
3. **页面 action / href 以 `/` 开头**：浏览器解析为 `http://ip:port/xxx`，丢掉工程路径。用相对路径，或
   `<%=request.getContextPath()%>/xxx`。
4. **请求方式不匹配**：405；**`params` 条件不满足**：400；**`required=true` 的参数没传**：400。
5. **同一个 url 映射两个方法**：Tomcat 启动时报 `Ambiguous mapping`。
6. **DELETE / PUT 请求直接转发到 jsp**：405 JSPs only permit GET POST or HEAD，改用 `redirect:`。
7. **HiddenHttpMethodFilter 只认 POST + `_method`**。
8. **编码过滤器不在最前面**：中文仍然乱码。
9. **`InternalResourceViewResolver` 优先级高于自定义视图解析器**：自定义视图永远不生效。
10. **`redirect:` 到 `/WEB-INF/` 下的页面**：404，浏览器不能直接访问 WEB-INF。
11. **使用 `form:form` 标签时 request 域中没有 `modelAttribute` 对应的 bean**：页面报错。
12. **`Errors` / `BindingResult` 没有紧跟 `@Valid` 参数**：校验失败直接 400。
13. **字符串字段用 `@NotNull` 校验**：空字符串不是 null，拦不住，要用 `@NotEmpty`。
14. **i18n 的 key 写错**：格式必须是 `注解名.对象名.属性名`，对象名是类名首字母小写。
15. **`@RequestBody` 接收 JSON，前端没设置 `contentType: application/json`**：415。
16. **文件上传解析器的 id 不是 `multipartResolver`**：`MultipartFile` 为 null 或报错。
17. **上传表单没写 `enctype="multipart/form-data"`**：拿不到文件。
18. **局部和全局异常处理配置了同一个异常**：局部优先，全局不生效。

---

## 面试重点

1. **SpringMVC 的执行流程？**
   请求 → DispatcherServlet → HandlerMapping 返回 HandlerExecutionChain（Handler + 拦截器）→ HandlerAdapter → 拦截器
   preHandle → 执行 Handler 返回 ModelAndView → 拦截器 postHandle → ViewResolver 解析出 View → View 渲染 → 拦截器
   afterCompletion → 响应。

2. **`@RequestMapping` 有哪些属性？**
   `value/path`（url）、`method`（请求方式）、`params`（参数条件）、`headers`（请求头条件）、`consumes`（请求 Content-Type）、
   `produces`（响应 Content-Type）。

3. **SpringMVC 如何获取请求参数？**
   形参同名、`@RequestParam`、`@PathVariable`、`@RequestHeader`、`@CookieValue`、JavaBean 自动封装（支持级联）、`@RequestBody`
   （JSON）、原生 Servlet API。

4. **`@Controller` 和 `@RestController` 的区别？**
   `@RestController = @Controller + @ResponseBody`，所有方法返回数据而不是视图。

5. **转发和重定向在 SpringMVC 中怎么写？**
   `return "forward:/xxx"` / `return "redirect:/xxx"`，不经过视图解析器的前缀后缀；不带前缀默认转发。

6. **拦截器和过滤器的区别？多个拦截器的执行顺序？**
   见第 16 节。preHandle 正序，postHandle、afterCompletion 倒序；preHandle 返回 true 的拦截器 afterCompletion 一定执行。

7. **SpringMVC 怎么处理异常？**
   `@ExceptionHandler`（局部）、`@ControllerAdvice` + `@ExceptionHandler`（全局）、`@ResponseStatus`、
   `SimpleMappingExceptionResolver`，底层都是 `HandlerExceptionResolver`。

8. **Controller 是单例吗？线程安全吗？**
   默认单例，不是线程安全的。不要在 Controller 中定义保存请求状态的成员变量，或者用 `@Scope("prototype")`。

9. **`<mvc:annotation-driven/>` 做了什么？**
   注册 `RequestMappingHandlerMapping`、`RequestMappingHandlerAdapter`、异常解析器，开启数据校验、格式化、JSON 消息转换等功能。

10. **`@ResponseBody` 怎么把对象转成 JSON？**
    通过 `HttpMessageConverter`，引入 Jackson 后使用 `MappingJackson2HttpMessageConverter`，根据返回值类型和请求的
    `Accept` 选择转换器。
