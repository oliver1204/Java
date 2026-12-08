# 手写 Tomcat（HspTomcat）学习笔记

> 本项目是韩顺平 JavaWeb 课程中的“手写 Tomcat 底层机制”实战。目标不是写一个能用于生产的服务器，而是**用 Java 基础知识（网络编程 + IO + 多线程 + OOP + 反射 + XML 解析）亲手实现 Tomcat 最核心的工作流程**：
>
> **监听端口 → 接收 HTTP 请求 → 解析成 Request 对象 → 根据 URI 找到对应 Servlet → 调用 doGet/doPost → 通过 Response 返回 HTTP 响应**
>
> 学完之后，你再看真实 Tomcat、Servlet 规范、Spring MVC 的 `DispatcherServlet`，会发现它们背后都是同一套思路。
>
> 项目按版本递进：
>
> | 版本 | 类 | 实现的能力 | 用到的 Java 基础 |
> | --- | --- | --- | --- |
> | V1 | `HspTomcatV1` | 单线程 BIO，能接收浏览器请求并返回固定内容 | 网络编程（第 21 章）、IO（第 19 章） |
> | V2 | `HspTomcatV2` + `HspRequestHandler` | 每个请求一个线程，支持并发 | 多线程（第 17 章） |
> | V3 | `HspTomcatV3` + `HspRequest`/`HspResponse` + `HspServlet` 体系 | 封装请求/响应，读取 `web.xml`，用反射创建 Servlet，按 URI 分发请求，支持静态页面和 404 | OOP、抽象类与模板模式（第 10 章）、集合（第 14 章）、反射（第 23 章）、dom4j |

---

## 目录

