# 第 21 章 网络编程 学习笔记

本章先介绍网络通信的基础概念（IP、域名、端口、协议、TCP/IP 模型、TCP 与 UDP），再学习 Java 中的 `InetAddress`，然后重点掌握基于 **Socket 的 TCP 编程**（字节流、字符流、双向通信、文件上传）和基于 **`DatagramSocket` 的 UDP 编程**，最后完成三道综合作业。网络编程大量用到第 19 章的 IO 流知识。

> 说明：源码中 UDP 示例写死了 IP `192.168.12.1`（老师电脑的 IP），自己运行时要改成本机 IP，或者改用 `InetAddress.getLocalHost()`。文件路径是 Windows 写法（`e:\\...`），需按自己的系统修改。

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
7. 源码中的 IP `192.168.12.1` 是老师的机器 IP，自己运行时改为本机 IP 或 `InetAddress.getLocalHost()`。
8. 两端端口不能相同（同一台机器上同一端口只能被一个 `DatagramSocket` 绑定）。

示例代码：`udp/UDPReceiverA.java`、`udp/UDPSenderB.java`

---

## 14. 本章作业

### 作业 1：TCP 字符流问答（`homework/Homework01Server.java`、`Homework01Client.java`）

**要求**：

1. 使用**字符流**的方式，编写一个客户端程序和服务器端程序；
2. 客户端发送 `"name"`，服务器端接收到后，返回 `"我是韩顺平"`；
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
5. 用 `BufferedOutputStream(new FileOutputStream("e:\\" + downloadFileName + ".mp3"))` 写入磁盘（输入"高山流水"得到 `高山流水.mp3`；输入其它名字如"韩顺平"，得到的是内容为无名.mp3 的 `韩顺平.mp3`）；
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
