# 第 21 章 网络编程

本章介绍网络通信的基本概念，以及使用 Java 进行 TCP 和 UDP 编程。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `api` | 网络基础：IP 地址、域名、端口号、网络协议（TCP/IP 四层模型）；`InetAddress`：获取本机/指定主机的地址、主机名和 IP |
| `socket` | Socket 编程（TCP）：`ServerSocket` 监听端口并 `accept()`，`Socket` 连接服务器<br>`SocketTCP01`：字节流，客户端发送、服务端接收<br>`SocketTCP02`：双向通信，使用 `shutdownOutput()` 设置结束标记<br>`SocketTCP03`：字符流通信，使用转换流和 `newLine()` + `flush()` |
| `upload` | TCP 文件上传：客户端读取本地图片发送给服务端，服务端保存后回复“收到图片”；`StreamUtils` 工具类将输入流转为字节数组/字符串 |
| `udp` | UDP 编程：`DatagramSocket` + `DatagramPacket`，无连接、数据包最大 64K；A、B 互相收发消息 |

## 课后作业（`homework`）

- 字符流实现 TCP 问答：客户端发送 `name` / `hobby`，服务端给出相应回答。
- UDP 问答：发送“四大名著是哪些”，接收端回复答案。
- TCP 文件下载：客户端输入音乐名，服务端返回对应文件（`无名.mp3`、`高山流水.mp3`），找不到时返回默认文件。

## 小结

- TCP 面向连接、可靠，适合大量数据传输，需要三次握手；UDP 无连接、不可靠但速度快。
- 通信完成后要关闭流和 Socket；客户端连接服务端后，客户端端口由 TCP/IP 随机分配。
- 使用 `netstat -an` 可以查看当前主机的网络连接和端口监听情况。