1. [项目结构与运行方式](#1-项目结构与运行方式)
2. [Maven 项目与 pom.xml](#2-maven-项目与-pomxml)
3. [原生 Servlet 回顾：CalServlet](#3-原生-servlet-回顾calservlet)
4. [HTTP 协议报文格式](#4-http-协议报文格式)
5. [V1：单线程 BIO 版本](#5-v1单线程-bio-版本)
6. [V2：多线程版本](#6-v2多线程版本)
7. [封装请求：HspRequest](#7-封装请求hsprequest)
8. [封装响应：HspResponse](#8-封装响应hspresponse)
9. [自定义 Servlet 规范：HspServlet → HspHttpServlet → HspCalServlet](#9-自定义-servlet-规范hspservlet--hsphttpservlet--hspcalservlet)
10. [V3：web.xml + dom4j + 反射初始化容器](#10-v3webxml--dom4j--反射初始化容器)
11. [请求分发流程：静态资源、Servlet、404](#11-请求分发流程静态资源servlet404)
12. [工具类 WebUtils](#12-工具类-webutils)
13. [一次完整请求的执行流程](#13-一次完整请求的执行流程)
14. [手写版 vs 真实 Tomcat](#14-手写版-vs-真实-tomcat)
15. [源码中的问题与改进方向](#15-源码中的问题与改进方向)
16. [面试重点](#面试重点)
17. [本章重点回顾](#本章重点回顾)

---

## 1. 项目结构与运行方式

```
hsptomcat_02_01
├── pom.xml                               Maven 配置（servlet-api、dom4j）
├── src/main/java/com/hspedu
│   ├── servlet/CalServlet.java           原生 Servlet（部署到真实 Tomcat 用）
│   ├── utils/WebUtils.java               parseInt 工具（原生 Servlet 用）
│   └── tomcat
│       ├── HspTomcatV1.java              V1：单线程
│       ├── HspTomcatV2.java              V2：多线程
│       ├── HspTomcatV3.java              V3：xml + 反射 初始化容器
│       ├── handler/HspRequestHandler.java  处理一个请求的线程（Runnable）
│       ├── http/HspRequest.java          封装 HTTP 请求（≈ HttpServletRequest）
│       ├── http/HspResponse.java         封装 HTTP 响应（≈ HttpServletResponse）
│       ├── servlet/HspServlet.java       接口（≈ javax.servlet.Servlet）
│       ├── servlet/HspHttpServlet.java   抽象类（≈ javax.servlet.http.HttpServlet）
│       ├── servlet/HspCalServlet.java    业务 Servlet：加法
│       ├── servlet/Hsp6CalServlet.java   业务 Servlet：乘法
│       └── utils/WebUtils.java           parseInt / isHtml / readHtml
├── src/main/webapp
│   ├── WEB-INF/web.xml                   Servlet 配置
│   ├── cal.html                          计算器表单
│   └── index.jsp
└── target/classes
    ├── web.xml                           ← HspTomcatV3 实际读取的是这里的副本
    └── cal.html                          ← 静态资源也从这里读取
```

**运行方式**：手写 Tomcat 不需要真实 Tomcat，直接运行 `HspTomcatV1/V2/V3` 的 `main` 方法，然后在浏览器访问：

| 版本 | 访问地址 | 结果 |
| --- | --- | --- |
| V1 | `http://localhost:8080/` | 返回 `hi, hspedu 韩顺平教育` |
| V3 | `http://localhost:8080/hspCalServlet?num1=10&num2=30` | `10 + 30 = 40 HspTomcatV3 - 反射+xml创建` |
| V3 | `http://localhost:8080/hsp6CalServlet?num1=10&num2=30` | `10 * 30 = 300 ...` |
| V3 | `http://localhost:8080/cal.html` | 返回静态页面 |
| V3 | `http://localhost:8080/abc` | `404 Not Found` |

注意：

1. V1、V2、V3 都监听 8080 端口，**同一时间只能运行一个**，否则会抛 `java.net.BindException: Address already in use`。如果本机装的真实 Tomcat 也在跑，同样会冲突。
2. V3 用 `HspTomcatV3.class.getResource("/").getPath()` 定位到 `target/classes/`，所以 `web.xml` 和 `cal.html` 要**手动拷贝一份到 `target/classes/`**（老师注释里说的“拷贝一份”）。因为这不是标准 Web 项目的部署方式，Maven 编译时不会把 `webapp` 下的文件放进 `classes`。
3. `mvn clean` 会删除 `target` 目录，拷贝的文件也会一起被删掉，需要重新拷贝。

---

## 2. Maven 项目与 pom.xml

### 2.1 Maven 坐标

一个依赖由**坐标**唯一确定：

| 标签 | 含义 | 本项目中的例子 |
| --- | --- | --- |
| `groupId` | 公司/组织/团队标识，通常是域名倒写 | `javax.servlet` |
| `artifactId` | 项目（模块）名 | `javax.servlet-api` |
| `version` | 版本 | `3.1.0` |
| `scope` | 依赖的作用范围 | `provided` |

`groupId + artifactId` 会以目录的形式存在本地仓库中，比如 `~/.m2/repository/javax/servlet/javax.servlet-api/3.1.0/`。

### 2.2 scope 依赖范围

| scope | 编译 | 测试 | 运行/打包 | 典型例子 |
| --- | --- | --- | --- | --- |
| `compile`（默认） | ✔ | ✔ | ✔ 会打进 war | dom4j、spring |
| `provided` | ✔ | ✔ | ✘ 不打包 | servlet-api（Tomcat 自带） |
| `runtime` | ✘ | ✔ | ✔ | MySQL 驱动 |
| `test` | ✘ | ✔ | ✘ | junit |

**为什么 servlet-api 要用 `provided`？** 老师的解读：Tomcat 本身的 `lib` 目录已经有 `servlet-api.jar`，我们引入它只是为了编译通过；打包发布时如果把它也带进 war，就会和 Tomcat 自带的 jar 冲突。

> 注意：本项目的手写 Tomcat 是直接在 IDEA 中运行 `main` 方法的，IDEA 运行时会把 `provided` 依赖加入 classpath，所以 `HspTomcatV3` 中 `import javax.servlet.Filter` 等也能正常使用。

### 2.3 其它配置要点

1. `<packaging>war</packaging>`：打包成 Web 应用的 war 包；普通 Java 项目是 `jar`。
2. `maven.compiler.source/target` 改成 `1.8`：指定 JDK 版本，否则 Maven 默认版本可能过低。
3. `<finalName>hsptomcat</finalName>`：打包后的名字，即 `target/hsptomcat.war`（`target/hsptomcat/` 是解压后的目录）。
4. 配置**阿里云镜像**加快下载：在 `~/.m2/settings.xml` 的 `<mirrors>` 中加入 `mirrorOf=central` 的镜像。
5. 本地仓库默认在 `~/.m2/repository`，可以在 `settings.xml` 的 `<localRepository>` 中修改。

### 2.4 Maven Web 项目标准目录

```
src/main/java        Java 源码
src/main/resources   配置文件（会被复制到 target/classes）
src/main/webapp      Web 资源（html/jsp/WEB-INF）
src/test/java        测试代码
```

`src/main/resources` 下的文件编译后会进入 `target/classes`，这也是 V3 能用 `getResource("/")` 读取到文件的位置。如果想让 `web.xml` 自动进入 `classes`，可以把它放一份到 `resources` 下（本项目是手动拷贝）。

示例代码：`pom.xml`

---

## 3. 原生 Servlet 回顾：CalServlet

手写之前，先看真实 Tomcat 中 Servlet 是怎么写的，后面每一个手写类都在模仿它。

```java
public class CalServlet extends HttpServlet {
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String strNum1 = request.getParameter("num1");   // 获取表单参数
        String strNum2 = request.getParameter("num2");
        int num1 = WebUtils.parseInt(strNum1, 0);         // 转换失败给默认值
        int num2 = WebUtils.parseInt(strNum2, 0);
        int result = num1 + num2;

        response.setContentType("text/html;charset=utf-8"); // 设置响应类型和编码，防止中文乱码
        PrintWriter writer = response.getWriter();
        writer.print("<h1>" + num1 + " + " + num2 + " = " + result + "<h1>");
        writer.flush();
        writer.close();
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doPost(request, response);   // GET 和 POST 用同一套逻辑
    }
}
```

`web.xml` 配置：

```xml
<servlet>
    <servlet-name>CalServlet</servlet-name>
    <servlet-class>com.hspedu.servlet.CalServlet</servlet-class>
</servlet>
<servlet-mapping>
    <servlet-name>CalServlet</servlet-name>
    <url-pattern>/calServlet</url-pattern>
</servlet-mapping>
```

`cal.html` 表单：`<form action="/calServlet" method="get">`，提交后浏览器发送 `GET /calServlet?num1=10&num2=20`。

要点：

1. `<servlet>` 定义“名字 → 类”，`<servlet-mapping>` 定义“URL → 名字”，两者通过 `servlet-name` 关联。**手写 Tomcat 的两个 Map 正是对应这两段配置。**
2. `HttpServlet.service()` 根据请求方法分发到 `doGet`/`doPost`，我们只需重写这两个方法。
3. `request.getParameter()` 返回的是 `String`，需要自己转换类型；转换要做异常处理（`WebUtils.parseInt` 失败时返回默认值）。
4. `response.setContentType("text/html;charset=utf-8")` 要在 `getWriter()` 之前调用，否则编码设置不生效。

示例代码：`servlet/CalServlet.java`、`webapp/WEB-INF/web.xml`、`webapp/cal.html`

---

## 4. HTTP 协议报文格式

手写 Tomcat 的本质就是：**用 Socket 读取浏览器发来的字符串，按 HTTP 格式解析；再按 HTTP 格式拼接字符串写回去。**

### 4.1 请求报文

浏览器访问 `http://localhost:8080/hspCalServlet?num1=10&num2=30` 时，服务器收到的数据：

```
GET /hspCalServlet?num1=10&num2=30 HTTP/1.1      ← 请求行：方法 空格 URI 空格 协议版本
Host: localhost:8080                              ← 请求头（多行，key: value）
User-Agent: Mozilla/5.0 ...
Accept: text/html,...
Connection: keep-alive
                                                  ← 空行（\r\n），表示请求头结束
（请求体：GET 没有；POST 的表单数据放在这里）
```

### 4.2 响应报文

```
HTTP/1.1 200 OK                                   ← 状态行：协议版本 状态码 描述
Content-Type: text/html;charset=utf-8             ← 响应头
                                                  ← 空行
<h1>10 + 30 = 40</h1>                             ← 响应体
```

用 Java 字符串表示：

```java
String respHeader = "HTTP/1.1 200 OK\r\n" +
        "Content-Type: text/html;charset=utf-8\r\n\r\n";
String resp = respHeader + "hi, hspedu 韩顺平教育";
```

### 4.3 细节

1. HTTP 规定行与行之间用 **`\r\n`**（回车换行）分隔。
2. 响应头和响应体之间必须有一个**空行**，所以最后一个响应头后面是 **`\r\n\r\n`**（老师说的“两个换行”）。少了空行，浏览器会把内容当成响应头，页面显示不出来。
3. `Content-Type` 告诉浏览器怎么解析响应体：`text/html` 当 HTML 渲染，`charset=utf-8` 指定编码；如果和实际写出的字节编码不一致，就会乱码。
4. 读取请求时，`readLine()` 读到**空字符串**（长度为 0）就说明请求头读完了。不能一直读到 `null`，因为浏览器发完请求后不会关闭连接，`readLine()` 会一直阻塞。

---

## 5. V1：单线程 BIO 版本

### 需求

能接收浏览器的请求，在控制台打印请求内容，并返回一段固定信息。

### 实现

```java
ServerSocket serverSocket = new ServerSocket(8080);          // 1. 在 8080 端口监听
while (!serverSocket.isClosed()) {
    Socket socket = serverSocket.accept();                   // 2. 阻塞等待浏览器连接

    // 3. 读取请求：字节流 → 转换流 → 缓冲字符流，方便按行读取
    InputStream inputStream = socket.getInputStream();
    BufferedReader bufferedReader =
            new BufferedReader(new InputStreamReader(inputStream, "utf-8"));
    String mes = null;
    while ((mes = bufferedReader.readLine()) != null) {
        if (mes.length() == 0) break;                        // 读到空行，请求头结束
        System.out.println(mes);
    }

    // 4. 按 HTTP 响应格式返回数据
    OutputStream outputStream = socket.getOutputStream();
    String respHeader = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: text/html;charset=utf-8\r\n\r\n";
    String resp = respHeader + "hi, hspedu 韩顺平教育";
    outputStream.write(resp.getBytes());                     // 字符串 → byte[]
    outputStream.flush();

    // 5. 关闭资源
    outputStream.close();
    inputStream.close();
    socket.close();
}
```

### 要点

1. `ServerSocket` 是服务端的“门”，`accept()` 每接受一个连接就返回一个 `Socket`，这个 `Socket` 就是服务器和该浏览器之间的数据通道。
2. 读写的数据流向：
   - 浏览器 → 服务器：`socket.getInputStream()`
   - 服务器 → 浏览器：`socket.getOutputStream()`
3. 用 `InputStreamReader` 把字节流转成字符流并**指定编码**，再用 `BufferedReader.readLine()` 按行读取，这正是第 19 章转换流和处理流的应用。
4. 写回数据后要 `close()` 或关闭 Socket，浏览器才知道响应结束（因为没有 `Content-Length`）。

### 存在的问题

V1 是**单线程**的：`accept()` 拿到一个连接后，要等这个请求处理完才能回到循环接受下一个连接。如果某个请求处理很慢，后面所有浏览器都要排队。→ V2 用多线程解决。

示例代码：`tomcat/HspTomcatV1.java`

---

## 6. V2：多线程版本

### 需求

多个浏览器同时访问时能并发处理。

### 实现思路

主线程只负责 `accept()`，每来一个连接，就创建一个线程去处理它：

```java
public class HspTomcatV2 {
    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(8080);
        while (!serverSocket.isClosed()) {
            Socket socket = serverSocket.accept();
            // 把 socket 交给线程对象，主线程立刻回去 accept 下一个连接
            HspRequestHandler hspRequestHandler = new HspRequestHandler(socket);
            new Thread(hspRequestHandler).start();
        }
    }
}
```

```java
public class HspRequestHandler implements Runnable {   // 一个对象处理一个 HTTP 请求
    private Socket socket = null;

    public HspRequestHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        // 在这里对浏览器进行 IO 交互：读请求、写响应
        // 可以打印 Thread.currentThread().getName()，观察到不同请求由不同线程处理
    }
}
```

### 要点

1. 用**实现 `Runnable`** 的方式创建线程（第 17 章），`socket` 通过构造器传入，每个线程持有自己的 `socket`，互不干扰。
2. `run()` 方法里一定要在 `finally` 中关闭 `socket`，防止出现异常时连接泄漏：

```java
} finally {
    if (socket != null) {
        try { socket.close(); } catch (IOException e) { e.printStackTrace(); }
    }
}
```

3. 浏览器访问一个页面时，往往还会自动请求 `/favicon.ico`，所以控制台常看到**一次访问打印两次请求**，这是正常现象。
4. 这种“**一个连接一个线程**”的模型就是传统的 **BIO 模型**。缺点是线程创建/销毁开销大，并发量高时线程数会暴涨；真实 Tomcat 使用**线程池 + NIO**（见第 14 节）。

示例代码：`tomcat/HspTomcatV2.java`、`tomcat/handler/HspRequestHandler.java`

---

## 7. 封装请求：HspRequest

### 作用

把浏览器发来的 HTTP 请求字符串解析成对象，提供 `getMethod()`、`getUri()`、`getParameter()` 等方法。**等价于原生 Servlet 的 `HttpServletRequest`。**

以 `GET /hspCalServlet?num1=10&num2=30 HTTP/1.1` 为例，要得到：

| 属性 | 值 |
| --- | --- |
| `method` | `GET` |
| `uri` | `/hspCalServlet` |
| `parametersMapping` | `{num1=10, num2=30}` |

### 解析流程

```java
public HspRequest(InputStream inputStream) {
    this.inputStream = inputStream;
    encapHttpRequest();                  // 创建对象时就完成解析
}

private void encapHttpRequest() {
    BufferedReader bufferedReader =
            new BufferedReader(new InputStreamReader(inputStream, "utf-8"));
    // 1. 只读第一行：请求行
    String requestLine = bufferedReader.readLine();
    // 2. 按空格分割：["GET", "/hspCalServlet?num1=10&num2=30", "HTTP/1.1"]
    String[] requestLineArr = requestLine.split(" ");
    method = requestLineArr[0];

    // 3. 看 URI 里有没有 ?，判断是否带参数
    int index = requestLineArr[1].indexOf("?");
    if (index == -1) {
        uri = requestLineArr[1];                          // 没有参数
    } else {
        uri = requestLineArr[1].substring(0, index);      // [0, index) → /hspCalServlet
        String parameters = requestLineArr[1].substring(index + 1);  // num1=10&num2=30
        // 4. 按 & 分割出每一对参数，再按 = 分割出参数名和参数值
        String[] parametersPair = parameters.split("&");  // ["num1=10", "num2=30"]
        for (String parameterPair : parametersPair) {
            String[] parameterVal = parameterPair.split("=");   // ["num1", "10"]
            if (parameterVal.length == 2) {               // 过滤 num1= 这种没有值的参数
                parametersMapping.put(parameterVal[0], parameterVal[1]);
            }
        }
    }
    // 5. 不能关闭流！inputStream 和 socket 关联，关闭流会导致 socket 被关闭
}

public String getParameter(String name) {
    if (parametersMapping.containsKey(name)) {
        return parametersMapping.get(name);
    } else {
        return "";                       // 没有该参数返回空串（原生 Servlet 返回 null）
    }
}
```

### 细节

1. 参数用 `HashMap<String, String>` 存放，“参数名 → 参数值”，查找是 O(1)。
2. **不能在 `HspRequest` 中关闭 `inputStream`**：关闭 Socket 的输入流会同时关闭 Socket，后面 `HspResponse` 就没法写回数据了。
3. 用户提交 `/hspCalServlet?`（问号后为空）时，`"".split("&")` 得到 `[""]`，再 `split("=")` 长度为 1，会被 `length == 2` 的判断过滤掉，不会出错。
4. 只处理了 **GET 请求**：参数在请求行的 URI 中。POST 的表单参数在**请求体**里，需要在读完请求头后，根据 `Content-Length` 再读取请求体，本项目没有实现（老师注释：“老韩这里考虑的是 GET 请求”）。
5. **“先死后活”**：老师的教学方法，先把功能写死跑通（比如固定的响应头），再逐步改成灵活的写法。

示例代码：`tomcat/http/HspRequest.java`

---

## 8. 封装响应：HspResponse

### 作用

封装和 Socket 关联的 `OutputStream`，通过它把 HTTP 响应写回浏览器。**等价于原生 Servlet 的 `HttpServletResponse`。**

```java
public class HspResponse {
    private OutputStream outputStream = null;

    // 写死的响应头（先死后活），子类拼接响应体前加上它
    public static final String respHeader = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: text/html;charset=utf-8\r\n\r\n";

    public HspResponse(OutputStream outputStream) {   // 传入的是 socket.getOutputStream()
        this.outputStream = outputStream;
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }
}
```

### 要点

1. `respHeader` 是 `public static final` 常量，所有 Servlet 共享同一个响应头。
2. 业务 Servlet 中写回数据的固定写法：

```java
OutputStream outputStream = response.getOutputStream();
String respMes = HspResponse.respHeader + "<h1>...</h1>";
outputStream.write(respMes.getBytes());
outputStream.flush();
outputStream.close();
```

3. 可扩展的方向（老师留的思考）：增加 `setContentType()`、`setStatus()`、`getWriter()` 等方法，让响应头可以动态设置，而不是写死 200 和 `text/html`。

示例代码：`tomcat/http/HspResponse.java`

---

## 9. 自定义 Servlet 规范：HspServlet → HspHttpServlet → HspCalServlet

### 9.1 三层结构

模仿 Servlet 规范的 `Servlet`（接口）→ `GenericServlet`/`HttpServlet`（抽象类）→ 用户 Servlet：

```
HspServlet（接口）            init() / service() / destroy()   ← 定义规范
    ▲ implements
HspHttpServlet（抽象类）      实现 service()：按请求方法分发
                              声明抽象方法 doGet() / doPost()  ← 模板方法模式
    ▲ extends
HspCalServlet / Hsp6CalServlet  实现 doGet/doPost：写业务逻辑
```

### 9.2 HspServlet 接口

```java
public interface HspServlet {
    void init() throws Exception;
    void service(HspRequest request, HspResponse response) throws IOException;
    void destroy();
}
```

老师只保留了 Servlet 生命周期的三个核心方法：`init`（初始化）、`service`（处理请求）、`destroy`（销毁）。“先搭建结构，后面再写内容。”

### 9.3 HspHttpServlet 抽象类：模板方法模式

```java
public abstract class HspHttpServlet implements HspServlet {
    @Override
    public void service(HspRequest request, HspResponse response) throws IOException {
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            this.doGet(request, response);          // 动态绑定：调用子类的 doGet
        } else if ("POST".equalsIgnoreCase(request.getMethod())) {
            this.doPost(request, response);
        }
    }
    public abstract void doGet(HspRequest request, HspResponse response);
    public abstract void doPost(HspRequest request, HspResponse response);
}
```

要点：

1. **模板设计模式**（第 10 章抽象类）：父类 `service()` 定好处理流程（判断请求方法 → 分发），具体步骤 `doGet/doPost` 留给子类实现。
2. **动态绑定**（第 8 章多态）：容器中存放的引用类型是 `HspHttpServlet`，运行类型是 `HspCalServlet`。调用 `service()` 时执行父类方法，而 `service()` 里的 `this.doGet()` 根据**运行类型**调用子类重写的 `doGet()`。
3. `equalsIgnoreCase` 忽略大小写比较，`get`/`GET` 都能匹配。
4. `HspHttpServlet` 实现了接口，但没有实现 `init()`/`destroy()`，因为它是抽象类，可以把这两个方法留给子类实现。

### 9.4 业务 Servlet

```java
public class HspCalServlet extends HspHttpServlet {
    @Override
    public void doGet(HspRequest request, HspResponse response) {
        int num1 = WebUtils.parseInt(request.getParameter("num1"), 0);
        int num2 = WebUtils.parseInt(request.getParameter("num2"), 0);
        int sum = num1 + num2;
        OutputStream outputStream = response.getOutputStream();
        String respMes = HspResponse.respHeader
                + "<h1>" + num1 + " + " + num2 + " = " + sum + " HspTomcatV3 - 反射+xml创建</h1>";
        try {
            outputStream.write(respMes.getBytes());
            outputStream.flush();
            outputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void doPost(HspRequest request, HspResponse response) {
        this.doGet(request, response);
    }
    // init()、destroy() 空实现
}
```

`Hsp6CalServlet` 结构完全相同，只是把加法改成乘法，用来演示“**新增一个 Servlet 只需要写一个类 + 在 web.xml 中配置，不用改容器代码**”。

示例代码：`tomcat/servlet/` 下的 4 个类

---

## 10. V3：web.xml + dom4j + 反射初始化容器

### 10.1 为什么需要 V3

V2 阶段如果要调用 `HspCalServlet`，只能在 `HspRequestHandler` 中写死：

```java
HspCalServlet hspCalServlet = new HspCalServlet();
hspCalServlet.doGet(hspRequest, hspResponse);
```

每增加一个 Servlet 就要改 Handler 的代码，违反开闭原则。V3 的思路和第 23 章“反射的引出”完全一样：**把类名写在配置文件里，程序读取配置后用反射创建对象。**

### 10.2 两个核心容器

```java
// 容器 1：servlet-name → Servlet 实例
public static final ConcurrentHashMap<String, HspHttpServlet>
        servletMapping = new ConcurrentHashMap<>();

// 容器 2：url-pattern → servlet-name
public static final ConcurrentHashMap<String, String>
        servletUrlMapping = new ConcurrentHashMap<>();
```

和 `web.xml` 的对应关系：

```xml
<servlet>                         →  servletMapping.put("HspCalServlet", new HspCalServlet())
    <servlet-name>HspCalServlet</servlet-name>
    <servlet-class>com.hspedu.tomcat.servlet.HspCalServlet</servlet-class>
</servlet>
<servlet-mapping>                 →  servletUrlMapping.put("/hspCalServlet", "HspCalServlet")
    <servlet-name>HspCalServlet</servlet-name>
    <url-pattern>/hspCalServlet</url-pattern>
</servlet-mapping>
```

查找一个 Servlet 需要两步：`uri → servletName → servlet 实例`。

要点：

1. 用 `ConcurrentHashMap` 而不是 `HashMap`：容器会被多个处理请求的线程同时访问，`ConcurrentHashMap` 是线程安全的（第 14 章 Map、第 17 章线程同步）。
2. 容器声明为 `public static final`，在 `HspRequestHandler` 中可以直接用 `HspTomcatV3.servletMapping` 访问。
3. 源码中还声明了 `sessionMapping`、`filterUrlMapping`、`filterMapping` 三个容器，老师用来说明“真实 Tomcat 还维护了 Session 容器和 Filter 容器”，本项目没有使用。
4. **每个 Servlet 只创建一个实例**（单例），所有请求共享它。这和真实 Tomcat 一致，也意味着 Servlet 中不要定义会被修改的成员变量，否则有线程安全问题。

### 10.3 init()：读取 web.xml 初始化容器

```java
public void init() {
    // 1. 得到 target/classes/ 的绝对路径
    String path = HspTomcatV3.class.getResource("/").getPath();
    // 2. 使用 dom4j 读取 web.xml
    SAXReader saxReader = new SAXReader();
    try {
        Document document = saxReader.read(new File(path + "web.xml"));
        Element rootElement = document.getRootElement();          // <web-app>
        List<Element> elements = rootElement.elements();          // 根元素下的所有子元素
        for (Element element : elements) {
            if ("servlet".equalsIgnoreCase(element.getName())) {
                // 3. <servlet>：用反射创建实例放入 servletMapping
                Element servletName = element.element("servlet-name");
                Element servletClass = element.element("servlet-class");
                servletMapping.put(servletName.getText(),
                        (HspHttpServlet) Class.forName(servletClass.getText().trim()).newInstance());
            } else if ("servlet-mapping".equalsIgnoreCase(element.getName())) {
                // 4. <servlet-mapping>：放入 servletUrlMapping
                Element servletName = element.element("servlet-name");
                Element urlPatter = element.element("url-pattern");
                servletUrlMapping.put(urlPatter.getText(), servletName.getText());
            }
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
    System.out.println("servletMapping= " + servletMapping);
    System.out.println("servletUrlMapping= " + servletUrlMapping);
}
```

### 10.4 dom4j 常用 API

| API | 作用 |
| --- | --- |
| `new SAXReader()` | 创建解析器 |
| `saxReader.read(File)` | 读取 XML，得到 `Document` |
| `document.getRootElement()` | 得到根元素 |
| `element.elements()` | 得到所有直接子元素 |
| `element.element("name")` | 得到指定名字的第一个子元素 |
| `element.getName()` | 元素的标签名 |
| `element.getText()` | 元素的文本内容 |

### 10.5 细节

1. `getResource("/")` 返回 classpath 根目录（即 `target/classes/`）的 URL，`getPath()` 得到路径字符串。
2. `servletClass.getText().trim()`：去掉 XML 中可能存在的空格和换行，否则 `Class.forName` 会抛 `ClassNotFoundException`。
3. `Class.forName(全类名).newInstance()`：反射调用无参构造器创建对象，所以业务 Servlet **必须有无参构造器**。`Class.newInstance()` 在 JDK 9 被标记为过时，推荐写法是 `getDeclaredConstructor().newInstance()`。
4. 反射得到的是 `Object`，需要向下转型为 `HspHttpServlet` 才能放进容器。
5. `main` 方法中先 `init()` 初始化容器，再 `run()` 启动监听，顺序不能反。
6. `run()` 方法和 V2 完全一样：`accept()` + 每个请求一个 `HspRequestHandler` 线程。

示例代码：`tomcat/HspTomcatV3.java`、`target/classes/web.xml`

---

## 11. 请求分发流程：静态资源、Servlet、404

V3 中 `HspRequestHandler.run()` 的完整逻辑：

```java
HspRequest hspRequest = new HspRequest(socket.getInputStream());      // 1. 封装请求
HspResponse hspResponse = new HspResponse(socket.getOutputStream());  // 2. 封装响应
String uri = hspRequest.getUri();

// 3. 静态资源：uri 以 .html 结尾，直接读取文件返回
if (WebUtils.isHtml(uri)) {
    String content = WebUtils.readHtml(uri.substring(1));   // "/cal.html" → "cal.html"
    content = HspResponse.respHeader + content;
    OutputStream outputStream = hspResponse.getOutputStream();
    outputStream.write(content.getBytes());
    outputStream.flush();
    outputStream.close();
    socket.close();
    return;
}

// 4. 动态资源：uri → servletName → servlet 实例
String servletName = HspTomcatV3.servletUrlMapping.get(uri);
if (servletName == null) {
    servletName = "";       // ConcurrentHashMap 的 get 不能传 null，否则 NPE
}
HspHttpServlet hspHttpServlet = HspTomcatV3.servletMapping.get(servletName);

if (hspHttpServlet != null) {
    hspHttpServlet.service(hspRequest, hspResponse);   // 5. 动态绑定到子类的 doGet/doPost
} else {
    // 6. 找不到对应的 Servlet，返回 404 提示
    String resp = HspResponse.respHeader + "<h1>404 Not Found</h1>";
    OutputStream outputStream = hspResponse.getOutputStream();
    outputStream.write(resp.getBytes());
    outputStream.flush();
    outputStream.close();
}
socket.close();
```

要点：

1. **静态资源 vs 动态资源**：静态资源（html、css、图片）直接读文件返回；动态资源交给 Servlet 执行代码生成内容。真实 Tomcat 中静态资源由内置的 `DefaultServlet` 处理。
2. `uri.substring(1)` 去掉开头的 `/`，因为 `readHtml` 拼接的路径 `path` 已经以 `/` 结尾。
3. `servletName` 为 `null` 时要改成 `""`：**`ConcurrentHashMap` 的 key 和 value 都不能为 `null`**，`get(null)` 会抛 `NullPointerException`（`HashMap` 则允许）。
4. 老师在注释中预告了 **Filter 机制**：在调用 Servlet 之前，先用 uri 去 `filterUrlMapping` 匹配，匹配上就先调用 Filter 的 `doFilter()`，没匹配上再走 Servlet/静态资源。这就是“过滤、拦截、权限 → Handler → 分发”的思想，后面学 Spring MVC 的拦截器和 `DispatcherServlet` 时会再见到。
5. 当前的 404 响应的状态行仍然是 `200 OK`，只是内容写着 404；规范做法是状态行写 `HTTP/1.1 404 Not Found`。

示例代码：`tomcat/handler/HspRequestHandler.java`

---

## 12. 工具类 WebUtils

项目中有两个 `WebUtils`：

| 类 | 方法 | 用途 |
| --- | --- | --- |
| `com.hspedu.utils.WebUtils` | `parseInt` | 原生 `CalServlet` 和手写 Servlet 都在用 |
| `com.hspedu.tomcat.utils.WebUtils` | `parseInt`、`isHtml`、`readHtml` | 手写 Tomcat 处理静态资源 |

```java
// 字符串转 int，失败返回默认值（防御式编程，避免页面因为输入错误而报 500）
public static int parseInt(String strNum, int defaultVal) {
    try {
        return Integer.parseInt(strNum);
    } catch (NumberFormatException e) {
        System.out.println(strNum + " 不能转成数字");
    }
    return defaultVal;
}

// 判断是否是 html 静态资源
public static boolean isHtml(String uri) {
    return uri.endsWith(".html");
}

// 按文件名读取 classpath 根目录下的文件内容
public static String readHtml(String filename) {
    String path = com.hspedu.utils.WebUtils.class.getResource("/").getPath();
    StringBuilder stringBuilder = new StringBuilder();
    try {
        BufferedReader bufferedReader = new BufferedReader(new FileReader(path + filename));
        String buf = "";
        while ((buf = bufferedReader.readLine()) != null) {
            stringBuilder.append(buf);
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
    return stringBuilder.toString();
}
```

细节：

1. 两个同名类在不同包中，用**全类名**区分（第 8 章包）。`readHtml` 中写的就是 `com.hspedu.utils.WebUtils.class`，只是借用它来定位 classpath 根目录，换成任意一个类效果相同。
2. 用 `StringBuilder` 拼接（单线程、效率高，第 13 章）。
3. `readLine()` 会去掉行尾的换行符，所以读出来的 HTML 是一整行，对浏览器渲染没有影响。
4. 有两点不严谨：`BufferedReader` 没有关闭（应使用 try-with-resources）；`FileReader` 使用平台默认编码读取（详见第 15 节）。

示例代码：`tomcat/utils/WebUtils.java`、`utils/WebUtils.java`

---

## 13. 一次完整请求的执行流程

以访问 `http://localhost:8080/hspCalServlet?num1=10&num2=30` 为例：

```
【启动阶段】
HspTomcatV3.main()
  ├─ init()：dom4j 读取 target/classes/web.xml
  │     ├─ <servlet>         → 反射创建 HspCalServlet → servletMapping
  │     └─ <servlet-mapping> → servletUrlMapping
  └─ run()：new ServerSocket(8080)，循环 accept()

【请求阶段】
浏览器发送 GET /hspCalServlet?num1=10&num2=30 HTTP/1.1
  └─ accept() 返回 socket → new Thread(new HspRequestHandler(socket)).start()
        └─ run()
            ├─ new HspRequest(inputStream)：解析出 method=GET、uri=/hspCalServlet、参数 Map
            ├─ new HspResponse(outputStream)
            ├─ isHtml(uri)? 否
            ├─ servletUrlMapping.get("/hspCalServlet") → "HspCalServlet"
            ├─ servletMapping.get("HspCalServlet")    → HspCalServlet 实例
            ├─ hspHttpServlet.service(req, resp)
            │     └─ GET → this.doGet()（动态绑定到 HspCalServlet.doGet）
            │           └─ 计算 10+30，写回 "HTTP/1.1 200 OK ... <h1>10 + 30 = 40 ...</h1>"
            └─ socket.close()
浏览器收到响应并渲染页面
```

**本项目串联的 Java 基础**：

| 知识点 | 在项目中的体现 |
| --- | --- |
| 网络编程 | `ServerSocket`、`Socket`、`accept()` |
| IO 流 | 转换流 `InputStreamReader`、`BufferedReader.readLine()`、`OutputStream.write()` |
| 多线程 | `HspRequestHandler implements Runnable`，一个请求一个线程 |
| 集合 | `HashMap` 存参数、`ConcurrentHashMap` 存 Servlet 容器 |
| 字符串 | `split`、`indexOf`、`substring`、`equalsIgnoreCase`、`StringBuilder` |
| OOP | 接口 → 抽象类 → 实现类、模板模式、动态绑定、封装 Request/Response |
| 反射 | `Class.forName().newInstance()` 根据配置创建对象 |
| 异常 | `parseInt` 失败给默认值、`finally` 关闭 socket |
| XML 解析 | dom4j 读取 `web.xml` |

---

## 14. 手写版 vs 真实 Tomcat

| 方面 | 手写 HspTomcat | 真实 Tomcat |
| --- | --- | --- |
| IO 模型 | BIO，一个连接一个线程 | Connector 默认 NIO（Tomcat 8.5 起移除了 BIO 连接器），也支持 NIO2、APR |
| 线程管理 | 每次 `new Thread` | 线程池（`maxThreads` 默认 200） |
| 请求解析 | 只解析请求行，只支持 GET | 完整解析请求行、请求头、请求体，支持各种方法、编码、分块传输 |
| 响应 | 响应头写死 200 + `text/html` | 动态状态码和响应头，`Content-Length`/分块传输，支持长连接 keep-alive |
| Servlet 生命周期 | 声明了 `init`/`destroy` 但从未调用 | 首次请求（或 `load-on-startup`）时 `init` 一次，每次请求 `service`，关闭时 `destroy` |
| 容器结构 | 两个 Map | Server → Service → Connector + Engine → Host → Context → Wrapper |
| URL 匹配 | 只支持精确匹配 | 精确匹配、路径匹配 `/xxx/*`、扩展名匹配 `*.do`、默认 `/` |
| 其它 | 无 | Filter、Listener、Session、JSP、类加载器隔离、热部署等 |

**核心思想是一致的**：Connector 负责网络通信并把字节流转换成 `Request`/`Response` 对象；Container 负责根据 URL 找到 Servlet 并调用它。

---

## 15. 源码中的问题与改进方向

学习时可以留意以下问题，也可以作为自己动手改进的练习。

1. **`src/main/webapp/WEB-INF/web.xml` 不能直接拷给 V3 用**：这个文件现在配置的是原生 `CalServlet`（继承 `HttpServlet`）和一个不存在的 `com.hspedu.session.CreateSession`。如果把它拷到 `target/classes/` 给 V3 读取，强转 `(HspHttpServlet)` 会抛 `ClassCastException`；而且 `try-catch` 包在整个 `for` 循环外面，一个配置出错就会导致后面的配置全部没有加载。目前 `target/classes/web.xml` 是专门给 V3 用的版本（只配置了 `HspCalServlet` 和 `Hsp6CalServlet`）。改进：把 `try-catch` 放到循环内部，单个配置失败时跳过并打印日志。
2. **`HspRequest` 中无效的判断**：`!"".equals(parametersPair)` 是拿字符串和数组比较，永远为 `true`，起不到“防止 `/hspCalServlet?`”的作用，真正起作用的是 `parameterVal.length == 2`。
3. **请求行可能为 `null`**：浏览器有时会建立连接后不发数据（预连接），`readLine()` 返回 `null`，`requestLine.split(" ")` 会抛 `NullPointerException`。改进：判断为 `null` 时直接关闭连接。
4. **参数没有 URL 解码**：浏览器会把中文、空格等编码成 `%E4%BD%A0` 这样的形式，需要用 `URLDecoder.decode(value, "utf-8")` 解码。
5. **不支持 POST**：表单 `method="post"` 时参数在请求体中，需要读完请求头后，按 `Content-Length` 读取请求体再解析。
6. **编码不一致**：
   - 响应头声明 `charset=utf-8`，但 `getBytes()` 使用平台默认编码。在 macOS/Linux 上默认是 UTF-8 没有问题；在中文 Windows（JDK 18 之前默认 GBK）上中文会乱码。应写成 `getBytes(StandardCharsets.UTF_8)`。
   - `readHtml` 中的 `FileReader` 同样使用默认编码，可改成 `new InputStreamReader(new FileInputStream(...), StandardCharsets.UTF_8)`。
7. **404 的状态码不对**：状态行仍然是 `HTTP/1.1 200 OK`，应返回 `HTTP/1.1 404 Not Found`。
8. **Servlet 生命周期不完整**：`init()` 和 `destroy()` 从未被调用。改进：反射创建实例后调用 `init()`；可以用 `Runtime.getRuntime().addShutdownHook()` 在关闭时调用 `destroy()`。
9. **资源关闭**：`readHtml` 的 `BufferedReader` 没有关闭；没有设置 Socket 超时，客户端连上不发数据时线程会一直阻塞在 `readLine()`（可以用 `socket.setSoTimeout()`）。
10. **线程模型**：每个请求 `new Thread`，高并发时线程数失控。改进：用 `ThreadPoolExecutor` 线程池；再进一步可以改为 NIO（`Selector` + `Channel`）。
11. **静态资源只支持 `.html`**：可以根据扩展名设置不同的 `Content-Type`（`text/css`、`image/png` 等），图片等二进制文件要用字节流读取，不能用 `BufferedReader`。
12. **`cal.html` 的表单地址**：`action="/calServlet"` 指向的是原生 `CalServlet`，在手写 Tomcat 中访问会返回 404；如果想用手写版计算，可以把 action 改成 `/hspCalServlet`。

---

## 面试重点

### 一、Tomcat 与 Servlet 基础

### Q1：Tomcat 是什么？Web 服务器和 Servlet 容器有什么区别？【高频】

- **Web 服务器**（如 Nginx、Apache HTTP Server）主要处理 HTTP 请求、返回静态资源，以及做反向代理、负载均衡。
- **Servlet 容器**负责管理 Servlet 的生命周期，把 HTTP 请求封装成 `HttpServletRequest`/`HttpServletResponse`，并根据 URL 调用对应的 Servlet。
- **Tomcat** 是 Apache 开源的 Servlet 容器（同时实现了 JSP、WebSocket 等规范），自带 HTTP 连接器，所以也能独立作为 Web 服务器使用。生产环境常见的部署方式是 Nginx 在前面处理静态资源和负载均衡，后面转发给多个 Tomcat。
- 同类产品：Jetty、Undertow；Spring Boot 默认内嵌 Tomcat。

### Q2：Servlet 的生命周期？【高频】

1. **加载和实例化**：默认在**第一次请求**时，容器通过反射调用无参构造器创建实例；如果配置了 `<load-on-startup>`（非负数），则在容器启动时创建，数字越小越先加载。
2. **初始化**：调用 `init(ServletConfig)`，**只调用一次**。
3. **处理请求**：每次请求调用 `service()`，`HttpServlet.service()` 再根据请求方法分发到 `doGet`/`doPost` 等。
4. **销毁**：容器关闭或应用卸载时调用 `destroy()`，只调用一次，然后实例被垃圾回收。

对应本项目：`HspServlet` 声明了这三个方法，但手写版只实现了 `service()` 的调用（详见上文第 9、15 节）。

### Q3：Servlet 是单例的吗？线程安全吗？【高频】

- 在一个 Web 应用中，同一个 `<servlet>` 配置**只有一个实例**（本项目的 `servletMapping` 也是这样）。
- 多个请求由多个线程**同时调用同一个实例的 `service()`**，所以 Servlet **不是线程安全的**。
- 正确做法：
  1. 不要在 Servlet 中定义会被修改的成员变量，数据放在局部变量中（局部变量在各自线程的栈中）；
  2. 必须共享的状态使用线程安全的类（`AtomicInteger`、`ConcurrentHashMap`）或加锁；
  3. `SingleThreadModel` 接口早已废弃（Servlet 2.4 起），不要使用。

### Q4：`HttpServlet` 的 `service()` 方法做了什么？为什么一般只重写 doGet/doPost？【中频】

- `service()` 获取请求方法（GET、POST、PUT、DELETE、HEAD、OPTIONS、TRACE），然后调用对应的 `doXxx()`。这是**模板方法模式**：父类固定流程，子类实现具体步骤。
- 如果重写了 `service()` 而不调用 `super.service()`，`doGet`/`doPost` 就不会再被调用。
- 默认的 `doGet`/`doPost` 会返回 405（Method Not Allowed），所以我们需要重写自己要支持的方法。本项目的 `HspHttpServlet` 正是这个机制的简化版。

### Q5：`<url-pattern>` 有哪些匹配规则？优先级是什么？【中频】

| 类型 | 写法 | 例子 |
| --- | --- | --- |
| 精确匹配 | `/xxx` | `/hspCalServlet` |
| 路径匹配 | `/xxx/*` | `/user/*`、`/*` |
| 扩展名匹配 | `*.xxx` | `*.do`、`*.action` |
| 默认匹配 | `/` | 其它都匹配不上时使用 |

- 优先级：**精确匹配 > 最长路径匹配 > 扩展名匹配 > 默认 `/`**。
- 扩展名匹配不能带 `/` 前缀，`/user/*.do` 是非法写法。
- `/` 和 `/*` 的区别：`/` 会覆盖 Tomcat 的 `DefaultServlet`，但不会拦截 `.jsp`；`/*` 会拦截所有请求（包括 jsp）。Spring MVC 的 `DispatcherServlet` 通常配置为 `/`。

### Q6：请求转发（forward）和重定向（redirect）的区别？【高频】

| 对比 | 转发 `request.getRequestDispatcher(url).forward()` | 重定向 `response.sendRedirect(url)` |
| --- | --- | --- |
| 发生位置 | 服务器内部 | 浏览器重新发起请求 |
| 请求次数 | 1 次 | 2 次（第一次响应 302 + `Location` 头） |
| 地址栏 | 不变 | 变成新地址 |
| request 域数据 | 可以共享 | 不能共享 |
| 能否访问外部资源 | 只能是本应用内的资源 | 可以重定向到任意 URL |
| 能否访问 `WEB-INF` | 可以 | 不可以 |

### Q7：Servlet、Filter、Listener 的执行顺序？【中频】

- 启动时：**Listener（`ServletContextListener.contextInitialized`）→ Filter（`init`）→ `load-on-startup` 的 Servlet**。
- 请求时：**Filter 链（按 `filter-mapping` 的配置顺序）→ Servlet → 逆序回到各 Filter**。
- 关闭时：Servlet `destroy` → Filter `destroy` → Listener `contextDestroyed`。
- Filter 常用于编码设置、登录校验、日志、跨域等；本项目源码中预留了 `filterUrlMapping`、`filterMapping` 两个容器，演示了“先匹配 Filter 再分发到 Servlet”的思路。

### Q8：Session 的原理？Cookie 和 Session 的关系？【高频】

- 第一次调用 `request.getSession()` 时，服务器创建一个 `HttpSession` 对象，生成唯一的 Session ID，存到服务器内存中（本项目的 `sessionMapping` 就是在模拟这个容器）。
- 响应时通过 `Set-Cookie: JSESSIONID=xxx` 把 ID 发给浏览器；浏览器之后的请求自动带上这个 Cookie，服务器据此找到对应的 Session。
- Session 默认超时 30 分钟（`web.xml` 的 `<session-timeout>`），超时或调用 `invalidate()` 后销毁。
- 浏览器禁用 Cookie 时可以用 URL 重写（`response.encodeURL()`）传递 `JSESSIONID`。
- 分布式部署时 Session 不共享，常见解决方案：Session 粘滞、Session 复制、Redis 集中存储（Spring Session）、改用 JWT 等无状态 Token。

### 二、Tomcat 架构与原理

### Q9：Tomcat 的整体架构是怎样的？【高频】

```
Server（一个 Tomcat 实例）
└── Service（可以有多个）
    ├── Connector（连接器，可以有多个，如 HTTP:8080、AJP:8009）
    │     ├── Endpoint：网络通信（Socket 监听、接收连接）
    │     ├── Processor：按协议（HTTP/1.1、AJP）解析字节流
    │     └── Adapter：把 Tomcat 的 Request 转成标准的 ServletRequest
    └── Container（Engine）
          └── Host（虚拟主机，如 localhost）
                └── Context（一个 Web 应用）
                      └── Wrapper（一个 Servlet）
```

- **Connector** 负责对外：网络通信 + 协议解析，相当于本项目的 `ServerSocket` + `HspRequestHandler` + `HspRequest`。
- **Container** 负责对内：根据 URL 一层层找到具体的 Servlet 并调用，相当于本项目的 `servletUrlMapping` + `servletMapping` 查找。
- 容器内部通过 **Pipeline-Valve**（责任链模式）逐层传递请求。
- `Mapper` 组件负责根据“域名 + 路径”定位到 Host → Context → Wrapper。

### Q10：一个 HTTP 请求在 Tomcat 中的处理流程？【高频】

1. 浏览器发起 TCP 连接，Connector 的 `Endpoint`（NIO 模式下由 Acceptor 线程接收连接，Poller 线程监听读事件）拿到 Socket。
2. 有数据可读时，交给**线程池**中的工作线程，由 `Processor` 解析 HTTP 报文，生成 Tomcat 内部的 `Request`/`Response`。
3. `Adapter`（`CoyoteAdapter`）将其转换为 `HttpServletRequest`/`HttpServletResponse`，并通过 `Mapper` 找到对应的 Host、Context、Wrapper。
4. 请求依次经过 Engine → Host → Context → Wrapper 的 Pipeline，最后进入 **Filter 链**，然后调用 Servlet 的 `service()`。
5. Servlet 写出响应，Connector 把响应按 HTTP 格式发回浏览器。

手写版把这些步骤压缩成了：`accept → new Thread → 解析请求行 → 两次 Map 查找 → service()`（详见上文第 13 节）。

### Q11：Tomcat 的 Connector 支持哪些 IO 模型？BIO 和 NIO 有什么区别？【高频】

| 模型 | 说明 | 版本情况 |
| --- | --- | --- |
| BIO | 一个连接占用一个线程，线程阻塞在读写上 | Tomcat 7 默认；**Tomcat 8.5 / 9 起已移除** |
| NIO | 基于 `Selector` 多路复用，少量线程监听大量连接，有数据时才交给工作线程 | **Tomcat 8 起默认** |
| NIO2 | 基于 JDK 7 的 AIO（异步 IO） | Tomcat 8 起支持 |
| APR | 通过 JNI 调用本地库，性能高，常用于 SSL | 需要安装本地库，Tomcat 10.1 起移除 APR 连接器（APR 仍可用于 OpenSSL） |

- 本项目就是典型的 **BIO**：`accept()`、`readLine()` 都会阻塞线程，一个连接一个线程。连接数一多，线程数就会暴涨，大量线程处于阻塞等待状态。
- NIO 中，连接的建立和读写事件由少数线程通过 `Selector` 统一管理，只有真正有数据要处理时才占用工作线程，所以能支持更多连接。

### Q12：Tomcat 线程池的核心参数？如何调优？【中频】

| 参数 | 含义 | 默认值 |
| --- | --- | --- |
| `maxThreads` | 最大工作线程数 | 200 |
| `minSpareThreads` | 最小空闲线程数 | 10 |
| `maxConnections` | 最大连接数（NIO） | Tomcat 9 起 NIO 为 8192（8.5 为 10000） |
| `acceptCount` | 连接数达到上限后，操作系统层面的等待队列长度 | 100 |
| `connectionTimeout` | 连接超时时间 | 20000 ms（默认 server.xml 中的配置） |

- 当连接数超过 `maxConnections`，新连接会进入 `acceptCount` 队列；队列也满了，客户端就会连接超时或被拒绝。
- Tomcat 的线程池扩展了 JDK 的 `ThreadPoolExecutor`：**先创建线程到 `maxThreads`，满了再放入队列**，这和 JDK 线程池“先放队列，队列满了才扩容到最大线程数”的顺序相反，更适合 IO 密集的 Web 请求。
- 调优：根据业务是 CPU 密集还是 IO 密集、压测结果调整 `maxThreads`；在 Spring Boot 中通过 `server.tomcat.threads.max` 等配置。

### Q13：Tomcat 的类加载机制？为什么要打破双亲委派？【高频】

- **原因**：一个 Tomcat 中可以部署多个 Web 应用，不同应用可能依赖**同一个类库的不同版本**（如 Spring 4 和 Spring 5），需要相互隔离；同时 Tomcat 自身的类也要和应用的类隔离。
- **类加载器层次**（Tomcat 6 之后的默认结构）：`Bootstrap → Platform/Extension → Application(System) → Common → WebAppClassLoader`（每个 Web 应用一个），还有 JSP 的 `JasperLoader`。
- **打破双亲委派的方式**：`WebAppClassLoader` 加载类时，**先自己在 `WEB-INF/classes` 和 `WEB-INF/lib` 中查找**，找不到再交给父加载器；但 `java.*` 等 JDK 核心类仍然先委托给上层加载，防止核心类被篡改。
- 好处：应用之间相互隔离；修改 JSP 或类后，可以丢弃旧的类加载器实现热部署。
- 这也是为什么 servlet-api 要用 `provided`：避免应用自己带的 servlet-api 和 Tomcat 的版本冲突（详见上文第 2.2 节）。

### Q14：Tomcat 10 为什么项目要从 javax 改成 jakarta？【中频】

- Oracle 把 Java EE 移交给 Eclipse 基金会后，更名为 **Jakarta EE**，但 `javax.*` 的命名空间不能继续使用。
- Jakarta EE 9 起包名从 `javax.servlet` 改为 **`jakarta.servlet`**。**Tomcat 10 起**实现的是 Jakarta Servlet 5.0+，所以使用 `javax.servlet` 的老项目（比如本项目依赖的 `javax.servlet-api 3.1.0`）不能直接部署到 Tomcat 10，要么用 Tomcat 9，要么修改包名。
- **Spring Boot 3 / Spring 6** 也基于 Jakarta EE，最低要求 JDK 17。

### Q15：Spring Boot 中内嵌 Tomcat 是怎么启动的？【中频】

- Spring Boot 引入 `spring-boot-starter-web` 后，自动配置类会创建 `TomcatServletWebServerFactory`。
- 在 Spring 容器刷新时（`onRefresh` 阶段）调用工厂的 `getWebServer()`，用代码 `new Tomcat()`，设置 Connector、Context，把 `DispatcherServlet` 注册进去并启动。
- 所以不再需要单独安装 Tomcat 和打 war 包，直接 `java -jar` 运行。
- 思路和本项目一样：**用 Java 代码创建并启动服务器**，只是本项目的“容器”是自己写的，Spring Boot 用的是 Tomcat 提供的 API。

### 三、HTTP 与项目实现相关

### Q16：HTTP 请求报文和响应报文的结构？【高频】

- 请求：**请求行**（方法 URI 版本）+ **请求头** + **空行** + **请求体**。
- 响应：**状态行**（版本 状态码 描述）+ **响应头** + **空行** + **响应体**。
- 行与行之间用 `\r\n` 分隔，头和体之间的空行就是本项目中的 `\r\n\r\n`（详见上文第 4 节）。
- 常见请求头：`Host`、`User-Agent`、`Accept`、`Cookie`、`Content-Type`、`Content-Length`、`Connection`；常见响应头：`Content-Type`、`Content-Length`、`Set-Cookie`、`Location`、`Cache-Control`。

### Q17：GET 和 POST 在 Servlet 中获取参数有什么区别？手写 Tomcat 要支持 POST 需要做什么？【中频】

- GET 的参数在 URL 的查询字符串中（请求行），POST 的表单参数在**请求体**中，格式同样是 `k1=v1&k2=v2`（`Content-Type: application/x-www-form-urlencoded`）。
- Servlet 中两者都通过 `request.getParameter()` 获取，容器会自动解析。
- 手写版要支持 POST：读完请求头（遇到空行）后，从请求头中取出 `Content-Length`，再读取对应长度的请求体，按 `&` 和 `=` 解析，并做 URL 解码。注意 `Content-Length` 是**字节数**，用字符流按字符读取时，中文会导致长度对不上，严谨做法是按字节读取。

### Q18：响应中文乱码的原因和解决方法？【高频】

- 原因：**写出字节时使用的编码**与**浏览器解码时使用的编码**不一致。
- 原生 Servlet：在 `getWriter()` 之前调用 `response.setContentType("text/html;charset=utf-8")`，它同时设置了响应编码和告诉浏览器的编码。
- 请求乱码：POST 在读取参数前调用 `request.setCharacterEncoding("utf-8")`；GET 参数在 Tomcat 8 起默认按 UTF-8 解码 URI。
- 手写版：响应头声明了 `utf-8`，就要用 `getBytes(StandardCharsets.UTF_8)` 写出，否则在默认编码不是 UTF-8 的系统上会乱码（详见上文第 15 节第 6 条）。

### Q19：为什么响应要有 `Content-Length`？HTTP 长连接是怎么回事？【中频】

- HTTP/1.1 默认是**长连接**（`Connection: keep-alive`），同一个 TCP 连接上可以发送多个请求，减少三次握手的开销。
- 连接不关闭，浏览器就需要知道响应体在哪里结束：要么用 `Content-Length` 指明字节数，要么用分块传输（`Transfer-Encoding: chunked`）。
- 本项目没有写 `Content-Length`，是靠**写完后关闭连接**让浏览器知道响应结束，所以每个请求都要重新建立连接。

### Q20：手写 Tomcat 用到了哪些设计模式和 Java 基础？你会怎么改进它？【高频】

- **设计模式**：
  - 模板方法模式：`HspHttpServlet.service()` 固定分发流程，子类实现 `doGet`/`doPost`；
  - 面向接口编程：`HspServlet` 定义规范；
  - 配置 + 反射：`web.xml` + `Class.forName` 实现解耦（Spring IoC 的雏形）。
- **Java 基础**：网络编程、IO 转换流、多线程、`ConcurrentHashMap`、字符串解析、OOP 动态绑定、反射、dom4j（详见上文第 13 节表格）。
- **改进方向**：线程池或 NIO 替代一个请求一个线程；支持 POST 和 URL 解码；动态响应头与正确的状态码；实现 Servlet 生命周期；支持 Filter 和 Session；更完整的 URL 匹配规则；更多静态资源类型（详见上文第 15 节）。

### Q21：dom4j 解析 XML 和 SAX、DOM 有什么区别？【中频】

| 方式 | 原理 | 优点 | 缺点 |
| --- | --- | --- | --- |
| DOM | 一次性把整个 XML 读进内存，构建成树 | 可以随机访问、修改 | 大文件占内存 |
| SAX | 基于事件流，边读边触发回调 | 内存占用小，速度快 | 只能顺序读取，不能修改 |
| dom4j | 第三方库，内部用 SAX 解析器读取，再构建成自己的树形结构 | API 简单易用，支持 XPath | 需要引入依赖 |

- 本项目中 `SAXReader` 是 dom4j 的读取器，名字里有 SAX，是因为它**底层用 SAX 解析**，最终得到的仍然是可以遍历的 `Document` 树。
- Spring、MyBatis 早期都使用 XML 配置，解析方式类似；现在更多使用注解 + 反射。

---

## 本章重点回顾

- [ ] 能画出手写 Tomcat 的整体流程：监听 → 线程 → 封装 Request → 查找 Servlet → service → 响应
- [ ] 能写出 HTTP 请求报文和响应报文的格式，理解 `\r\n\r\n` 的作用
- [ ] 理解 V1（单线程 BIO）→ V2（多线程）→ V3（xml + 反射 + Servlet 体系）的演进原因
- [ ] 能独立写出 `HspRequest` 对请求行的解析：`split(" ")`、`indexOf("?")`、`split("&")`、`split("=")`
- [ ] 明白为什么 `HspRequest` 中不能关闭 `inputStream`
- [ ] 理解 `HspServlet` → `HspHttpServlet` → `HspCalServlet` 的设计，以及模板方法模式和动态绑定在其中的作用
- [ ] 理解 `servletMapping`、`servletUrlMapping` 两个容器与 `web.xml` 的对应关系，以及为什么用 `ConcurrentHashMap`
- [ ] 会用 dom4j 读取 XML，会用 `Class.forName().newInstance()` 根据配置创建对象
- [ ] 理解静态资源、动态资源和 404 的分发逻辑
- [ ] 能说出 Servlet 生命周期、Servlet 线程安全问题、Tomcat 的整体架构和请求处理流程
- [ ] 能说出 BIO 和 NIO 的区别、Tomcat 打破双亲委派的原因
- [ ] 知道手写版的不足和改进方向
