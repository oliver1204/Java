# 第 21 章 网络编程 学习笔记

本章先介绍网络通信的基础概念（IP、域名、端口、协议、TCP/IP 模型、TCP 与 UDP），再学习 Java 中的 `InetAddress`，然后重点掌握基于 **Socket 的 TCP 编程**（字节流、字符流、双向通信、文件上传）和基于 **`DatagramSocket` 的 UDP 编程**，最后完成三道综合作业。网络编程大量用到第 19 章的 IO 流知识。

> 说明：源码中 UDP 示例写死了 IP `192.168.12.1`（课程演示机器的 IP），自己运行时要改成本机 IP，或者改用 `InetAddress.getLocalHost()`。文件路径是 Windows 写法（`e:\\...`），需按自己的系统修改。

---

## 目录

1. [网络通信基础](#1-网络通信基础)
2. [IP 地址](#2-ip-地址)
3. [域名与端口](#3-域名与端口)
4. [网络协议与 TCP/IP 模型](#4-网络协议与-tcpip-模型)
5. [TCP 与 UDP](#5-tcp-与-udp)
6. [InetAddress 类](#6-inetaddress-类)
7. [Socket 原理](#7-socket-原理)
8. [TCP 案例 1：字节流，客户端发、服务端收](#8-tcp-案例-1字节流客户端发服务端收)
9. [TCP 案例 2：字节流双向通信与 shutdownOutput](#9-tcp-案例-2字节流双向通信与-shutdownoutput)
10. [TCP 案例 3：字符流通信](#10-tcp-案例-3字符流通信)
11. [TCP 文件上传](#11-tcp-文件上传)
12. [netstat 与客户端随机端口](#12-netstat-与客户端随机端口)
13. [UDP 网络编程](#13-udp-网络编程)
14. [本章作业](#14-本章作业)
- [面试重点](#面试重点)
15. [本章重点回顾](#15-本章重点回顾)

---

## 1. 网络通信基础

1. **网络通信**：两台设备之间通过网络实现数据传输。
2. 网络通信的本质：将数据通过网络从一台设备传输到另一台设备。
3. `java.net` 包下提供了一系列的类或接口，供程序员使用，完成网络通信。
4. **网络**：两台或多台设备通过一定物理设备连接起来构成了网络。根据覆盖范围不同可分为：

| 类型 | 覆盖范围 |
| --- | --- |
| 局域网 | 覆盖范围最小，仅仅覆盖一个教室或一个机房 |
| 城域网 | 覆盖范围较大，可以覆盖一个城市 |
| 广域网 | 覆盖范围最大，可以覆盖全国甚至全球，万维网是广域网的代表 |

---

## 2. IP 地址

### 概念

1. **IP 地址**：用于**唯一标识网络中的每台计算机/主机**。
2. 查看 IP：Windows 用 `ipconfig`，macOS/Linux 用 `ifconfig`（或 `ip addr`）。
3. IP 地址的组成 = **网络地址 + 主机地址**，比如 `192.168.16.69`。

### IPv4

1. IPv4 用 **4 个字节（32 位）** 表示，每个字节范围 **0~255**。
2. 使用**点分十进制**表示，如 `192.168.0.1`。
3. IPv4 分类：

| 类别 | 二进制首位 | 范围 | 说明 |
| --- | --- | --- | --- |
| A 类 | `0` + 7 位网络号 + 24 位主机号 | `0.0.0.0` ~ `127.255.255.255` | 大型网络 |
| B 类 | `10` + 14 位网络号 + 16 位主机号 | `128.0.0.0` ~ `191.255.255.255` | 中型网络 |
| C 类 | `110` + 21 位网络号 + 8 位主机号 | `192.0.0.0` ~ `223.255.255.255` | 小型网络 |
| D 类 | `1110` + 28 位多播组号 | `224.0.0.0` ~ `239.255.255.255` | 多播（组播） |
| E 类 | `11110` 开头 | `240.0.0.0` 起 | 保留，留待后用 |

4. 特殊地址：`127.0.0.1` 为**本机回环地址**（`localhost`），表示本机。

### IPv6

1. IPv6 是互联网工程任务组设计的用于替代 IPv4 的下一代 IP 协议，其地址数量号称可以为全世界的每一粒沙子编上一个地址。
2. 使用 IPv6 的主要原因：IPv4 最大的问题在于**网络地址资源有限**，严重制约了互联网的应用和发展。IPv6 不仅能解决地址数量问题，还解决了多种接入设备连入互联网的障碍。
3. IPv6 使用 **128 位（16 个字节）** 表示地址，是 IPv4 的 4 倍。
4. 表示形式：分成 8 组，每组 4 位十六进制数，用冒号分隔，如 `2001:0db8:0000:0000:0000:ff00:0042:8329`，连续的 0 可以用 `::` 压缩。

---

## 3. 域名与端口

### 域名

1. 例如 `www.baidu.com`。
2. 好处：为了**方便记忆**，解决记 IP 的困难。
3. 概念：将 IP 地址**映射**成域名，由 **DNS**（域名解析系统）负责把域名解析成 IP。

### 端口号

1. 概念：用于**标识计算机上某个特定的网络程序（服务）**。IP 定位到主机，端口定位到主机上的具体程序。
2. 表示形式：以**整数**形式，范围 **0~65535**（2 个字节表示，2^16 - 1）。
3. **0~1024** 已经被占用（知名端口），比如 `ssh 22`、`ftp 21`、`smtp 25`、`http 80`，开发中尽量不要使用。
4. 常见的网络程序端口号：

| 程序 | 默认端口 |
| --- | --- |
| Tomcat | 8080 |
| MySQL | 3306 |
| Oracle | 1521 |
| SQL Server | 1433 |

5. 一个端口同一时间只能被一个程序监听，否则会报 `BindException: Address already in use`。

---

## 4. 网络协议与 TCP/IP 模型

### 协议

在网络编程中，数据的组织形式就是**协议**。协议规定了通信双方传输数据的格式和规则，就像人与人交流需要使用共同的语言。
**TCP/IP**（Transmission Control Protocol / Internet Protocol，传输控制协议/因特网互联协议，又叫网络通讯协议）是 Internet 最基本的协议、Internet 国际互联网络的基础，简单地说，就是由网络层的 IP 协议和传输层的 TCP 协议组成的。

发送数据时，数据自上而下经过每一层，每层加上自己的头部信息（**封装/装包**）；接收方自下而上逐层去掉头部（**拆包**），最终还原出原始数据。

### OSI 模型与 TCP/IP 模型对照

| OSI 七层模型（理论） | TCP/IP 四层模型（实际） | 对应协议 |
| --- | --- | --- |
| 应用层、表示层、会话层 | 应用层 | HTTP、FTP、Telnet、DNS …… |
| 传输层 | 传输层（TCP） | TCP、UDP …… |
| 网络层 | 网络层（IP） | IP、ICMP、ARP …… |
| 数据链路层、物理层 | 物理 + 数据链路层 | Link |

---

## 5. TCP 与 UDP

### TCP 协议：传输控制协议

1. 使用 TCP 协议前，须先建立 TCP 连接，形成传输数据通道。
2. 传输前，采用 **"三次握手"** 方式，是**可靠**的。
3. TCP 协议进行通信的两个应用进程：**客户端、服务端**。
4. 在连接中可进行**大数据量**的传输。
5. 传输完毕，需**释放已建立的连接，效率低**。

### 三次握手（简述）

```
客户端                         服务端
  │ ── 1. SYN（请求建立连接）──>  │   "我要连你，你在吗？"
  │ <─ 2. SYN + ACK（同意并确认）─ │   "我在，你连吧"
  │ ── 3. ACK（确认）──────────>  │   "好的，开始传数据"
  │ ======== 连接建立，开始传输 ======== │
```

三次握手确保双方都确认了自己和对方的发送、接收能力正常，然后才传数据，所以可靠。类比：**打电话**——先拨通、确认对方在听，再说话。

### UDP 协议：用户数据协议

1. 将数据、源、目的封装成**数据包**，**不需要建立连接**。
2. 每个数据报的大小限制在 **64K** 内，不适合传输大量数据。
3. 因无需连接，故是**不可靠**的。
4. 发送数据结束时**无需释放资源**（因为不是面向连接的），**速度快**。

类比：**发短信**——直接发出去，对方在不在、收没收到，发送方不确定。

### 对比

| 对比项 | TCP | UDP |
| --- | --- | --- |
| 是否连接 | 面向连接（三次握手） | 无连接 |
| 可靠性 | 可靠 | 不可靠 |
| 数据量 | 可传大量数据 | 每个数据报 ≤ 64K |
| 速度/开销 | 慢，需释放连接 | 快，无需释放资源 |
| 通信双方 | 客户端、服务端 | 发送端、接收端（没有明确的服务端和客户端） |
| Java 类 | `Socket`、`ServerSocket` | `DatagramSocket`、`DatagramPacket` |
| 典型场景 | 文件传输、网页、登录 | 视频会议、直播、即时消息 |

面试题：TCP 和 UDP 的区别？—— 按上表从连接、可靠性、数据量、效率四方面回答。

---

## 6. InetAddress 类

`java.net.InetAddress` 表示 IP 地址。没有公共构造器，通过静态方法获取对象。

| 方法 | 作用 |
| --- | --- |
| `static InetAddress getLocalHost()` | 获取本机 `InetAddress` 对象 |
| `static InetAddress getByName(String host)` | 根据指定**主机名/域名**获取 `InetAddress` 对象 |
| `String getHostName()` | 通过 `InetAddress` 对象获取对应的主机名/域名 |
| `String getHostAddress()` | 通过 `InetAddress` 对象获取对应的 IP 地址 |

```java
InetAddress localHost = InetAddress.getLocalHost();
System.out.println(localHost);               // DESKTOP-S4MP84S/192.168.12.1  (主机名/IP)

InetAddress host1 = InetAddress.getByName("DESKTOP-S4MP84S");
System.out.println("host1=" + host1);        // DESKTOP-S4MP84S/192.168.12.1

InetAddress host2 = InetAddress.getByName("www.baidu.com");
System.out.println("host2=" + host2);        // www.baidu.com/110.242.68.4

System.out.println(host2.getHostAddress());  // 110.242.68.4
System.out.println(host2.getHostName());     // www.baidu.com
```

细节：

1. `toString()` 的格式是 `主机名/IP地址`。
2. `getLocalHost()`、`getByName()` 声明抛出 `UnknownHostException`（主机名无法解析时）。
3. 域名对应的 IP 会因网络环境、负载均衡而不同，输出不必与上面完全一致。

示例代码：`api/API_.java`

---

## 7. Socket 原理

1. **套接字（Socket）** 开发网络应用程序被广泛采用，以至于成为事实上的标准。
2. 通信的**两端都要有 Socket**，是两台机器间通信的端点。
3. 网络通信其实就是 **Socket 间的通信**。
4. Socket 允许程序把网络连接**当成一个流**，数据在两个 Socket 间通过 **IO** 传输。
5. 一般**主动发起通信的应用程序属客户端**，**等待通信请求的为服务端**。

```
   客户端                                         服务端
 ┌─────────┐   socket.getOutputStream()   ┌──────────────────┐
 │ Socket  │ ────────── 数据通道 ──────────> │ Socket           │
 │         │ <───────── 数据通道 ─────────── │ (accept() 返回)  │
 └─────────┘   socket.getInputStream()    └──────────────────┘
                                             ServerSocket(9999) 监听
```

### TCP 编程的基本流程

| 步骤 | 服务端 | 客户端 |
| --- | --- | --- |
| 1 | `new ServerSocket(9999)` 在本机端口监听 | |
| 2 | `serverSocket.accept()` **阻塞**等待连接 | `new Socket(ip, 9999)` 连接服务端，成功返回 `Socket` |
| 3 | 连接成功，`accept()` 返回 `Socket` | |
| 4 | `socket.getInputStream()` / `getOutputStream()` 读写 | `socket.getOutputStream()` / `getInputStream()` 读写 |
| 5 | 关闭流、`socket`、`serverSocket` | 关闭流、`socket` |

---

## 8. TCP 案例 1：字节流，客户端发、服务端收

**需求**：

1. 编写一个服务端和一个客户端；
2. 服务端在 **9999** 端口监听；
3. 客户端连接到服务端，发送 `"hello, server"`，然后退出；
4. 服务端接收到客户端发送的信息，输出并退出。

**服务端**：

```java
ServerSocket serverSocket = new ServerSocket(9999);
System.out.println("服务端，在9999端口监听，等待连接..");
Socket socket = serverSocket.accept();      // 没有客户端连接时阻塞
InputStream inputStream = socket.getInputStream();
byte[] buf = new byte[1024];
int readLen;
while ((readLen = inputStream.read(buf)) != -1) {
    System.out.println(new String(buf, 0, readLen)); // 按实际长度显示
}
inputStream.close();
socket.close();
serverSocket.close();
```

**客户端**：

```java
Socket socket = new Socket(InetAddress.getLocalHost(), 9999); // 连接本机 9999 端口
OutputStream outputStream = socket.getOutputStream();
outputStream.write("hello, server".getBytes());
outputStream.close();
socket.close();
```

### 细节

1. 要求本机**没有其它服务在监听 9999**，否则 `new ServerSocket(9999)` 失败。
2. `ServerSocket` 可以通过 `accept()` **返回多个 `Socket`**（多个客户端连接服务器的并发）。
3. 当没有客户端连接 9999 端口时，`accept()` 会**阻塞**等待；有客户端连接则返回 `Socket` 对象，程序继续。
4. 必须**先启动服务端**，再启动客户端；否则客户端报 `ConnectException: Connection refused`。
5. 客户端 `new Socket(ip, port)` 中的 ip 可以是 `InetAddress` 对象，也可以是字符串（如 `"127.0.0.1"`）；连接远程服务器就写对方的 IP。
6. 通信结束**必须关闭**流和 `socket`，否则会占用连接资源。
7. 本案例服务端能读到 `-1` 结束循环，是因为客户端 `outputStream.close()` / `socket.close()` 关闭了连接，服务端读到流的末尾。
8. 服务端和客户端打印 `socket.getClass()`，结果都是 `class java.net.Socket`。

示例代码：`socket/SocketTCP01Server.java`、`socket/SocketTCP01Client.java`

---

## 9. TCP 案例 2：字节流双向通信与 shutdownOutput

**需求**：客户端发送 `"hello, server"` 给服务端，服务端回复 `"hello, client"`，客户端接收并输出，然后都退出。

```java
// 客户端
OutputStream outputStream = socket.getOutputStream();
outputStream.write("hello, server".getBytes());
socket.shutdownOutput();               // 设置结束标记！
InputStream inputStream = socket.getInputStream();
while ((readLen = inputStream.read(buf)) != -1) { ... } // 读服务端回复

// 服务端
while ((readLen = inputStream.read(buf)) != -1) { ... } // 读客户端消息
OutputStream outputStream = socket.getOutputStream();
outputStream.write("hello, client".getBytes());
socket.shutdownOutput();               // 设置结束标记！
```

### 为什么需要结束标记

1. 双向通信时，客户端写完数据后**并不关闭 socket**（还要读回复），所以服务端 `inputStream.read(buf)` 无法得知客户端是否写完，会**一直阻塞**等数据，读不到 `-1`。
2. 与此同时客户端也在 `read` 等服务端回复 —— 双方互相等待，程序**卡住**。
3. 解决：写完后调用 **`socket.shutdownOutput()`**，相当于告诉对方"我的数据写完了"。对方 `read` 就能读到 `-1`，结束循环。
4. `shutdownOutput()` 只关闭**输出方向**，socket 仍然可以继续读；而 `outputStream.close()` 会**直接关闭整个 socket**，之后就不能再读了，所以这里不能用 `close()` 代替。
5. 关闭顺序：先关闭流，再关闭 `socket`，服务端最后关闭 `serverSocket`。

示例代码：`socket/SocketTCP02Server.java`、`socket/SocketTCP02Client.java`

---

## 10. TCP 案例 3：字符流通信

**需求**：同案例 2，但**使用字符流**：客户端发送 `"hello, server 字符流"`，服务端回复 `"hello client 字符流"`。

`socket.getInputStream()` / `getOutputStream()` 得到的是**字节流**，要用**转换流**包装成字符流：

```java
// 客户端：写
BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
bufferedWriter.write("hello, server 字符流");
bufferedWriter.newLine();   // 插入换行符，表示写入内容结束，要求对方使用 readLine()!
bufferedWriter.flush();     // 字符流需要手动刷新，否则数据不会写入数据通道

// 客户端：读
BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
String s = bufferedReader.readLine();

// 关闭：关闭外层流即可
bufferedReader.close();
bufferedWriter.close();
socket.close();
```

服务端对称：先 `readLine()` 读取，再用 `BufferedWriter` 写回复 + `newLine()` + `flush()`。

### 细节

1. **转换流**：`InputStreamReader` 把 `InputStream` 转成 `Reader`，`OutputStreamWriter` 把 `OutputStream` 转成 `Writer`，再套上 `BufferedReader`/`BufferedWriter`。
2. **`newLine()` 作为结束标记**：`readLine()` 读到换行符才返回一行。写方 `newLine()`，读方必须用 `readLine()`，二者配套。如果写方没写换行符，`readLine()` 会一直阻塞。
3. **必须 `flush()`**：`BufferedWriter` 有缓冲区，不刷新数据只停留在缓冲区，不会进入数据通道，对方就收不到 → 程序卡住。
4. 也可以用 `socket.shutdownOutput()` 作为结束标记，但用字符流时 `newLine()` + `readLine()` 更常用。
5. 关闭时关闭外层的 `BufferedReader`/`BufferedWriter` 即可；关闭 socket 获取的流会同时关闭 socket。

### 三个案例对比

| 案例 | 流类型 | 结束标记 | 关键点 |
| --- | --- | --- | --- |
| TCP01 | 字节流 | 客户端关闭连接 | 单向，`read` 读到 -1 |
| TCP02 | 字节流 | `socket.shutdownOutput()` | 双向，不设结束标记会互相阻塞 |
| TCP03 | 字符流（转换流 + 缓冲流） | `newLine()` + 对方 `readLine()` | 必须 `flush()` |

示例代码：`socket/SocketTCP03Server.java`、`socket/SocketTCP03Client.java`

---

## 11. TCP 文件上传

**需求**：

1. 编写一个服务端和一个客户端；
2. 服务端在 **8888** 端口监听；
3. 客户端连接到服务端，发送一张图片（源码中最后改为 `e:\abc.mp4`）；
4. 服务端接收到客户端发送的文件，保存到 `src` 下，发送 `"收到图片"` 再退出；
5. 客户端接收到服务端发送的 `"收到图片"`，再退出；
6. 该程序要求使用 `StreamUtils.java`。

### 整体思路

```
客户端                                          服务端
磁盘文件 ──(BufferedInputStream)──> byte[]
byte[] ──(socket 输出流)──> 数据通道 ──> socket 输入流 ──> byte[]
shutdownOutput()                               byte[] ──(BufferedOutputStream)──> src\abc.mp4
                                               写 "收到图片" + flush + shutdownOutput()
读取回复 streamToString <── 数据通道 <──────────
```

### StreamUtils 工具类

```java
// 将输入流转换成 byte[]：边读边写入 ByteArrayOutputStream，最后 toByteArray()
public static byte[] streamToByteArray(InputStream is) throws Exception {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    byte[] b = new byte[1024];
    int len;
    while ((len = is.read(b)) != -1) {
        bos.write(b, 0, len);
    }
    byte[] array = bos.toByteArray();
    bos.close();
    return array;
}

// 将 InputStream 转换成 String：按行读取，拼接到 StringBuilder
public static String streamToString(InputStream is) throws Exception {
    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
    StringBuilder builder = new StringBuilder();
    String line;
    while ((line = reader.readLine()) != null) { // 读取到 null 时表示结束
        builder.append(line + "\r\n");
    }
    return builder.toString();
}
```

- `ByteArrayOutputStream` 是写到**内存字节数组**的节点流，会自动扩容，适合"不知道总长度，先全部收集起来"的场景。
- `streamToString` 要读到 `null` 才结束，所以要求对方**设置结束标记**（`shutdownOutput()` 或关闭连接）。

### 客户端

```java
Socket socket = new Socket(InetAddress.getLocalHost(), 8888);
BufferedInputStream bis = new BufferedInputStream(new FileInputStream("e:\\abc.mp4"));
byte[] bytes = StreamUtils.streamToByteArray(bis);  // 文件 -> 字节数组

BufferedOutputStream bos = new BufferedOutputStream(socket.getOutputStream());
bos.write(bytes);                 // 字节数组 -> 数据通道
bis.close();
socket.shutdownOutput();          // 设置写入数据的结束标记

String s = StreamUtils.streamToString(socket.getInputStream()); // 读取服务端回复
System.out.println(s);            // 收到图片
```

### 服务端

```java
ServerSocket serverSocket = new ServerSocket(8888);
Socket socket = serverSocket.accept();
BufferedInputStream bis = new BufferedInputStream(socket.getInputStream());
byte[] bytes = StreamUtils.streamToByteArray(bis);  // 数据通道 -> 字节数组

BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream("src\\abc.mp4"));
bos.write(bytes);                 // 字节数组 -> 文件
bos.close();

BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
writer.write("收到图片");
writer.flush();                   // 把内容刷新到数据通道
socket.shutdownOutput();          // 设置写入结束标记
```

### 注意事项

1. 文件是二进制数据，传输**必须使用字节流**；回复的文字消息可以用字符流。
2. 客户端写完文件后**必须 `shutdownOutput()`**，否则服务端的 `streamToByteArray` 读不到 -1，一直阻塞。
3. 服务端回复时同样要 `flush()` + `shutdownOutput()`，客户端 `streamToString` 才能读到 `null` 结束。
4. **易错点**：`BufferedOutputStream` 有缓冲区（默认 8192 字节）。源码在 `bos.write(bytes)` 后没有 `flush()` 就 `shutdownOutput()`，传大文件时能正常工作，是因为 `BufferedOutputStream.write(byte[])` 在数据长度不小于缓冲区大小时会直接写到底层流；如果传一个小于 8KB 的小文件，数据可能还留在缓冲区里就被 `shutdownOutput()` 截断了。稳妥写法是 **`bos.write(bytes); bos.flush(); socket.shutdownOutput();`**。
5. 这种写法把整个文件一次性读入内存，适合学习演示；传超大文件时应改为"边读边写"的循环。

示例代码：`upload/TCPFileUploadServer.java`、`upload/TCPFileUploadClient.java`、`upload/StreamUtils.java`

---

## 12. netstat 与客户端随机端口

### netstat 指令

| 指令 | 作用 |
| --- | --- |
| `netstat -an` | 查看当前主机网络情况，包括**端口监听**情况和**网络连接**情况 |
| `netstat -an \| more` | 分页显示（Windows） |
| `netstat -anb` | 显示占用端口的程序（Windows，需要管理员权限） |

输出说明：

1. `Listening` / `LISTEN`：表示某个端口在**监听**。
2. 如果有一个外部程序（客户端）连接到该端口，就会显示一条连接信息，状态为 `ESTABLISHED`。
3. 输出中"本地地址"是本机 IP:端口，"外部地址"是连接方 IP:端口。

> macOS 上可以用 `netstat -an | grep 9999` 或 `lsof -i :9999` 查看某个端口。

### 客户端端口是随机分配的

1. 服务端监听的端口是**固定的**（如 9999、8888）。
2. 当客户端连接到服务端后，客户端也是通过一个端口与服务端通讯的，这个端口是 **TCP/IP 来分配的，是不确定的、随机的**。
3. 验证：在 TCP 程序运行中（例如服务端 `accept()` 后、客户端还没退出时）执行 `netstat -an`，可以看到一条 `ESTABLISHED` 连接，服务端一侧是 9999，客户端一侧是一个随机的大端口号。也可以在代码中用 `socket.getLocalPort()`（客户端）或 `socket.getPort()`（服务端）打印出来。

---

## 13. UDP 网络编程

### 13.1 基本介绍

1. 类 `DatagramSocket` 和 `DatagramPacket`（数据包/数据报）实现了基于 UDP 协议的网络程序。
2. UDP 数据报通过数据报套接字 `DatagramSocket` 发送和接收，**系统不保证 UDP 数据报一定能够安全送到目的地，也不能确定什么时候可以抵达**。
3. `DatagramPacket` 对象封装了 UDP 数据报，在数据报中**包含了发送端的 IP 地址和端口号以及接收端的 IP 地址和端口号**。
4. UDP 协议中每个数据报都给出了完整的地址信息，因此**无须建立发送方和接收方的连接**。

### 13.2 基本流程

1. 核心的两个类/对象：`DatagramSocket` 与 `DatagramPacket`；
2. 建立发送端、接收端（**没有服务端和客户端的概念**）；
3. 发送数据前，建立数据包/报 `DatagramPacket` 对象（**装包**）；
4. 调用 `DatagramSocket` 的发送、接收方法；
5. 接收到 `DatagramPacket` 对象后，需要进行**拆包**，取出数据；
6. 关闭 `DatagramSocket`。

### 13.3 常用 API

| API | 作用 |
| --- | --- |
| `new DatagramSocket(int port)` | 创建 socket，并**在指定端口接收数据** |
| `new DatagramPacket(byte[] buf, int length)` | 构造用于**接收**的空数据包 |
| `new DatagramPacket(byte[] buf, int length, InetAddress address, int port)` | 构造用于**发送**的数据包：内容字节数组、长度、目标主机 IP、目标端口（**装包**） |
| `socket.send(packet)` | 发送数据包 |
| `socket.receive(packet)` | 接收数据包，填充到 `packet` 中；没有数据时**阻塞** |
| `packet.getData()` | 获取接收到的数据（字节数组）—— **拆包** |
| `packet.getLength()` | 实际接收到的数据字节长度 |
| `socket.close()` | 关闭资源 |

### 13.4 UDP 案例

**需求**：

1. 编写一个接收端 A 和一个发送端 B；
2. 接收端 A 在 **9999** 端口等待接收数据（`receive`）；
3. 发送端 B 向接收端 A 发送数据 `"hello 明天吃火锅~"`；
4. 接收端 A 接收到发送端 B 发送的数据，回复 `"好的, 明天见"`，再退出；
5. 发送端 B 接收回复的数据，再退出。

**接收端 A**：

```java
DatagramSocket socket = new DatagramSocket(9999);     // 1. 在 9999 端口接收数据
byte[] buf = new byte[1024];                          // 一个数据包最大 64k
DatagramPacket packet = new DatagramPacket(buf, buf.length);
System.out.println("接收端A 等待接收数据..");
socket.receive(packet);                               // 2. 阻塞等待，数据填充到 packet

int length = packet.getLength();                      // 3. 拆包
byte[] data = packet.getData();
System.out.println(new String(data, 0, length));

data = "好的, 明天见".getBytes();                        // 4. 回复：装包 -> 发送到 B 的 9998 端口
packet = new DatagramPacket(data, data.length, InetAddress.getByName("192.168.12.1"), 9998);
socket.send(packet);
socket.close();
```

**发送端 B**：

```java
DatagramSocket socket = new DatagramSocket(9998);     // B 在 9998 端口接收数据
byte[] data = "hello 明天吃火锅~".getBytes();
DatagramPacket packet =
        new DatagramPacket(data, data.length, InetAddress.getByName("192.168.12.1"), 9999);
socket.send(packet);                                  // 发送到 A 的 9999 端口

byte[] buf = new byte[1024];                          // 接收 A 的回复
packet = new DatagramPacket(buf, buf.length);
socket.receive(packet);
System.out.println(new String(packet.getData(), 0, packet.getLength()));
socket.close();
```

### 细节

1. **先启动接收端 A**，再启动发送端 B。UDP 不建立连接，如果 A 还没启动，B 发出的数据包就**直接丢失**（不会像 TCP 那样报连接拒绝）。
2. 发送端 B **也可以接收数据**：UDP 中"发送端/接收端"只是角色，同一个 `DatagramSocket` 既能 `send` 也能 `receive`。
3. `receive()` 是**阻塞**方法：当有数据包发送到本机的该端口时，就会接收到数据；如果没有，就阻塞等待。
4. 接收数组 `byte[1024]` 只能装下 1024 字节，超出部分会被截断；一个数据包最大 64K。
5. 拆包时用 `new String(data, 0, packet.getLength())`，不要用整个数组，否则会带上数组中的空字节。
6. 发送的数据包里必须写明**目标 IP 和端口**，因为没有连接。
7. 源码中的 IP `192.168.12.1` 是课程演示机器的 IP，自己运行时改为本机 IP 或 `InetAddress.getLocalHost()`。
8. 两端端口不能相同（同一台机器上同一端口只能被一个 `DatagramSocket` 绑定）。

示例代码：`udp/UDPReceiverA.java`、`udp/UDPSenderB.java`

---

## 14. 本章作业

### 作业 1：TCP 字符流问答（`homework/Homework01Server.java`、`Homework01Client.java`）

**要求**：

1. 使用**字符流**的方式，编写一个客户端程序和服务器端程序；
2. 客户端发送 `"name"`，服务器端接收到后，返回 `"我是韩梅梅"`；
3. 客户端发送 `"hobby"`，服务器端接收到后，返回 `"编写java程序"`；
4. 不是这两个问题，回复 `"你说的啥子"`。

**实现思路**：

- 客户端用 `Scanner` 从键盘读取问题，`BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))` 写入，`newLine()` + `flush()`；
- 服务端 `BufferedReader(new InputStreamReader(socket.getInputStream()))` 的 `readLine()` 读取问题，用 `"name".equals(s)` / `"hobby".equals(s)` 判断，得到 `answer`；
- 服务端同样用 `BufferedWriter` 写回 `answer` + `newLine()` + `flush()`；客户端 `readLine()` 读取并输出；
- 最后双方关闭流和 socket，服务端关闭 `serverSocket`。

**扩展**：如果要求问答多次，可以在两端用 `while` 循环包住读写过程，直到客户端输入某个退出指令。

### 作业 2：UDP 问答（`homework/Homework02ReceiverA.java`、`Homework02SenderB.java`）

**要求**：

1. 编写一个接收端 A 和一个发送端 B，使用 UDP 协议完成；
2. 接收端在 **8888** 端口等待接收数据（`receive`）；
3. 发送端向接收端发送数据 `"四大名著是哪些"`；
4. 接收端接收到发送端发送的问题后，返回 `"四大名著是<<红楼梦>>..."`，否则返回 `"what?"`；
5. 接收端和发送端程序退出。

**实现思路**：

- A：`new DatagramSocket(8888)`，`receive` 拆包得到字符串 `s`，`"四大名著是哪些".equals(s)` 判断答案，装包发送到 B 的 **9998** 端口；
- B：`new DatagramSocket(9998)`，用 `Scanner` 读取问题，装包发送到 A 的 8888 端口，再 `receive` 等待 A 的回复并拆包输出；
- 先启动 A，再启动 B；最后双方 `socket.close()`。

### 作业 3：TCP 文件下载（`homework/Homework03Server.java`、`Homework03Client.java`）

**要求**：

1. 编写客户端程序和服务器端程序；
2. 客户端可以输入一个音乐文件名，比如 `高山流水`，服务端收到音乐名后，可以给客户端返回这个音乐文件；如果服务器没有这个文件，返回一个默认的音乐即可；
3. 客户端收到文件后，保存到本地 `e:\\`；
4. 提示：该程序可以使用 `StreamUtils.java`。

服务器上准备了两个文件：`src/高山流水.mp3`、`src/无名.mp3`（默认）。

**实现思路**：

客户端：

1. `Scanner` 接收用户输入的下载文件名；
2. `new Socket(InetAddress.getLocalHost(), 9999)` 连接服务端；
3. `outputStream.write(downloadFileName.getBytes())` 发送文件名，**`socket.shutdownOutput()`** 设置写入结束标志；
4. `StreamUtils.streamToByteArray(new BufferedInputStream(socket.getInputStream()))` 读取服务端返回的文件字节；
5. 用 `BufferedOutputStream(new FileOutputStream("e:\\" + downloadFileName + ".mp3"))` 写入磁盘（输入"高山流水"得到 `高山流水.mp3`；输入其它名字如"韩梅梅"，得到的是内容为无名.mp3 的 `韩梅梅.mp3`）；
6. 关闭资源。

服务端：

1. `new ServerSocket(9999)` 监听，`accept()` 等待连接；
2. 用 `while ((len = inputStream.read(b)) != -1)` 循环读取文件名并拼接（考虑客户端发送的数据较大的情况；依赖客户端的 `shutdownOutput()` 才能结束循环）；
3. `"高山流水".equals(downLoadFileName)` 则返回 `src\\高山流水.mp3`，否则一律返回 `src\\无名.mp3`；
4. `StreamUtils.streamToByteArray(new BufferedInputStream(new FileInputStream(resFileName)))` 把文件读成字节数组；
5. `BufferedOutputStream(socket.getOutputStream())` 写入数据通道，**`socket.shutdownOutput()`**（很关键，否则客户端一直等）；
6. 关闭资源。

注意：同第 11 节，`bos.write(bytes)` 后最好先 `bos.flush()` 再 `shutdownOutput()`。

---

## 面试重点

> 本节按主题汇总网络相关的常见面试题，范围不局限于本章源码，补充了 TCP 细节、HTTP、IO 多路复用、Netty 等面试常考内容。【高频】表示几乎必问，【中频】表示经常出现或作为追问。

### 一、网络模型与基础

### Q1：OSI 七层模型和 TCP/IP 四层模型分别是什么？各层有哪些协议？【高频】

| OSI 七层 | TCP/IP 四层 | 作用 | 典型协议/设备 |
| --- | --- | --- | --- |
| 应用层 | 应用层 | 为应用程序提供网络服务 | HTTP、HTTPS、FTP、SMTP、POP3、DNS、Telnet、SSH |
| 表示层 | 应用层 | 数据格式转换、加密、压缩 | TLS/SSL（通常这样归类，实际处于传输层与应用层之间）、JPEG、ASCII |
| 会话层 | 应用层 | 建立、管理、终止会话 | RPC、NetBIOS |
| 传输层 | 传输层 | 端到端（进程到进程）通信，用**端口**区分进程 | TCP、UDP |
| 网络层 | 网络层 | 路由选择、按 **IP 地址**寻址 | IP、ICMP（`ping`）、IGMP；路由器；ARP 通常也放在这里讲（严格说位于网络层与链路层之间） |
| 数据链路层 | 网络接口层 | 按 **MAC 地址**在相邻节点间传输帧 | Ethernet、PPP；交换机 |
| 物理层 | 网络接口层 | 传输比特流 | 网线、光纤、集线器 |

- 也有"五层模型"的说法（把网络接口层拆成数据链路层 + 物理层），教学中常用。
- 数据发送时自上而下逐层**封装**加头部，接收时自下而上**解封装**（详见上文第 4 节）。

### Q2：端口号的范围和分类？怎么查看端口占用？【中频】

1. 端口是 16 位无符号整数，范围 **0~65535**，用于标识主机上的进程（详见上文第 3 节）。
2. 按 IANA 划分：
   - **0~1023**：知名端口（HTTP 80、HTTPS 443、SSH 22、FTP 21、DNS 53、SMTP 25），Linux 上绑定这些端口通常需要 root 权限；
   - **1024~49151**：注册端口（MySQL 3306、Redis 6379、Tomcat 8080 等常用）；
   - **49152~65535**：动态/私有端口，常作为客户端临时端口。Linux 实际的临时端口范围由 `net.ipv4.ip_local_port_range` 决定，默认 32768~60999。
3. TCP 和 UDP 的端口相互独立，同一个端口号可以分别被一个 TCP 程序和一个 UDP 程序占用。
4. 查看命令（详见上文第 12 节）：
   - Windows：`netstat -ano | findstr 8080` 找到 PID，再 `taskkill /PID xxx /F`；
   - Linux：`netstat -anp | grep 8080` 或更现代的 `ss -lntp`；
   - macOS/Linux：`lsof -i :8080`。

### 二、TCP 与 UDP

### Q3：TCP 和 UDP 的区别？【高频】

| 对比 | TCP | UDP |
| --- | --- | --- |
| 连接 | 面向连接（三次握手建立、四次挥手释放） | 无连接 |
| 可靠性 | 可靠：确认、重传、排序、去重、校验 | 不可靠：只有校验和，丢包、乱序不处理 |
| 传输方式 | **面向字节流**，无消息边界（因此有粘包问题） | **面向报文**，保留消息边界 |
| 流量/拥塞控制 | 有 | 无 |
| 通信方式 | 只支持一对一 | 支持一对一、一对多、多对多（广播、组播） |
| 首部开销 | 20~60 字节 | 固定 8 字节 |
| 速度 | 较慢 | 较快，实时性好 |
| 应用 | HTTP/1.1、HTTP/2、FTP、SMTP、SSH、MySQL 协议 | DNS 查询、DHCP、音视频通话、直播、游戏、QUIC（HTTP/3） |

在本章表格（详见上文第 5 节）的基础上，面试中最好补充"字节流 vs 报文"和"首部开销"两点。

### Q4：说一下 TCP 三次握手的过程。为什么是三次，不是两次或四次？【高频】

过程（假设客户端初始序列号为 x，服务端为 y）：

```
客户端 (CLOSED → SYN_SENT → ESTABLISHED)          服务端 (LISTEN → SYN_RCVD → ESTABLISHED)
  │ ── SYN=1, seq=x ──────────────────────────>  │   第一次：客户端请求建立连接
  │ <── SYN=1, ACK=1, seq=y, ack=x+1 ──────────  │   第二次：服务端同意并确认
  │ ── ACK=1, seq=x+1, ack=y+1 ───────────────>  │   第三次：客户端确认，第三次可以携带数据
```

为什么是三次：

1. **防止历史连接（已失效的连接请求）被建立**：这是 RFC 793 给出的主要原因。如果客户端早先发出的一个旧 SYN 在网络中滞留后到达服务端，若只有两次握手，服务端回复后就直接建立连接、分配资源，造成浪费甚至错误。三次握手时，客户端收到不符合预期的 SYN+ACK 会回 RST 终止。
2. **同步双方的初始序列号（ISN）**：双方都需要发送自己的 ISN 并得到对方确认，SYN 和 ACK 一来一回至少三次。
3. **确认双方收发能力都正常**：第一次服务端知道"客户端能发"；第二次客户端知道"服务端能收能发"；第三次服务端才知道"客户端能收"。
4. 不需要四次：服务端的 ACK 和 SYN 可以合并在第二次报文中发送。

追问：第三次握手的 ACK 丢了怎么办？服务端在 SYN_RCVD 状态超时重传 SYN+ACK（Linux 由 `tcp_synack_retries` 控制，默认 5 次），多次失败后关闭连接；客户端此时如果发送数据，数据报文中带有 ACK，服务端收到后同样可以进入 ESTABLISHED。

### Q5：说一下 TCP 四次挥手的过程。为什么是四次？【高频】

```
主动关闭方（如客户端）                                被动关闭方（如服务端）
ESTABLISHED                                          ESTABLISHED
  │ ── FIN=1, seq=u ──────────────────────────────>  │   ①
FIN_WAIT_1                                           CLOSE_WAIT（被动方可能还有数据要发）
  │ <── ACK=1, ack=u+1 ───────────────────────────  │   ②
FIN_WAIT_2                                              ...继续发送剩余数据...
  │ <── FIN=1, ACK=1, seq=w, ack=u+1 ─────────────  │   ③
TIME_WAIT                                            LAST_ACK
  │ ── ACK=1, ack=w+1 ────────────────────────────>  │   ④
（等待 2MSL）→ CLOSED                                 CLOSED
```

为什么是四次：

- TCP 是**全双工**的，每个方向都要单独关闭。收到对方的 FIN 只代表"对方不再发送数据"，自己可能还有数据没发完。
- 所以被动方先回 ACK（②），等应用层处理完、调用 `close()` 后再发 FIN（③），ACK 和 FIN 往往不能合并，就成了四次。
- 如果被动方没有待发送数据且开启了延迟确认，②③ 可能合并成一个报文，抓包时会看到"三次挥手"。
- 对应 Java：`socket.shutdownOutput()` 就是只关闭自己的发送方向（发送 FIN），即"半关闭"（详见上文第 9 节）。

### Q6：TIME_WAIT 状态是什么？为什么要等待 2MSL？TIME_WAIT 过多怎么办？【高频】

1. **主动关闭方**在发出最后一个 ACK 后进入 TIME_WAIT，等待 **2MSL**（MSL：Maximum Segment Lifetime，报文最大生存时间）后才进入 CLOSED。Linux 中 TIME_WAIT 的时长固定为 **60 秒**（内核常量 `TCP_TIMEWAIT_LEN`）。
2. 为什么要等 2MSL：
   - **保证最后一个 ACK 能到达对方**：如果 ACK 丢失，被动方会重传 FIN，一来一回最长 2MSL，TIME_WAIT 状态下可以重新发送 ACK；如果直接关闭，就只能回 RST，被动方无法正常关闭。
   - **让本连接的旧报文在网络中全部消失**：避免旧连接中延迟到达的报文被相同四元组的新连接误收。
3. TIME_WAIT 过多的危害：占用端口和内存。客户端主动发起大量短连接时，可能**耗尽本地临时端口**，导致无法建立新连接。
4. 解决办法：
   - 根本上使用**长连接/连接池**（HTTP keep-alive、数据库连接池），减少短连接；
   - Linux 开启 `net.ipv4.tcp_tw_reuse = 1`（对作为客户端发起的连接生效，需要开启 TCP 时间戳）；扩大 `ip_local_port_range`；
   - 服务端程序设置 `SO_REUSEADDR`（Java：`serverSocket.setReuseAddress(true)`），允许重启时立即绑定仍处于 TIME_WAIT 的端口；
   - 注意：曾经常被推荐的 `tcp_tw_recycle` 在 NAT 环境下会导致连接失败，已在 **Linux 4.12 中移除**，不要再用。

### Q7：服务器上出现大量 CLOSE_WAIT 是什么原因？【高频】

1. CLOSE_WAIT 是**被动关闭方**收到 FIN 并回复 ACK 后的状态，要等**本方应用程序调用 `close()`** 发出 FIN 才会离开。
2. 大量 CLOSE_WAIT 几乎都是**程序 bug**：对方已经关闭，本方却没有关闭 socket。常见情况：
   - 代码没有在 `finally` / try-with-resources 中关闭 `Socket`、`InputStream`，异常路径上漏关；
   - 读到 `-1`（对方关闭）后没有处理，继续挂着连接；
   - 线程阻塞或被耗尽（死锁、慢查询、线程池满），来不及执行关闭逻辑；
   - HTTP 客户端 / 连接池使用不当，响应体没有消费完或连接没有归还。
3. 排查：`netstat -anp | grep CLOSE_WAIT` 或 `ss -tanp state close-wait` 找到进程，再用 `jstack` 看线程卡在哪里。

区别记忆：**TIME_WAIT 多看主动关闭方（通常是短连接太多），CLOSE_WAIT 多看被动关闭方（通常是代码没关连接）**。

### Q8：TCP 是如何保证可靠传输的？【高频】

| 机制 | 说明 |
| --- | --- |
| 校验和 | 首部和数据的校验和，出错的报文直接丢弃 |
| 序列号与确认应答 | 每个字节都有序号，接收方用 ACK 告诉发送方"下一个期望收到的序号"，实现**按序交付和去重** |
| 超时重传 | 发送后启动定时器，超时（RTO，根据 RTT 动态计算）未收到 ACK 就重传 |
| 快速重传 | 收到 **3 个重复 ACK** 就立即重传，不必等超时；SACK 选项可告知具体缺失哪些段 |
| 滑动窗口 + 流量控制 | 接收方在 ACK 中通告接收窗口 `rwnd`，发送方发送量不超过它，**防止发送方太快把接收方缓冲区撑爆**；窗口为 0 时发送方定时发送窗口探测报文 |
| 拥塞控制 | 发送方维护拥塞窗口 `cwnd`，**防止把网络撑爆**：慢启动（指数增长）→ 达到阈值 `ssthresh` 后拥塞避免（线性增长）→ 出现丢包时快重传 + 快恢复（`cwnd` 减半）或超时（`cwnd` 重置为初始值、重新慢启动） |
| 连接管理 | 三次握手、四次挥手保证双方状态一致 |

发送窗口 = min(`rwnd`, `cwnd`)。流量控制是端到端的（照顾接收方），拥塞控制是全局的（照顾网络）。Linux 现在默认的拥塞控制算法是 CUBIC，Google 还提出了 BBR。

### Q9：什么是 TCP 粘包/拆包？怎么解决？【高频】

1. 原因：TCP 是**面向字节流**的协议，没有消息边界。发送端的 Nagle 算法会合并小包，发送/接收缓冲区会累积数据，大数据又会按 MSS 被拆分，所以接收方一次 `read` 可能读到多条消息粘在一起（粘包），也可能只读到半条（拆包）。
2. UDP 是面向报文的，每次 `receive` 得到一个完整数据报，**不存在粘包问题**。
3. 本质上需要在**应用层定义消息边界**：
   - **固定长度**：每条消息长度固定，不足补齐，简单但浪费空间；
   - **特殊分隔符**：如换行符，本章字符流案例用 `newLine()` + `readLine()` 就是这种思路（详见上文第 10 节）；
   - **消息头 + 消息体（长度字段）**：消息头中写明消息体长度，最常用，如自定义 RPC 协议、HTTP 的 `Content-Length`；
   - 使用成熟协议：HTTP、Protobuf 配合长度前缀等。
4. Netty 已经提供了现成的解码器：`FixedLengthFrameDecoder`、`LineBasedFrameDecoder`、`DelimiterBasedFrameDecoder`、`LengthFieldBasedFrameDecoder`。
5. 本章的 `shutdownOutput()` 方式相当于"一个连接只发一条消息"，只适合简单场景。

### Q10：什么是 SYN Flood 攻击？如何防御？【中频】

1. 服务端维护两个队列：**半连接队列（SYN 队列）**，存放收到 SYN、处于 SYN_RCVD 的连接；**全连接队列（accept 队列）**，存放三次握手完成、等待应用 `accept()` 的连接。
2. SYN Flood：攻击者伪造大量源 IP 发送 SYN 却不回第三次 ACK，服务端的半连接队列被占满并不断重传 SYN+ACK，正常用户的连接请求被丢弃，属于 DoS/DDoS 攻击。
3. 防御：
   - 开启 **SYN Cookies**（Linux `net.ipv4.tcp_syncookies = 1`）：半连接队列满时不再保存状态，把连接信息编码进 SYN+ACK 的序列号中，收到合法 ACK 再校验恢复；
   - 增大半连接队列 `tcp_max_syn_backlog`、减少 `tcp_synack_retries`；
   - 防火墙、流量清洗、CDN 等网络层防护。
4. 相关：Java 中 `new ServerSocket(port, backlog)` 的 `backlog` 指定全连接队列长度（默认 50，实际还受系统 `somaxconn` 限制）。应用 `accept()` 太慢导致全连接队列满时，新连接会被丢弃或拒绝。

### Q11：UDP 适用于哪些场景？一个 UDP 数据报最大能发多少数据？【中频】

1. 适用场景：对**实时性**要求高、能容忍少量丢包，或者请求-响应很短的场景：DNS 查询、DHCP、音视频通话与直播、在线游戏、物联网上报、QUIC/HTTP/3（在 UDP 之上自己实现可靠传输）。
2. 最大长度：UDP 首部的长度字段为 16 位，整个 UDP 数据报最大 65535 字节，减去 UDP 首部 8 字节和 IPv4 首部 20 字节，**IPv4 下单个数据报最多承载 65507 字节**数据。本章说的"64K 以内"就是这个意思（详见上文第 5 节）。
3. 实际建议：以太网 MTU 通常为 1500 字节，数据超过 1472（1500 - 20 - 8）字节会发生 IP 分片，任意一片丢失整个数据报就丢失，所以实际应用一般把单个 UDP 包控制在 MTU 以内。
4. Java 中如果接收端的 `DatagramPacket` 缓冲区小于数据报，**多余部分会被截断丢弃**（详见上文第 13 节）。
5. UDP 想要可靠，需要在应用层自己实现序号、确认、重传（如 QUIC、KCP）。

### 三、HTTP 与应用层

### Q12：HTTP 和 HTTPS 的区别？HTTPS 是如何保证安全的？【高频】

| 对比 | HTTP | HTTPS |
| --- | --- | --- |
| 安全性 | 明文传输，可被窃听、篡改、冒充 | HTTP + TLS（早期称 SSL），加密、完整性校验、身份认证 |
| 默认端口 | 80 | 443 |
| 证书 | 不需要 | 需要 CA 签发的数字证书 |
| 性能 | 无额外握手 | 多了 TLS 握手和加解密开销（TLS 1.3 已把完整握手降到 1-RTT） |

HTTPS 的核心思路：

1. **非对称加密协商密钥**（RSA 或 ECDHE 密钥交换），**对称加密传输数据**（如 AES），兼顾安全和性能。
2. **数字证书 + CA** 解决"公钥是不是真的服务器的"问题：浏览器内置受信任的根证书，用 CA 公钥验证服务器证书签名、域名、有效期。
3. **摘要算法 / MAC** 保证数据完整性，防篡改。

TLS 1.2 握手简述：ClientHello（支持的版本、加密套件、随机数）→ ServerHello + 证书 → 客户端验证证书、双方交换密钥参数 → 生成会话密钥 → 双方 Finished 后开始加密通信。

### Q13：HTTP/1.0、1.1、2、3 有什么区别？【中频】

| 版本 | 主要特点 |
| --- | --- |
| HTTP/1.0 | 默认**短连接**，每个请求都要新建 TCP 连接（可以用非标准的 `Connection: keep-alive` 扩展） |
| HTTP/1.1 | 默认**长连接**（persistent connection）；必须带 `Host` 头（支持虚拟主机）；支持分块传输 `Transfer-Encoding: chunked`、断点续传（`Range`）、更丰富的缓存控制（`Cache-Control`、`ETag`）；虽然定义了管道化（pipelining），但响应必须按顺序返回，存在**队头阻塞**，浏览器基本没有启用 |
| HTTP/2（2015） | **二进制分帧**；**多路复用**：一个 TCP 连接上并发多个流，解决 HTTP 层的队头阻塞；**HPACK 头部压缩**；服务器推送（Chrome 等浏览器已移除支持，实际很少用）；但仍基于 TCP，丢包时 **TCP 层的队头阻塞**仍在 |
| HTTP/3（RFC 9114，2022） | 基于 **QUIC**（运行在 UDP 之上），在 QUIC 中实现可靠传输和 TLS 1.3；流之间互不阻塞，彻底解决队头阻塞；建连更快（1-RTT，会话恢复可 0-RTT）；支持**连接迁移**（用连接 ID 而非四元组标识连接，网络切换不断线） |

### Q14：GET 和 POST 有什么区别？【高频】

| 对比 | GET | POST |
| --- | --- | --- |
| 语义 | 获取资源 | 提交数据、创建资源或执行处理 |
| 安全/幂等 | **安全且幂等**（按规范不应修改服务器状态） | 非幂等 |
| 参数位置 | 一般放在 URL 查询字符串中 | 一般放在请求体中 |
| 长度限制 | HTTP 规范**没有限制**，但浏览器和服务器对 URL 长度有限制（如 Tomcat 默认请求头大小 8KB） | 理论上无限制，由服务器配置决定（如 Tomcat `maxPostSize` 默认 2MB） |
| 缓存 | 可被浏览器/代理缓存，可收藏为书签 | 默认不缓存 |
| 历史记录 | 参数保留在浏览器历史中 | 不保留 |
| 编码 | 只能 URL 编码 | 支持 `application/x-www-form-urlencoded`、`multipart/form-data`、`application/json` 等 |

说明：

- "POST 比 GET 安全"只是相对而言（参数不显示在地址栏和日志里），在 HTTP 下二者都是明文，真正的安全靠 HTTPS。
- "GET 发一个 TCP 包，POST 发两个"的说法并不普遍成立，只是某些客户端实现的行为（例如使用 `Expect: 100-continue` 时），不是协议规定。
- 规范上 GET 也可以带请求体，但语义未定义，很多服务器和框架会忽略，不推荐。

### Q15：常见的 HTTP 状态码有哪些？【高频】

| 分类 | 状态码 |
| --- | --- |
| 1xx 信息 | 100 Continue、101 Switching Protocols（如升级为 WebSocket） |
| 2xx 成功 | **200** OK、201 Created、204 No Content、206 Partial Content（断点续传/分段下载） |
| 3xx 重定向 | **301** 永久重定向、**302** 临时重定向、**304** Not Modified（协商缓存命中）、307 临时重定向（不改变请求方法）、308 永久重定向（不改变请求方法） |
| 4xx 客户端错误 | **400** Bad Request、**401** Unauthorized（未认证）、**403** Forbidden（已认证但无权限）、**404** Not Found、405 Method Not Allowed、429 Too Many Requests（限流） |
| 5xx 服务端错误 | **500** Internal Server Error、**502** Bad Gateway（网关/代理收到上游无效响应，如上游服务挂了）、**503** Service Unavailable（过载或维护）、**504** Gateway Timeout（网关等待上游超时） |

常考辨析：301 vs 302（永久 vs 临时，影响浏览器缓存和搜索引擎）、401 vs 403、502 vs 504。

### Q16：Cookie 和 Session 的区别？【高频】

| 对比 | Cookie | Session |
| --- | --- | --- |
| 存储位置 | **客户端**（浏览器） | **服务端**（内存、Redis 等） |
| 安全性 | 较低，可被查看和篡改，敏感信息不应明文存放 | 较高，客户端只持有 Session ID |
| 大小 | 单个约 4KB，每个域名数量有限 | 理论上不限，但占用服务器资源 |
| 生命周期 | 由 `Expires`/`Max-Age` 决定，不设置则关闭浏览器失效 | 由服务器超时时间控制（Tomcat 默认 30 分钟） |

关系与延伸：

- HTTP 是**无状态**的。服务端创建 Session 后把 Session ID 通过 Cookie（Tomcat 中名为 `JSESSIONID`）下发，浏览器后续请求自动带上，服务端据此找到对应 Session。禁用 Cookie 时可以用 URL 重写传递。
- 分布式部署下 Session 不共享，常见方案：Session 粘滞、Session 复制、**集中存储（Spring Session + Redis）**，或改用无状态的 **Token/JWT**。
- 安全相关的 Cookie 属性：`HttpOnly`（防 XSS 读取）、`Secure`（仅 HTTPS 传输）、`SameSite`（缓解 CSRF）。

### Q17：DNS 解析的过程是怎样的？【中频】

以访问 `www.example.com` 为例：

1. 浏览器 DNS 缓存 → 操作系统 DNS 缓存 → 本地 `hosts` 文件；
2. 都没有命中，则向**本地 DNS 服务器**（运营商或公司配置的递归解析器，如 `8.8.8.8`）发起查询，客户端与本地 DNS 之间通常是**递归查询**；
3. 本地 DNS 服务器没有缓存时进行**迭代查询**：
   - 询问**根域名服务器** → 返回 `.com` 顶级域名服务器地址；
   - 询问 **`.com` 顶级域名服务器** → 返回 `example.com` 的权威域名服务器地址；
   - 询问**权威域名服务器** → 返回 `www.example.com` 的 IP；
4. 本地 DNS 缓存结果（按 TTL）并返回给客户端。

补充：

- DNS 查询主要使用 **UDP 53 端口**；响应过大（传统上超过 512 字节，EDNS 可以扩大这个限制）被截断时，或进行区域传送时使用 TCP。
- 常见记录类型：A（IPv4）、AAAA（IPv6）、CNAME（别名）、MX（邮件）、NS（域名服务器）。
- Java 中 `InetAddress.getByName()` 会走这一流程，并且 JVM 自己也有 DNS 缓存（`networkaddress.cache.ttl`，未启用安全管理器时默认缓存 30 秒），切换 DNS 后可能需要注意这个缓存。

### Q18：从浏览器输入 URL 到页面展示，发生了什么？【高频】

1. **解析 URL**：判断协议、域名、端口、路径；检查浏览器缓存（强缓存命中则直接使用）。
2. **DNS 解析**：把域名解析为 IP（见 Q17）。
3. **建立 TCP 连接**：三次握手（见 Q4）；如果是 HTTPS，再进行 **TLS 握手**（见 Q12）；HTTP/3 则是 QUIC 握手。
4. **发送 HTTP 请求**：请求行、请求头（Host、Cookie 等）、请求体。数据在各层封装，经过路由器逐跳转发（期间会用到 ARP 获取下一跳 MAC 地址）。
5. **服务器处理**：可能经过 CDN、负载均衡（Nginx）、Web 服务器（Tomcat）、应用程序、数据库/缓存，生成响应。
6. **返回 HTTP 响应**：状态码、响应头（`Content-Type`、`Set-Cookie`、缓存头）、响应体（HTML）。
7. **浏览器解析渲染**：解析 HTML 构建 DOM 树，解析 CSS 构建 CSSOM，合成渲染树 → 布局（Layout）→ 绘制（Paint）→ 合成显示；遇到 JS、CSS、图片等资源继续发起请求。
8. **连接关闭或复用**：HTTP/1.1 默认长连接可复用；最终关闭时四次挥手（见 Q5）。

### 四、Java Socket 编程

### Q19：Java 中 TCP Socket 编程的基本流程是什么？【高频】

详见上文第 7 节表格，要点：

1. 服务端：`new ServerSocket(port)`（底层完成 socket + bind + listen）→ 循环 `accept()` 阻塞等待，每接受一个连接返回一个新的 `Socket` → 通过 `getInputStream()`/`getOutputStream()` 读写 → 关闭。
2. 客户端：`new Socket(host, port)`（底层完成三次握手）→ 获取流读写 → 关闭。
3. `ServerSocket` 只负责"接客"，真正通信用的是 `accept()` 返回的 `Socket`；一个 `ServerSocket` 可以 `accept()` 出多个 `Socket`。
4. 底层对应的系统调用：服务端 `socket → bind → listen → accept → read/write → close`；客户端 `socket → connect → write/read → close`。
5. 三次握手由内核在 `accept()` 之前完成，`accept()` 只是从全连接队列中取出已建立的连接。

### Q20：`accept()`、`read()` 为什么会阻塞？BIO 一连接一线程有什么问题？【高频】

1. `accept()` 在没有新连接时阻塞；`InputStream.read()` 在没有数据且对方未关闭输出时阻塞（详见上文第 9 节）。所以单线程的 BIO 服务器同一时刻只能服务一个客户端。
2. 常见改进是**每来一个连接创建一个线程**处理，问题是：
   - 线程是重量级资源（每个平台线程默认栈约 1MB），连接数上千时内存和**线程上下文切换**开销巨大；
   - 大量线程实际上都阻塞在 `read()` 上空等，资源利用率低；
   - 连接过多时可能 `OutOfMemoryError: unable to create new native thread`。
3. 用**线程池**（"伪异步 IO"）可以限制线程数，但慢连接会占满线程池，其他请求排队。
4. 根本解决：**NIO + IO 多路复用**（一个线程用 `Selector` 管理成千上万个连接，只处理已就绪的），以及在此基础上封装的 Netty。
5. 版本补充：JDK 21 正式引入**虚拟线程**（JEP 444），虚拟线程阻塞在 IO 上时会让出底层载体线程，让"一个请求一个线程"的阻塞式写法也能支撑高并发。

### Q21：为什么需要 `shutdownOutput()`？它和 `close()` 有什么区别？【中频】

详见上文第 9 节，面试回答要点：

1. TCP 是字节流，接收方只能通过"读到 `-1`"知道对方发送完毕，而 `-1` 只有在对方**关闭输出方向**（发出 FIN）后才会出现。
2. 双向通信时客户端还要读回复，不能关闭 socket，所以用 `shutdownOutput()` 只关闭输出方向，即 TCP 的**半关闭**（发送 FIN，但仍能接收数据）。
3. 关闭 `socket.getOutputStream()` 返回的流或调用 `socket.close()` 会**关闭整个 socket**，之后读写都会抛 `SocketException`。
4. 更通用的做法是在应用层定义消息边界（换行符、长度前缀，见 Q9），这样一个连接就可以收发多条消息。

### Q22：常用的 Socket 选项有哪些？【中频】

| 选项 | Java 方法 | 作用 |
| --- | --- | --- |
| `SO_TIMEOUT` | `setSoTimeout(ms)` | 设置 `read()`（或 `ServerSocket.accept()`）的最长阻塞时间，超时抛 `SocketTimeoutException`，但 socket 仍然有效；默认 0 表示无限等待 |
| 连接超时 | `socket.connect(addr, timeoutMs)` | 限制建立连接的时间；`new Socket(host, port)` 不能设置连接超时 |
| `TCP_NODELAY` | `setTcpNoDelay(true)` | 禁用 **Nagle 算法**。Nagle 会把小包攒起来，在前一个包被确认后再发送，以减少小包数量；但与接收方的**延迟确认**叠加时可能产生明显延迟（Linux 上延迟确认的最小超时约 40ms）。RPC、游戏等低延迟场景通常开启 `TCP_NODELAY`（Netty 中也常设置） |
| `SO_KEEPALIVE` | `setKeepAlive(true)` | TCP 保活：连接空闲一段时间后发送探测包检测对方是否存活。Linux 默认空闲 **2 小时**（`tcp_keepalive_time = 7200` 秒）才开始探测，时间太长，所以实际项目通常在**应用层做心跳**（如 Netty `IdleStateHandler`） |
| `SO_REUSEADDR` | `setReuseAddress(true)` | 允许绑定处于 TIME_WAIT 的端口，服务重启时常用（需在 `bind` 前设置） |
| `SO_LINGER` | `setSoLinger(true, sec)` | 控制 `close()` 时如何处理未发送的数据；设置为 0 秒时 `close()` 会直接发送 RST，跳过四次挥手和 TIME_WAIT |
| `SO_RCVBUF` / `SO_SNDBUF` | `setReceiveBufferSize` / `setSendBufferSize` | 内核接收/发送缓冲区大小，影响吞吐量和 TCP 窗口 |

易混点：**TCP 的 keepalive**（传输层保活探测）和 **HTTP 的 keep-alive**（应用层复用 TCP 连接，即长连接）是两回事。

### Q23：select、poll、epoll 有什么区别？【高频】

三者都是 Linux 下的 **IO 多路复用**机制：一个线程同时监视多个文件描述符（fd），哪个就绪就处理哪个。Java NIO 的 `Selector` 在 Linux 上默认基于 epoll 实现（macOS 上基于 kqueue）。

| 对比 | select | poll | epoll |
| --- | --- | --- | --- |
| fd 集合结构 | 位图 `fd_set` | `pollfd` 结构体数组 | 内核中用**红黑树**保存监听的 fd，用**就绪链表**保存就绪的 fd |
| 最大连接数 | 受 `FD_SETSIZE` 限制，默认 **1024** | 无硬性上限（受系统最大文件数限制） | 无硬性上限 |
| 每次调用的拷贝 | 每次都要把整个 fd 集合从用户态拷贝到内核态 | 同 select | fd 通过 `epoll_ctl` **只注册一次**，`epoll_wait` 时无需重复拷贝 |
| 获取就绪 fd | 内核和用户态都要**遍历**所有 fd，O(n) | 同样遍历，O(n) | 内核通过**回调**把就绪的 fd 放进就绪链表，`epoll_wait` 只返回就绪的 fd，与就绪数量相关 |
| 触发方式 | 水平触发 | 水平触发 | 支持**水平触发 LT**（默认，只要还有数据就一直通知）和**边缘触发 ET**（状态变化时只通知一次，需要一次读完，配合非阻塞 IO） |

- epoll 的三个系统调用：`epoll_create`（创建实例）、`epoll_ctl`（增删改监听的 fd）、`epoll_wait`（等待就绪事件）。
- 结论：在**连接数多、活跃连接少**的场景（典型的高并发长连接服务器）epoll 优势明显；Nginx、Redis、Netty 在 Linux 上都基于 epoll。
- 网上常说"epoll 用 mmap 共享内存来避免拷贝"，这是误传，epoll 的就绪事件仍然通过拷贝返回给用户态，它高效的关键在于"注册一次"和"只返回就绪的 fd"。

### Q24：Netty 是什么？为什么不直接用 JDK NIO？【中频】

1. Netty 是一个基于 NIO 的**异步、事件驱动**的高性能网络应用框架，被 Dubbo、RocketMQ、Elasticsearch、gRPC-Java、Spring WebFlux（Reactor Netty）等广泛使用。
2. JDK 原生 NIO 的问题：API 复杂（Buffer 的 `flip` 等操作易错），需要自己处理断线重连、半包粘包、心跳、异常等；还存在著名的 **epoll 空轮询 bug**（`select()` 在没有就绪事件时被意外唤醒并立即返回，导致 CPU 100%），Netty 通过检测空轮询次数（默认 512 次）后**重建 Selector** 来规避。
3. 核心组件：
   - `EventLoopGroup` / `EventLoop`：事件循环线程，一个 `EventLoop` 绑定一个线程，负责多个 `Channel` 的 IO 事件；
   - `Channel`：对网络连接的抽象；
   - `ChannelPipeline` + `ChannelHandler`：责任链模式，入站/出站处理器串成流水线，编解码、业务逻辑都写成 Handler；
   - `ByteBuf`：替代 `ByteBuffer`，读写索引分离无需 `flip`、可自动扩容、支持池化和堆外内存；
   - `Bootstrap` / `ServerBootstrap`：启动引导类。
4. 线程模型：**主从 Reactor 多线程模型**，`BossGroup` 负责 `accept` 新连接，`WorkerGroup` 负责已建立连接的读写。
5. 性能特性：零拷贝（`CompositeByteBuf`、`slice`、`FileRegion` 底层使用 `transferTo`）、内存池、无锁化串行设计（一个 Channel 的事件始终由同一个 EventLoop 处理）、高效的编解码器（内置粘包拆包解码器，见 Q9）。

---

## 15. 本章重点回顾

- [ ] IP 唯一标识主机（IPv4：4 字节，点分十进制，A/B/C/D/E 类；IPv6：16 字节，十六进制冒号分隔）；`127.0.0.1` 为本机。
- [ ] 域名方便记忆，由 DNS 映射为 IP；端口标识主机上的程序，范围 0~65535，0~1024 已被占用；常见端口 MySQL 3306、Tomcat 8080。
- [ ] TCP/IP 四层模型：应用层、传输层（TCP/UDP）、网络层（IP）、物理+数据链路层。
- [ ] TCP：面向连接、三次握手、可靠、可传大量数据、需释放连接效率低；UDP：无连接、数据报 ≤ 64K、不可靠、无需释放资源速度快。
- [ ] `InetAddress`：`getLocalHost()`、`getByName()`、`getHostName()`、`getHostAddress()`。
- [ ] Socket 两端都要有，网络通信就是 Socket 间通过 IO 流通信；`ServerSocket(port)` 监听，`accept()` 阻塞等待并返回 `Socket`，可返回多个。
- [ ] 双向通信必须设置**结束标记**：字节流用 `socket.shutdownOutput()`；字符流用 `newLine()` + 对方 `readLine()`，并且必须 `flush()`。
- [ ] Socket 的字节流可用 `InputStreamReader`/`OutputStreamWriter` 转换成字符流。
- [ ] 文件上传/下载用字节流，`StreamUtils.streamToByteArray`（`ByteArrayOutputStream`）收集字节；写完要 `flush()` + `shutdownOutput()`。
- [ ] `netstat -an` 查看端口监听（LISTENING）和连接（ESTABLISHED）；客户端端口由 TCP/IP 随机分配。
- [ ] UDP：`DatagramSocket(port)` 指定接收端口，`DatagramPacket` 装包（数据、长度、目标 IP、端口）/拆包（`getData()`、`getLength()`），`receive()` 阻塞；没有服务端/客户端，只有发送端/接收端。
- [ ] 先启动服务端/接收端，再启动客户端/发送端；用完关闭流和 socket。
