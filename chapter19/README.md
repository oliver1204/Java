# 第 19 章 IO 流

本章讲解 Java 的文件操作和 IO 流体系，包括字节流、字符流、处理流（包装流）、对象流、转换流、打印流以及 `Properties` 配置文件读写。

## 主要内容

| 包 / 文件 | 知识点 |
| --- | --- |
| `file` | `File` 类：创建文件的三种方式、获取文件信息（名称、路径、大小、是否存在等）、目录的创建与删除（`mkdir`/`mkdirs`/`delete`） |
| `inputstream_` | `FileInputStream` 按字节读取文件；`ObjectInputStream` 反序列化 |
| `outputstream_` | `FileOutputStream` 写文件（覆盖与追加）；文件拷贝（`FileCopy`）；`BufferedInputStream`/`BufferedOutputStream` 拷贝二进制文件；`ObjectOutputStream` 序列化（`Dog` 实现 `Serializable`、`serialVersionUID`、`transient`） |
| `reader_` / `writer_` | `FileReader`、`FileWriter`（必须 `close`/`flush` 才会写入）；`BufferedReader` 按行读取、`BufferedWriter`、使用字符缓冲流拷贝文本文件 |
| 根包 `Reader_` 等 | 模拟处理流的设计：**修饰器模式**（处理流包装节点流） |
| `standard` | 标准输入输出：`System.in`、`System.out` |
| `transformation` | 乱码问题（`CodeQuestion`）；转换流 `InputStreamReader`、`OutputStreamWriter` 指定编码；`PrintWriter` |
| `printstream` | 打印流 `PrintStream`，可修改输出位置 |
| `properties_` | 传统方式读取配置文件的不便；`Properties` 的 `load`、`getProperty`、`setProperty`、`store` |

根目录下的 `*.uml` 为 IO 流类图，`src` 下的 `*.properties` 为配置文件示例。

## 课后作业（`homework`）

- 判断目录是否存在并创建，再创建 `hello.txt` 写入内容。
- 用 `BufferedReader` 读取文本文件，为每行加上行号后输出。
- 从 `dog.properties` 读取属性初始化 `Dog` 对象，并序列化到文件、再反序列化。

## 小结

- 按数据单位分为字节流（二进制文件）和字符流（文本文件）；按角色分为节点流和处理流。
- 处理流用修饰器模式包装节点流，提供缓冲等功能，关闭外层流即可。
- 序列化的类必须实现 `Serializable`，其属性类型也需要可序列化，`static` 和 `transient` 成员不会被序列化。
