# 第 19 章 IO 流 学习笔记

本章围绕"程序如何与文件（以及其它数据源）交换数据"展开：先学 `File` 类操作文件和目录，再学 IO 流的原理与分类，然后依次掌握字节流、字符流、处理流（缓冲流、对象流、转换流、打印流），最后学习用 `Properties` 读写配置文件。

> 说明：源码中的路径都是 Windows 写法（如 `e:\\news1.txt`），在 macOS/Linux 上运行需要换成自己的路径（如 `/Users/xxx/news1.txt`）。`src\\mysql.properties` 这类相对路径是相对于 IDEA 的工作目录（通常是模块/项目根目录）。

---

## 目录

1. [文件与流的概念](#1-文件与流的概念)
2. [File 类：创建文件](#2-file-类创建文件)
3. [File 类：获取文件信息](#3-file-类获取文件信息)
4. [File 类：目录操作](#4-file-类目录操作)
5. [IO 流原理与分类](#5-io-流原理与分类)
6. [FileInputStream 字节输入流](#6-fileinputstream-字节输入流)
7. [FileOutputStream 字节输出流](#7-fileoutputstream-字节输出流)
8. [文件拷贝](#8-文件拷贝)
9. [FileReader 与 FileWriter](#9-filereader-与-filewriter)
10. [节点流与处理流、修饰器模式](#10-节点流与处理流修饰器模式)
11. [BufferedReader 与 BufferedWriter](#11-bufferedreader-与-bufferedwriter)
12. [BufferedInputStream 与 BufferedOutputStream](#12-bufferedinputstream-与-bufferedoutputstream)
13. [对象流：序列化与反序列化](#13-对象流序列化与反序列化)
14. [标准输入输出流](#14-标准输入输出流)
15. [乱码问题与转换流](#15-乱码问题与转换流)
16. [打印流 PrintStream 与 PrintWriter](#16-打印流-printstream-与-printwriter)
17. [Properties 配置文件](#17-properties-配置文件)
18. [本章作业](#18-本章作业)
- [面试重点](#面试重点)
19. [本章重点回顾](#19-本章重点回顾)

---

## 1. 文件与流的概念

**文件**：保存数据的地方，比如 `.txt` 文本、`.jpg` 图片、`.mp4` 视频、`.doc` 文档等。

**文件流**：文件在程序中是以"流"的形式来操作的。

```
            输入流 (读)
  文件(磁盘) ──────────────> Java 程序(内存)
  文件(磁盘) <────────────── Java 程序(内存)
            输出流 (写)
```

- **流**：数据在数据源（文件）和程序（内存）之间经历的路径。
- **输入流**：数据从数据源（文件）到程序（内存）的路径 —— 读。
- **输出流**：数据从程序（内存）到数据源（文件）的路径 —— 写。

易错点：输入/输出是**站在程序（内存）的角度**说的。"把内容写到文件里"对程序来说是**输出**；"读取文件内容"是**输入**。

---

## 2. File 类：创建文件

### 概念

`java.io.File` 是文件和目录路径名的抽象表示。它实现了 `Serializable` 和 `Comparable<File>` 接口。`File` 只负责描述/操作文件本身（创建、删除、查询信息），**不负责读写文件内容**，读写内容要靠 IO 流。

### 三种构造方式

| 构造器 | 含义 | 示例 |
| --- | --- | --- |
| `new File(String pathname)` | 根据完整路径构建 | `new File("e:\\news1.txt")` |
| `new File(File parent, String child)` | 父目录 `File` 对象 + 子路径 | `new File(new File("e:\\"), "news2.txt")` |
| `new File(String parent, String child)` | 父目录字符串 + 子路径 | `new File("e:\\", "news4.txt")` |

创建文件调用 `createNewFile()`：

```java
File file = new File("e:\\", "news4.txt");
try {
    file.createNewFile();   // 真正在磁盘上创建文件
    System.out.println("创建成功~");
} catch (IOException e) {
    e.printStackTrace();
}
```

### 使用细节

1. `new File(...)` 之后，`file` **在 Java 程序中只是一个对象**；只有执行了 `createNewFile()` 方法，才会真正在磁盘创建该文件。
2. `createNewFile()` 声明抛出 `IOException`（编译时异常），必须处理。
3. `createNewFile()` 返回 `boolean`：文件不存在且创建成功返回 `true`；文件已存在返回 `false`（不会覆盖）。父目录不存在时会抛 `IOException`。
4. Windows 路径分隔符 `\` 在字符串里要写成 `\\`；也可以直接用 `/`，Java 在 Windows 上同样识别。
5. 跨平台写法可以用 `File.separator`。

示例代码：`file/FileCreate.java`

---

## 3. File 类：获取文件信息

### 常用方法

| 方法 | 作用 | 返回类型 |
| --- | --- | --- |
| `getName()` | 文件名 | `String` |
| `getAbsolutePath()` | 绝对路径 | `String` |
| `getParent()` | 父级目录 | `String` |
| `length()` | 文件大小（**字节数**） | `long` |
| `exists()` | 是否存在 | `boolean` |
| `isFile()` | 是否是文件 | `boolean` |
| `isDirectory()` | 是否是目录 | `boolean` |

```java
File file = new File("e:\\news1.txt");
System.out.println("文件名字=" + file.getName());           // news1.txt
System.out.println("文件绝对路径=" + file.getAbsolutePath()); // e:\news1.txt
System.out.println("文件父级目录=" + file.getParent());      // e:\
System.out.println("文件大小(字节)=" + file.length());
System.out.println("文件是否存在=" + file.exists());         // true
System.out.println("是不是一个文件=" + file.isFile());       // true
System.out.println("是不是一个目录=" + file.isDirectory());  // false
```

### 细节

1. `length()` 返回的是**字节数**。UTF-8 编码下，一个英文字母占 1 个字节，一个汉字一般占 3 个字节；GBK 下一个汉字占 2 个字节。所以 `"hello你好"` 用 UTF-8 保存，`length()` 为 5 + 6 = 11。
2. 文件不存在时 `length()` 返回 `0`，`exists()`、`isFile()`、`isDirectory()` 都返回 `false`。

示例代码：`file/FileInformation.java`

---

## 4. File 类：目录操作

### 方法

| 方法 | 作用 |
| --- | --- |
| `mkdir()` | 创建**一级**目录（父目录必须已存在） |
| `mkdirs()` | 创建**多级**目录（父目录不存在会一并创建） |
| `delete()` | 删除**空目录**或文件 |

```java
// 判断 D:\demo\a\b\c 是否存在，存在就提示，否则创建
String directoryPath = "D:\\demo\\a\\b\\c";
File file = new File(directoryPath);
if (file.exists()) {
    System.out.println(directoryPath + "存在..");
} else {
    if (file.mkdirs()) {   // 多级目录要用 mkdirs()
        System.out.println(directoryPath + "创建成功..");
    } else {
        System.out.println(directoryPath + "创建失败...");
    }
}
```

### 细节

1. **在 Java 编程中，目录也被当做文件**：判断目录是否存在、删除目录，用的也是 `File` 的 `exists()`、`delete()`。
2. 用 `mkdir()` 创建 `D:\demo\a\b\c` 时，如果 `D:\demo\a\b` 不存在，会返回 `false`（创建失败）。
3. `delete()` 只能删除文件或**空目录**，目录非空时返回 `false`；删除不走回收站。
4. 三个方法都返回 `boolean`，通过返回值判断是否成功，而不是抛异常。

示例代码：`file/Directory_.java`

---

## 5. IO 流原理与分类

### 5.1 IO 原理

1. I/O 是 Input/Output 的缩写，用于处理数据传输，如读写文件、网络通讯等。
2. Java 程序中，对于数据的输入/输出操作以"流（stream）"的方式进行。
3. `java.io` 包下提供了各种"流"类和接口，用以获取不同种类的数据，并通过方法输入或输出数据。
4. 输入 input：读取外部数据（磁盘、光盘等存储设备的数据）到程序（内存）中。
5. 输出 output：将程序（内存）数据输出到磁盘、光盘等存储设备中。

### 5.2 流的分类

| 分类标准 | 类别 | 说明 |
| --- | --- | --- |
| 操作数据单位 | 字节流（8 bit） | 适合二进制文件（图片、音频、视频、doc、pdf），也能处理文本 |
| | 字符流（按字符） | 适合文本文件，读写中文更方便 |
| 数据流向 | 输入流 | 数据源 → 程序 |
| | 输出流 | 程序 → 数据源 |
| 流的角色 | 节点流 | 直接从特定数据源读写数据，如 `FileReader`、`FileInputStream` |
| | 处理流（包装流） | 包装在已存在的流之上，提供更强的功能，如 `BufferedReader` |

### 5.3 四个抽象基类

| 抽象基类 | 字节流 | 字符流 |
| --- | --- | --- |
| 输入流 | `InputStream` | `Reader` |
| 输出流 | `OutputStream` | `Writer` |

细节：

1. 这四个类都是**抽象类**，不能直接 `new`，要使用其子类。
2. Java 的 IO 流共涉及 40 多个类，实际上非常规则，都是从这 4 个抽象基类派生的。
3. 由这 4 个类派生出来的子类名称都以其父类名作为子类名**后缀**：`FileInputStream`、`FileReader`、`BufferedWriter` ……看后缀就知道是字节流还是字符流、输入还是输出。

### 5.4 IO 体系图（常用类）

```
InputStream (字节输入, 抽象)
├── FileInputStream            文件字节输入流 (节点流)
├── ByteArrayInputStream       字节数组输入流 (节点流)
├── PipedInputStream           管道 (节点流)
├── ObjectInputStream          对象输入流 (处理流, 反序列化)
└── FilterInputStream
    ├── BufferedInputStream    缓冲字节输入流 (处理流)
    └── DataInputStream

OutputStream (字节输出, 抽象)
├── FileOutputStream           文件字节输出流 (节点流)
├── ByteArrayOutputStream      字节数组输出流 (节点流)
├── PipedOutputStream
├── ObjectOutputStream         对象输出流 (处理流, 序列化)
└── FilterOutputStream
    ├── BufferedOutputStream   缓冲字节输出流 (处理流)
    ├── DataOutputStream
    └── PrintStream            字节打印流 (System.out 的类型)

Reader (字符输入, 抽象)
├── InputStreamReader          转换流: 字节 -> 字符
│   └── FileReader             文件字符输入流
├── BufferedReader             缓冲字符输入流 (处理流)
├── CharArrayReader
├── StringReader
└── PipedReader

Writer (字符输出, 抽象)
├── OutputStreamWriter         转换流: 字符 -> 字节
│   └── FileWriter             文件字符输出流
├── BufferedWriter             缓冲字符输出流 (处理流)
├── PrintWriter                字符打印流
├── CharArrayWriter
├── StringWriter
└── PipedWriter
```

> 根目录下的 `InputStream.uml`、`OutputStream.uml`、`FileReader.uml`、`FileWriter.uml`、`BufferedInputStream.uml` 是 IDEA 生成的类图，可以在 IDEA 中打开查看继承关系。从图中可以看到：`FileReader` 继承 `InputStreamReader`，`FileWriter` 继承 `OutputStreamWriter`，`BufferedInputStream` 继承 `FilterInputStream`；四个抽象基类都实现了 `Closeable`（因此都有 `close()`，也可用于 try-with-resources），输出流 `OutputStream`、`Writer` 还实现了 `Flushable`（有 `flush()`）。

---

## 6. FileInputStream 字节输入流

### 概念

`FileInputStream`：文件字节输入流，按字节从文件读数据到程序（文件 → 程序）。

### 两个核心 read 方法

| 方法 | 读取方式 | 返回值 |
| --- | --- | --- |
| `int read()` | 每次读 **1 个字节** | 返回读到的字节数据（0~255）；到文件末尾返回 **-1** |
| `int read(byte[] b)` | 每次最多读 `b.length` 个字节到数组 | 返回**实际读取的字节数**；到文件末尾返回 **-1** |
| `int read(byte[] b, int off, int len)` | 最多读 `len` 个字节，从 `b[off]` 开始放 | 同上 |

```java
// 方式1：单字节读取，效率低
int readData;
FileInputStream fis = new FileInputStream("e:\\hello.txt");
while ((readData = fis.read()) != -1) {
    System.out.print((char) readData); // 转成 char 显示
}

// 方式2：字节数组读取，效率高
byte[] buf = new byte[8]; // 一次最多读 8 个字节
int readLen;
while ((readLen = fis.read(buf)) != -1) {
    System.out.print(new String(buf, 0, readLen)); // 按实际长度构建字符串
}
fis.close();
```

### 使用细节

1. 读取完毕的标志是返回 **-1**，因此常用 `while ((x = fis.read(...)) != -1)` 的固定写法。
2. 如果没有可用输入，`read` 方法会**阻塞**。
3. 使用 `read(byte[])` 时，一定要用 `new String(buf, 0, readLen)`，**不能用 `new String(buf)`**：最后一次读取可能不足 `buf.length` 个字节，数组后半部分是上一次残留的旧数据。
4. 流用完必须在 `finally` 中 `close()` 释放资源；关闭前最好判断是否为 `null`（构造时如果文件不存在会抛 `FileNotFoundException`，此时引用仍为 `null`）。
5. 单字节读取效率低，每次 `read()` 都是一次实际的读操作；字节数组读取能显著减少 IO 次数。

### 中文乱码原因

文件中包含中文时，用 `read()` 单字节读取再 `(char)` 强转会出现乱码：UTF-8 下一个汉字占 **3 个字节**，单字节读取把一个汉字拆成了 3 次读取，每个字节单独转成 `char` 自然不是原来的字。
用 `read(byte[])` 时，如果一个汉字的 3 个字节恰好被数组边界截断（比如 `buf` 长度为 8），同样可能乱码。
**结论**：读写文本（特别是含中文）优先用字符流；字节流适合二进制文件。

示例代码：`inputstream_/FileInputStream_.java`

---

## 7. FileOutputStream 字节输出流

### 概念

`FileOutputStream`：文件字节输出流，把程序中的数据按字节写入文件（程序 → 文件）。

### 覆盖与追加

| 构造器 | 写入方式 |
| --- | --- |
| `new FileOutputStream(filePath)` | **覆盖**：写入时会覆盖原来的内容 |
| `new FileOutputStream(filePath, true)` | **追加**：写到文件末尾 |

### write 方法

| 方法 | 作用 |
| --- | --- |
| `write(int b)` | 写入一个字节，如 `write('H')`（char 自动转 int） |
| `write(byte[] b)` | 写入整个字节数组，如 `write(str.getBytes())` |
| `write(byte[] b, int off, int len)` | 写入数组中从 `off` 开始的 `len` 个字节 |

```java
FileOutputStream fos = new FileOutputStream("e:\\a.txt", true); // 追加
String str = "hsp,world!";
fos.write(str.getBytes(), 0, 3); // 只写入 "hsp"
fos.close();
```

### 使用细节

1. 如果文件**不存在，会自动创建**该文件（但父目录必须存在，否则抛 `FileNotFoundException`）。
2. `str.getBytes()` 可以把字符串转换成字节数组（使用平台默认编码）。
3. 覆盖模式的"覆盖"是指：**每次创建流对象时**会清空原文件；同一个流对象多次调用 `write`，内容是依次写在后面的，不会互相覆盖。
4. `FileOutputStream` 没有缓冲区，`write` 直接写到文件，不调用 `flush` 也能写入；但仍然必须 `close` 释放资源。

示例代码：`outputstream_/FileOutputStream01.java`

---

## 8. 文件拷贝

### 思路

1. 创建文件**输入流**，将文件读入到程序；
2. 创建文件**输出流**，将读取到的文件数据写入到指定文件；
3. **一边读，一边写**，用字节数组提高效率。

```java
FileInputStream fis = new FileInputStream("e:\\Koala.jpg");
FileOutputStream fos = new FileOutputStream("e:\\Koala3.jpg");
byte[] buf = new byte[1024];
int readLen;
while ((readLen = fis.read(buf)) != -1) {
    fos.write(buf, 0, readLen); // 一定要用这个方法
}
fis.close();
fos.close();
```

### 注意事项

1. 写入时**一定要用 `write(buf, 0, readLen)`**，不能用 `write(buf)`。原因同上：最后一次读取不满 1024 字节时，`write(buf)` 会把数组中残留的旧数据也写进去，导致目标文件变大、内容损坏。
2. 不要先把整个文件读进内存再写（大文件会占用大量内存），边读边写即可。
3. 图片、视频等二进制文件**必须用字节流**拷贝。

示例代码：`outputstream_/FileCopy.java`

---

## 9. FileReader 与 FileWriter

### 9.1 FileReader

文件字符输入流，按**字符**读取。继承关系：`FileReader` → `InputStreamReader` → `Reader`。

| 方法 | 说明 |
| --- | --- |
| `new FileReader(File/String)` | 构造器 |
| `int read()` | 每次读取单个字符，返回该字符（int 形式）；到文件末尾返回 -1 |
| `int read(char[] buf)` | 批量读取多个字符到数组，返回实际读取的字符数；到文件末尾返回 -1 |

相关 API：`new String(char[])`、`new String(char[], off, len)` 把 `char[]` 转成 `String`。

```java
FileReader fr = new FileReader("e:\\story.txt");
char[] buf = new char[8];
int readLen;
while ((readLen = fr.read(buf)) != -1) {
    System.out.print(new String(buf, 0, readLen));
}
fr.close();
```

与 `FileInputStream` 不同，字符流按字符读取，**中文不会被拆开**（前提是编码与文件一致，见第 15 节）。

示例代码：`reader_/FileReader_.java`

### 9.2 FileWriter

文件字符输出流。继承关系：`FileWriter` → `OutputStreamWriter` → `Writer`。

| 方法 | 说明 |
| --- | --- |
| `new FileWriter(File/String)` | **覆盖**模式，相当于流的指针在首端 |
| `new FileWriter(File/String, true)` | **追加**模式，相当于流的指针在尾端 |
| `write(int)` | 写入单个字符 |
| `write(char[])` | 写入指定数组 |
| `write(char[], off, len)` | 写入数组的指定部分 |
| `write(String)` | 写入整个字符串 |
| `write(String, off, len)` | 写入字符串的指定部分 |

相关 API：`String` 类的 `toCharArray()` 把字符串转成 `char[]`。

```java
FileWriter fw = new FileWriter("e:\\note.txt"); // 默认覆盖
fw.write('H');
fw.write(new char[]{'a', 'b', 'c'});
fw.write("韩顺平教育".toCharArray(), 0, 3);    // 韩顺平
fw.write(" 你好北京~");
fw.write("上海天津", 0, 2);                    // 上海
fw.close(); // 必须 close 或 flush，否则文件里什么都没有
// 文件内容：Habc韩顺平 你好北京~上海
```

### 9.3 为什么 FileWriter 必须 close 或 flush

1. **结论**：`FileWriter` 使用后，**必须要 `close()` 或 `flush()`**，否则数据写不到文件中。
2. **原理**：`FileWriter` 继承自 `OutputStreamWriter`，内部通过 `StreamEncoder` 把字符编码成字节，编码后的字节先放在内部的**字节缓冲区**中。只有缓冲区满了，或者调用了 `flush()` / `close()`，才会执行底层的 `writeBytes()` 方法，真正调用 `out.write(...)` 把字节写入文件（源码注释中老师贴出了 `writeBytes()` 的实现）。
3. `close()` 等价于 `flush()` + 关闭流。
4. `flush()` 后流还能继续使用；`close()` 后流不能再用。

| 对比 | `FileOutputStream` | `FileWriter` |
| --- | --- | --- |
| 单位 | 字节 | 字符 |
| 内部缓冲 | 无 | 有（编码器的字节缓冲区） |
| 不 close/flush | 数据已写入 | 数据**丢失**（未写入文件） |

示例代码：`writer_/FileWriter_.java`

---

## 10. 节点流与处理流、修饰器模式

### 10.1 概念

1. **节点流**：可以从一个**特定的数据源**读写数据，如 `FileReader`、`FileWriter`。它是底层流/低级流，直接跟数据源相接。
2. **处理流**（也叫**包装流**）：是"连接"在已存在的流（节点流或处理流）之上，为程序提供更为强大的读写功能，如 `BufferedReader`、`BufferedWriter`。

### 10.2 常见流的角色

| 分类 | 字节输入流 | 字节输出流 | 字符输入流 | 字符输出流 | 角色 |
| --- | --- | --- | --- | --- | --- |
| 抽象基类 | `InputStream` | `OutputStream` | `Reader` | `Writer` | |
| 访问文件 | `FileInputStream` | `FileOutputStream` | `FileReader` | `FileWriter` | 节点流 |
| 访问数组 | `ByteArrayInputStream` | `ByteArrayOutputStream` | `CharArrayReader` | `CharArrayWriter` | 节点流 |
| 访问管道 | `PipedInputStream` | `PipedOutputStream` | `PipedReader` | `PipedWriter` | 节点流 |
| 访问字符串 | | | `StringReader` | `StringWriter` | 节点流 |
| 缓冲流 | `BufferedInputStream` | `BufferedOutputStream` | `BufferedReader` | `BufferedWriter` | 处理流 |
| 转换流 | | | `InputStreamReader` | `OutputStreamWriter` | 处理流 |
| 对象流 | `ObjectInputStream` | `ObjectOutputStream` | | | 处理流 |
| 打印流 | | `PrintStream` | | `PrintWriter` | 处理流 |

### 10.3 节点流和处理流的区别与联系

1. 节点流是底层流/低级流，直接跟数据源相接。
2. 处理流包装节点流，既可以**消除不同节点流的实现差异**，也可以提供**更方便的方法**来完成输入输出。
3. 处理流对节点流进行包装，使用了**修饰器设计模式**，不会直接与数据源相连。

处理流的功能主要体现在：

- **性能的提高**：主要以增加缓冲的方式来提高输入输出的效率。
- **操作的便捷**：提供了一系列便捷的方法来一次输入输出大批量的数据，使用更加灵活方便（如 `readLine()`）。

### 10.4 BufferedReader 为什么能包装任意 Reader

看源码：`BufferedReader` 继承 `Reader`，内部有一个属性 `private Reader in;`，构造器接收 `Reader`：

```java
public class BufferedReader extends Reader {
    private Reader in;
    public BufferedReader(Reader in) { ... }
}
```

所以只要是 `Reader` 的子类（`FileReader`、`CharArrayReader`、`InputStreamReader`……）都可以传进去。`BufferedWriter` 同理，内部有 `private Writer out;`。

### 10.5 修饰器模式模拟（根包 `com.hspedu`）

老师用 5 个类模拟了处理流的设计思想：

| 类 | 角色 | 说明 |
| --- | --- | --- |
| `Reader_` | 抽象父类 | 定义 `readFile()`、`readString()` 方法（空实现） |
| `FileReader_` | 节点流 | 重写 `readFile()`：对文件进行读取 |
| `StringReader_` | 节点流 | 重写 `readString()`：读取字符串 |
| `BufferedReader_` | 处理流 | 继承 `Reader_`，**属性是 `Reader_` 类型**，构造器接收任意 `Reader_` 子类对象，在其基础上扩展 `readFiles(int num)`、`readStrings(int num)` 批量读取 |
| `Test_` | 测试 | 用同一个 `BufferedReader_` 包装不同的节点流 |

```java
public class BufferedReader_ extends Reader_ {
    private Reader_ reader_;                 // 属性是 Reader_ 类型
    public BufferedReader_(Reader_ reader_) { this.reader_ = reader_; }

    public void readFiles(int num) {         // 扩展功能：多次读取文件
        for (int i = 0; i < num; i++) reader_.readFile();
    }
    public void readStrings(int num) {       // 扩展功能：批量读取字符串
        for (int i = 0; i < num; i++) reader_.readString();
    }
}

// 使用
new BufferedReader_(new FileReader_()).readFiles(10);    // 输出 10 次 "对文件进行读取..."
new BufferedReader_(new StringReader_()).readStrings(5); // 输出 5 次 "读取字符串.."
```

要点：

1. 处理流**持有**一个父类类型的引用，调用的是被包装对象的方法，功能由传入的节点流决定（**动态绑定**）。
2. 处理流在此基础上**增强功能**（批量、缓冲等），而节点流本身不需要改动。
3. 注释中还提到一种做法：在 `Reader_` 中定义抽象方法 `read()` 统一管理，调用时利用动态绑定机制绑定到对应的实现子类。

示例代码：`com/hspedu/Reader_.java`、`FileReader_.java`、`StringReader_.java`、`BufferedReader_.java`、`Test_.java`

---

## 11. BufferedReader 与 BufferedWriter

### 11.1 BufferedReader

属于**字符流**、**处理流**，按字符读取，带缓冲。

```java
BufferedReader br = new BufferedReader(new FileReader("e:\\a.java"));
String line;
while ((line = br.readLine()) != null) { // 按行读取，效率高
    System.out.println(line);
}
br.close(); // 只需关闭外层流
```

细节：

1. `readLine()` **按行读取**，返回读到的这一行内容（**不包含换行符**）；返回 **`null`** 时表示文件读取完毕（注意不是 -1）。
2. **关闭时只需要关闭外层的 `BufferedReader`**，底层会自动关闭节点流。源码：

```java
public void close() throws IOException {
    synchronized (lock) {
        if (in == null) return;
        try {
            in.close();   // in 就是传入的 new FileReader(filePath)，在这里被关闭
        } finally {
            in = null;
            cb = null;
        }
    }
}
```

示例代码：`reader_/BufferedReader_.java`

### 11.2 BufferedWriter

```java
// new FileWriter(filePath, true) 追加；new FileWriter(filePath) 覆盖
BufferedWriter bw = new BufferedWriter(new FileWriter("e:\\ok.txt"));
bw.write("hello, 韩顺平教育!");
bw.newLine();   // 插入一个和系统相关的换行
bw.write("hello2, 韩顺平教育!");
bw.newLine();
bw.close();     // 关闭外层流即可，传入的 FileWriter 会在底层关闭
```

细节：

1. 覆盖还是追加，由**内部节点流**决定：`BufferedWriter` 本身没有 `append` 参数，要写成 `new BufferedWriter(new FileWriter(path, true))`。
2. `newLine()` 插入一个与系统相关的换行符（Windows 为 `\r\n`，Linux/macOS 为 `\n`）。
3. 有缓冲区，**必须 `close()` 或 `flush()`** 才能保证数据写入。

示例代码：`writer_/BufferedWriter_.java`

### 11.3 用 BufferedReader + BufferedWriter 拷贝文本文件

```java
br = new BufferedReader(new FileReader(srcFilePath));
bw = new BufferedWriter(new FileWriter(destFilePath));
while ((line = br.readLine()) != null) {
    bw.write(line);   // readLine 读取一行内容，但是没有换行
    bw.newLine();     // 所以要手动插入换行
}
```

### 11.4 字符流不能拷贝二进制文件

`BufferedReader`/`BufferedWriter` 是**按字符**操作的，**不要去操作二进制文件**（声音、视频、doc、pdf 等），可能造成文件损坏。
原因：字符流读取时会按某种编码把字节**解码成字符**，二进制数据中有大量字节序列不是合法的字符编码，解码时被替换成替换字符，写回时再编码，得到的字节与原文件不同，文件就损坏了。

示例代码：`writer_/BufferedCopy_.java`

---

## 12. BufferedInputStream 与 BufferedOutputStream

### 概念

| 类 | 说明 |
| --- | --- |
| `BufferedInputStream` | 字节处理流，创建时会创建一个内部缓冲区数组，继承 `FilterInputStream` |
| `BufferedOutputStream` | 字节处理流，实现缓冲的输出流，可以将多个字节写入底层输出流中，而不必对每次字节写入都调用底层系统 |

构造器接收 `InputStream` / `OutputStream`，因为 `FileInputStream` 是 `InputStream` 的子类，所以可以直接传入。

```java
BufferedInputStream bis = new BufferedInputStream(new FileInputStream("e:\\Koala.jpg"));
BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream("e:\\hsp.jpg"));
byte[] buff = new byte[1024];
int readLen;
while ((readLen = bis.read(buff)) != -1) {
    bos.write(buff, 0, readLen);
}
bis.close();  // 关闭外层处理流即可，底层会关闭节点流
bos.close();  // close 时会先 flush
```

### 思考：字节流可以操作文本文件吗？

**可以**。字节流原样搬运字节，不做编解码，所以文本、图片、视频都能正确拷贝（`BufferedCopy02` 拷贝了 `.java`、`.jpg`、`.avi`）。只是**在程序里显示/处理中文时**，按字节拆开会乱码，所以处理文本内容时推荐字符流。

| 对比 | 字节流 | 字符流 |
| --- | --- | --- |
| 拷贝文本文件 | 可以 | 可以 |
| 拷贝二进制文件 | 可以 | **不可以**（可能损坏） |
| 读取并显示中文 | 可能乱码 | 方便（编码一致时） |

示例代码：`outputstream_/BufferedCopy02.java`

---

## 13. 对象流：序列化与反序列化

### 13.1 需求引出

1. 将 `int num = 100` 这个 int 数据保存到文件中，注意不是 `100` 这个数字字符串，而是 **int 100**，并且能够从文件中直接恢复 int 100。
2. 将 `Dog dog = new Dog("小黄", 3)` 这个 dog 对象保存到文件中，并且能够从文件恢复。

上面的要求，就是能够将**基本数据类型或者对象**进行序列化和反序列化操作。

### 13.2 概念

1. **序列化**：在保存数据时，保存数据的**值和数据类型**。
2. **反序列化**：在恢复数据时，恢复数据的**值和数据类型**。
3. 需要让某个对象支持序列化机制，必须让其类是可序列化的，即实现以下两个接口之一：
   - `Serializable`：这是一个**标记接口**，没有任何方法（推荐）；
   - `Externalizable`：该接口有方法需要实现（`writeExternal`、`readExternal`），因此一般使用 `Serializable`。

### 13.3 ObjectOutputStream / ObjectInputStream

| 类 | 功能 | 常用方法 |
| --- | --- | --- |
| `ObjectOutputStream` | 提供序列化功能 | `writeInt`、`writeBoolean`、`writeChar`、`writeDouble`、`writeUTF`（字符串）、`writeObject` |
| `ObjectInputStream` | 提供反序列化功能 | `readInt`、`readBoolean`、`readChar`、`readDouble`、`readUTF`、`readObject` |

二者都是处理流，构造器分别接收 `OutputStream` / `InputStream`。

**序列化**：

```java
// 序列化后，保存的文件格式不是纯文本，而是按照它的格式来保存
ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("e:\\data.dat"));
oos.writeInt(100);
oos.writeBoolean(true);
oos.writeChar('a');
oos.writeDouble(9.5);
oos.writeUTF("韩顺平教育");
oos.writeObject(new Dog("旺财", 10, "日本", "白色"));
oos.close();
```

**反序列化**：

```java
ObjectInputStream ois = new ObjectInputStream(new FileInputStream("e:\\data.dat"));
// 读取（反序列化）的顺序需要和保存（序列化）的顺序一致，否则会出现异常
System.out.println(ois.readInt());
System.out.println(ois.readBoolean());
System.out.println(ois.readChar());
System.out.println(ois.readDouble());
System.out.println(ois.readUTF());

Object dog = ois.readObject();  // 编译类型 Object，运行类型 Dog
System.out.println("运行类型=" + dog.getClass()); // class com.hspedu.outputstream_.Dog
System.out.println("dog信息=" + dog);

Dog dog2 = (Dog) dog;           // 要调用 Dog 的方法需要向下转型
System.out.println(dog2.getName()); // 旺财
ois.close(); // 关闭外层流即可，底层会关闭 FileInputStream
```

`Dog` 类的定义：

```java
public class Dog implements Serializable {
    private String name;
    private int age;
    private static String nation;       // static 不会被序列化
    private transient String color;     // transient 不会被序列化
    private Master master = new Master(); // Master 也必须实现 Serializable
    private static final long serialVersionUID = 1L;
    ...
}
```

反序列化后（单独运行 `ObjectInputStream_`）输出的 dog 中：`color` 为 `null`（transient 未保存），`nation` 为 `null`（static 属于类，不随对象保存，新的 JVM 中没有赋值）。

### 13.4 序列化注意事项和细节（重点）

1. **读写顺序要一致**：反序列化读取的顺序必须与序列化写入的顺序相同，否则会抛异常。
2. 要求序列化或反序列化的对象，其类需要**实现 `Serializable`**，否则抛 `NotSerializableException`。
3. 序列化的类中建议添加 **`serialVersionUID`**（序列化的版本号），以提高版本的兼容性。不写时 JVM 会根据类的结构自动计算一个；类修改后（如加了属性）自动计算值会变化，反序列化旧数据就会抛 `InvalidClassException`。显式写上固定值后，类加属性也能兼容旧数据。
4. 序列化对象时，默认将里面**所有属性**都进行序列化，**但除了 `static` 或 `transient` 修饰的成员**。
5. 序列化对象时，要求里面**属性的类型也需要实现序列化接口**（如 `Dog` 里的 `Master`）。`String`、包装类等已经实现了 `Serializable`。
6. 序列化具备**可继承性**：如果某类已经实现了序列化，则它的所有子类也已经默认实现了序列化。
7. 反序列化后，若要调用对象的特有方法，需要**向下转型**，并且需要把该类的定义放到**可以引用的位置**（`ObjectInputStream_` 通过 `import com.hspedu.outputstream_.Dog` 引入）。反序列化时依据的是类的**全类名**，不同包下的同名类是不同的类，否则会出现 `ClassNotFoundException` 或 `ClassCastException`。
8. `readObject()` 声明抛出 `ClassNotFoundException`，需要处理。
9. 关于基本类型：老师在注释中写的 `int -> Integer (实现了 Serializable)`，意思是基本类型对应的包装类都实现了 `Serializable`，所以基本类型数据可以被序列化；`writeInt` 等方法本身是直接以二进制形式写入基本类型数据。

示例代码：`outputstream_/ObjectOutStream_.java`、`outputstream_/Dog.java`、`outputstream_/Master.java`、`inputstream_/ObjectInputStream_.java`

---

## 14. 标准输入输出流

| | 声明 | 编译类型 | 运行类型 | 默认设备 |
| --- | --- | --- | --- | --- |
| `System.in` 标准输入 | `public final static InputStream in` | `InputStream` | `BufferedInputStream` | 键盘 |
| `System.out` 标准输出 | `public final static PrintStream out` | `PrintStream` | `PrintStream` | 显示器 |

```java
System.out.println(System.in.getClass());  // class java.io.BufferedInputStream
System.out.println(System.out.getClass()); // class java.io.PrintStream

Scanner scanner = new Scanner(System.in);  // 从标准输入（键盘）读取
String next = scanner.next();
```

细节：

1. `System.in` 是字节流，所以 `Scanner(System.in)` 本质上是从键盘这个字节输入流中读取数据。
2. `System.out.println(...)` 就是调用 `PrintStream` 对象的 `println` 方法向显示器输出。
3. 面试题：`System.in` 的编译类型和运行类型分别是什么？答：编译类型 `InputStream`，运行类型 `BufferedInputStream`。

示例代码：`standard/InputAndOutput.java`

---

## 15. 乱码问题与转换流

### 15.1 乱码问题

```java
// 默认情况下，读取文件按 utf-8 编码（IDEA 运行时默认 UTF-8）
BufferedReader br = new BufferedReader(new FileReader("e:\\a.txt"));
System.out.println("读取到的内容: " + br.readLine());
```

如果 `a.txt` 是用 **GBK**（Windows 记事本 ANSI）保存的，而程序按 UTF-8 解码，中文就会乱码。
`FileReader` 本身（在 JDK 8 中）**无法指定编码**，它使用平台默认编码。解决办法：用**转换流**，先以字节流读入，再按**指定编码**转成字符流。

> 补充：JDK 11 起 `FileReader`/`FileWriter` 增加了带 `Charset` 参数的构造器；JDK 18 起默认编码统一为 UTF-8。本课程使用转换流的方式解决。

### 15.2 转换流介绍

| 类 | 继承 | 作用 | 构造器 |
| --- | --- | --- | --- |
| `InputStreamReader` | `Reader` 的子类 | 把 `InputStream`（字节流）**包装/转换成** `Reader`（字符流） | `InputStreamReader(InputStream in, String charsetName)` |
| `OutputStreamWriter` | `Writer` 的子类 | 把 `OutputStream`（字节流）**包装成** `Writer`（字符流） | `OutputStreamWriter(OutputStream out, String charsetName)` |

要点：

1. 当处理纯文本数据时，如果使用字符流效率更高，并且可以有效解决中文问题，所以建议将字节流转换成字符流。
2. 可以在使用时**指定编码格式**（比如 `utf-8`、`gbk`、`gb2312`、`ISO8859-1` 等）。
3. 编码名不区分大小写，`utf-8`、`utf8`、`UTF-8` 都可以。

### 15.3 InputStreamReader：按指定编码读取

```java
// 1. 把 FileInputStream 转成 InputStreamReader，指定编码 gbk
// 2. 把 InputStreamReader 传入 BufferedReader
BufferedReader br = new BufferedReader(
        new InputStreamReader(new FileInputStream("e:\\a.txt"), "gbk"));
String s = br.readLine();
br.close(); // 关闭最外层流
```

包装链：`FileInputStream`（字节，节点流）→ `InputStreamReader`（字节转字符，指定编码）→ `BufferedReader`（缓冲，按行读）。

示例代码：`transformation/InputStreamReader_.java`、`transformation/CodeQuestion.java`

### 15.4 OutputStreamWriter：按指定编码写入

```java
OutputStreamWriter osw = new OutputStreamWriter(new FileOutputStream("e:\\hsp.txt"), "utf-8");
osw.write("hi, 韩顺平教育");
osw.close(); // 同样有缓冲，必须 close/flush
```

把 `charSet` 改成 `"gbk"`，生成的文件就是 GBK 编码（用记事本打开可看到编码为 ANSI）。

示例代码：`transformation/OutputStreamWriter_.java`

---

## 16. 打印流 PrintStream 与 PrintWriter

### 概念

打印流**只有输出流，没有输入流**。

| 类 | 类型 | 父类 |
| --- | --- | --- |
| `PrintStream` | 字节打印流 | `FilterOutputStream` → `OutputStream` |
| `PrintWriter` | 字符打印流 | `Writer` |

### PrintStream

```java
PrintStream out = System.out;  // 默认情况下，输出位置是标准输出，即显示器
out.print("john, hello");
out.write("韩顺平,你好".getBytes()); // print 底层用的就是 write，所以可以直接调用 write
out.close();

// 修改打印流输出的位置/设备
System.setOut(new PrintStream("e:\\f1.txt"));
System.out.println("hello, 韩顺平教育~"); // 输出到 e:\f1.txt，而不是控制台
```

细节：

1. `print(String s)` 源码：`if (s == null) s = "null"; write(s);` —— 所以 `print(null 字符串)` 会打印 `"null"`，且底层调用 `write`。
2. `System.setOut(PrintStream out)` 可以**修改标准输出的位置**。源码中先 `checkIO()`，再调用 `native` 方法 `setOut0(out)` 修改 `out`。这也是为什么 `System.out` 是 `final` 却能被修改：修改是在 native 层完成的。
3. 同理，`System.setIn(...)` 可以修改标准输入。

示例代码：`printstream/PrintStream_.java`

### PrintWriter

```java
// PrintWriter printWriter = new PrintWriter(System.out); // 输出到显示器
PrintWriter pw = new PrintWriter(new FileWriter("e:\\f2.txt"));
pw.print("hi, 北京你好~~~~");
pw.close(); // flush + 关闭流，才会将数据写入到文件
```

细节：`PrintWriter` 是字符流，有缓冲，**必须 `close()` 或 `flush()`** 才会写入文件。

示例代码：`transformation/PrintWriter_.java`

---

## 17. Properties 配置文件

### 17.1 需求与传统方式

`src/mysql.properties` 内容：

```properties
ip=192.168.100.100
user=root
pwd=12345
```

传统方式（`Properties01`）：用 `BufferedReader` 逐行读取，`line.split("=")` 拆分，再判断 key 是否为 `"ip"`。
缺点：获取某个值、修改某个值都要自己写循环和字符串处理，**很不方便**。

### 17.2 Properties 类介绍

1. 专门用于**读写配置文件的集合类**，父类是 `Hashtable`（所以 key、value 都**不能为 `null`**，线程安全）。
2. 配置文件的格式：

```properties
键=值
键=值
```

3. 注意：键值对**不需要有空格**，值**不需要用引号**括起来，默认类型是 `String`。
4. `#` 开头的行是注释。

### 17.3 常用方法

| 方法 | 作用 |
| --- | --- |
| `load(InputStream/Reader)` | 加载配置文件的键值对到 `Properties` 对象 |
| `list(PrintStream/PrintWriter)` | 将数据显示到指定设备，如 `list(System.out)` |
| `getProperty(key)` | 根据键获取值（返回 `String`；不存在返回 `null`） |
| `setProperty(key, value)` | 设置键值对到 `Properties` 对象：key 不存在就是**创建**，存在就是**修改** |
| `store(OutputStream/Writer, String comments)` | 将 `Properties` 中的键值对存储到配置文件；在 IDEA 中保存时，如果含有中文，会存储为 **unicode 码** |

### 17.4 读取

```java
Properties properties = new Properties();
properties.load(new FileReader("src\\mysql.properties")); // 加载
properties.list(System.out);                              // 显示所有 k-v
String user = properties.getProperty("user");             // root
String pwd = properties.getProperty("pwd");               // 12345
```

`list(System.out)` 输出形如：

```
-- listing properties --
user=root
pwd=12345
ip=192.168.100.100
```

（`Properties` 底层是哈希表，**顺序不保证**与文件一致。）

示例代码：`properties_/Properties01.java`、`properties_/Properties02.java`

### 17.5 创建与修改

```java
Properties properties = new Properties();
properties.setProperty("charset", "utf8");
properties.setProperty("user", "汤姆");   // 保存时是中文的 unicode 码值
properties.setProperty("pwd", "888888");
properties.store(new FileOutputStream("src\\mysql2.properties"), null); // 第二个参数是注释
```

生成的 `src/mysql2.properties`：

```properties
#Mon Mar 22 18:05:09 CST 2021
user=\u6C64\u59C6
pwd=888888
charset=utf8
```

细节：

1. 第一行 `#...` 是 `store` 自动写入的时间戳注释；第二个参数 `comments` 不为 `null` 时会额外写入一行注释。
2. `user=\u6C64\u59C6` 就是"汤姆"的 unicode 转义。原因：`store(OutputStream, ...)` 按 ISO 8859-1 写出，非 ASCII 字符会被转成 `\uXXXX`。如果用 `store(Writer, ...)`（如传入 `FileWriter`），则会直接写入中文字符。
3. `setProperty` 底层调用 `Hashtable` 的 `put`：先算 `hash` 定位到桶，遍历链表，**key 已存在就替换 value 并返回旧值**，否则 `addEntry` 新增；`value` 为 `null` 时抛 `NullPointerException`。
4. `get(key)` 返回 `Object`，`getProperty(key)` 返回 `String`。作业 3 中用了 `properties.get("name") + ""` 转成字符串，用 `getProperty` 更直接。

示例代码：`properties_/Properties03.java`

---

## 18. 本章作业

### 作业 1：创建目录和文件并写入内容（`homework/Homework01.java`）

**要求**：

1. 判断 e 盘下是否有文件夹 `mytemp`，如果没有就创建 `mytemp`；
2. 在 `e:\mytemp` 目录下创建文件 `hello.txt`；
3. 如果 `hello.txt` 已经存在，提示该文件已经存在，就不要再重复创建了；
4. 在 `hello.txt` 文件中写入 `hello,world~`。

**实现思路**：

- `new File("e:\\mytemp")`，`!exists()` 时调用 `mkdirs()` 创建目录；
- `new File(directoryPath + "\\hello.txt")`，`!exists()` 时 `createNewFile()`，成功后用 `new BufferedWriter(new FileWriter(file))` 写入内容并 `close()`；
- 已存在则打印"已经存在，不再重复创建"。

### 作业 2：给文件每行加行号（`homework/Homework02.java`）

**要求**：使用 `BufferedReader` 读取一个文本文件，为每行加上行号，再连同内容一并输出到屏幕上。

**实现思路**：

```java
br = new BufferedReader(new FileReader(filePath));
int lineNum = 0;
while ((line = br.readLine()) != null) {
    System.out.println(++lineNum + line);
}
```

在 `finally` 中关闭 `br`。
**扩展**：如果文件是 GBK 编码而程序按 UTF-8 读取，会乱码，可改为 `new BufferedReader(new InputStreamReader(new FileInputStream(filePath), "gbk"))`。

### 作业 3：Properties + 序列化（`homework/Homework03.java`）

**要求**：

1. 编写 `dog.properties`：`name=tom`、`age=5`、`color=red`；
2. 编写 `Dog` 类（`name`、`age`、`color`），创建一个 dog 对象，读取 `dog.properties`，用相应的内容完成属性初始化，并输出；
3. 将创建的 `Dog` 对象序列化到文件 `e:\dog.dat`；
4. 再编写一个方法反序列化 dog。

**实现思路**：

1. `properties.load(new FileReader("src\\dog.properties"))`；
2. `String name = properties.get("name") + ""`（Object → String），`int age = Integer.parseInt(properties.get("age") + "")`（Object → int）；
3. `Dog` 类实现 `Serializable`，`new ObjectOutputStream(new FileOutputStream("e:\\dog.dat")).writeObject(dog)`；
4. `@Test` 方法中 `(Dog) new ObjectInputStream(new FileInputStream("e:\\dog.dat")).readObject()` 并输出，最后关闭流。

---

## 面试重点

> 本节按主题汇总 IO 流相关的常见 Java 面试题，范围不局限于本章源码，也补充了 NIO、零拷贝、序列化安全等面试中常考但课程没有展开的内容。【高频】表示几乎必问，【中频】表示经常出现或作为追问。

### 一、IO 体系与基本概念

### Q1：Java 中的 IO 流怎么分类？【高频】

从三个角度分（详见上文第 5 节）：

| 分类标准 | 类别 |
| --- | --- |
| 数据单位 | 字节流（`InputStream`/`OutputStream`）、字符流（`Reader`/`Writer`） |
| 流向 | 输入流、输出流（站在**程序/内存**的角度） |
| 角色 | 节点流（直接连数据源，如 `FileInputStream`）、处理流/包装流（包装已有的流，如 `BufferedReader`） |

记忆要点：4 个抽象基类派生出 40 多个类，子类名以父类名为后缀，看后缀就能判断类型。

### Q2：字节流和字符流有什么区别？怎么选？【高频】

| 对比 | 字节流 | 字符流 |
| --- | --- | --- |
| 处理单位 | 字节（8 bit） | 字符（Java 中 `char` 为 16 bit 的 UTF-16 码元） |
| 基类 | `InputStream` / `OutputStream` | `Reader` / `Writer` |
| 编解码 | 不做编解码，原样搬运 | 读时按字符集解码、写时编码 |
| 缓冲 | `FileOutputStream` 自身无缓冲，`write` 直接调底层 | `Writer` 内部有编码缓冲，不 `flush`/`close` 数据可能丢失（详见上文第 9.3 节） |
| 适用 | 图片、音视频、压缩包等**任意文件**；网络传输 | 纯文本，尤其含中文的文本处理 |

选择原则：**需要按字符理解内容（逐行读、处理中文）用字符流；只是复制/传输或处理二进制，用字节流**。字符流拷贝二进制文件会损坏（详见上文第 11.4 节）。

### Q3：既然一切数据都是字节，为什么还要有字符流？【中频】

1. 文本是"字节 + 字符集"共同决定的。同一个汉字在 UTF-8 下通常占 3 字节，在 GBK 下占 2 字节；用字节流读取后要自己按正确的边界和编码去拼装，否则会把一个字符拆开导致乱码（详见上文第 6 节"中文乱码原因"）。
2. 字符流在内部（`StreamDecoder`/`StreamEncoder`）完成字节与字符的转换，并处理多字节字符跨缓冲区边界的问题，开发者直接面对"字符"即可。
3. 字符流还提供 `readLine()`、`newLine()` 等面向文本的便捷方法。

一句话：**字符流 = 字节流 + 编码表**，本质上是对字节流的一层封装（`InputStreamReader` 正是这样实现的）。

### Q4：节点流和处理流的区别？【中频】

- 节点流直接与数据源（文件、数组、管道、字符串）相连，是"低级流"。
- 处理流不直接连数据源，而是**包装**一个已有的流，增加缓冲、按行读、编码转换、对象序列化等功能。
- 处理流可以层层嵌套：`new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))`。
- 详见上文第 10 节。

### Q5：IO 中用到了哪些设计模式？装饰器和代理、适配器有什么区别？【高频】

1. **装饰器模式（Decorator）**：`FilterInputStream`/`FilterOutputStream` 及其子类 `BufferedInputStream`、`DataInputStream`，以及 `BufferedReader` 等。它们与被装饰对象继承同一个父类，内部持有一个父类类型的引用，在不修改原类的前提下**动态增强功能**，并且可以任意叠加（详见上文第 10.4、10.5 节）。
2. **适配器模式（Adapter）**：`InputStreamReader`/`OutputStreamWriter`。它们把**字节流接口适配成字符流接口**（实现的是 `Reader`，持有的却是 `InputStream`），解决的是"接口不兼容"问题。
3. 其他：`InputStream` 的 `read(byte[], int, int)` 基于抽象的 `read()` 实现，有模板方法的味道。

| 模式 | 目的 | 接口关系 | IO 中的例子 |
| --- | --- | --- | --- |
| 装饰器 | 增强功能，可多层叠加 | 装饰者与被装饰者**接口相同** | `BufferedInputStream(InputStream)` |
| 适配器 | 转换接口，让不兼容的类能协作 | 适配器与被适配者**接口不同** | `InputStreamReader(InputStream)` → `Reader` |
| 代理 | 控制对目标的访问（权限、延迟加载、远程调用、AOP 增强） | 代理与目标接口相同，但通常由代理决定是否、何时调用目标，客户端一般感知不到目标 | IO 中没有典型例子；Spring AOP、RPC 客户端 |

装饰器和代理结构很像，区别主要在**意图**：装饰器由调用方主动层层包装来"加功能"；代理侧重"控制访问"，被代理对象通常由代理自己管理。

### Q6：缓冲流为什么能提高效率？【高频】

1. 每次对 `FileInputStream` 调用 `read()` 都可能触发一次系统调用（用户态与内核态切换），开销大。
2. `BufferedInputStream`/`BufferedReader` 内部维护一个数组（默认大小 **8192**：`BufferedInputStream` 为 8192 字节，`BufferedReader` 为 8192 个 `char`），一次从底层读满缓冲区，之后的 `read()` 直接从内存数组取，**大幅减少系统调用次数**。
3. `BufferedOutputStream`/`BufferedWriter` 同理：先写到内存缓冲区，满了或 `flush()`/`close()` 时再一次性写出。
4. 注意：如果自己已经用较大的 `byte[]` 批量读写，缓冲流带来的提升就不明显了；缓冲流的价值主要体现在大量小粒度读写（单字节、按行）的场景。

### Q7：`flush()` 和 `close()` 有什么区别？不调用会怎样？【高频】

- `flush()`：把缓冲区中的数据强制写出到下一层（最终到操作系统），**流仍可继续使用**。
- `close()`：先 `flush()`，再释放底层资源（文件句柄、socket），之后**不能再使用**，再写会抛 `IOException`。
- 不调用的后果：带缓冲的输出流（`BufferedWriter`、`FileWriter`、`BufferedOutputStream`、`PrintWriter` 等）数据可能还留在内存里，程序结束时**数据丢失**；同时文件句柄不释放，可能导致"Too many open files"或文件被占用无法删除。
- 补充：`flush()` 只保证数据交给了操作系统（页缓存），不保证落盘；需要强制落盘可用 `FileOutputStream.getFD().sync()` 或 `FileChannel.force(true)`。

### Q8：关闭流的顺序是什么？推荐怎么写？【高频】

1. 包装流只需**关闭最外层**，它的 `close()` 会调用被包装流的 `close()`（详见上文第 11.1 节源码）。
2. 如果手动关闭多个独立的流，一般是**先打开的后关闭**（如拷贝时先关输出流再关输入流，或各自在 `finally` 中关闭并判空）。
3. **推荐 try-with-resources（JDK 7+）**：凡是实现了 `AutoCloseable` 的资源都可以放进去，结束时自动关闭，**按声明的逆序关闭**；即使 `try` 块和 `close()` 都抛异常，`close()` 的异常也会作为**被抑制异常**（`Throwable.getSuppressed()`）附加，不会覆盖主异常。

```java
try (FileInputStream fis = new FileInputStream("a.jpg");
     FileOutputStream fos = new FileOutputStream("b.jpg")) {
    byte[] buf = new byte[8192];
    int len;
    while ((len = fis.read(buf)) != -1) {
        fos.write(buf, 0, len);
    }
} catch (IOException e) {
    e.printStackTrace();
}   // 自动先关 fos，再关 fis
```

- JDK 9 起，可以直接在 `try (...)` 中引用外部已声明的 final 或 effectively final 变量：`try (fis; fos) { ... }`。
- 细节：`try (BufferedReader br = new BufferedReader(new FileReader(f)))` 中，如果外层构造器抛异常，内层 `FileReader` 不会被关闭；更严谨的写法是把每个流单独声明为资源。

### 二、序列化

### Q9：什么是序列化和反序列化？有什么用？【高频】

- **序列化**：把 Java 对象转换为字节序列（保存值和类型信息）；**反序列化**：把字节序列恢复为对象（详见上文第 13 节）。
- 用途：对象持久化到文件/数据库、网络传输（RPC）、进程间传递、缓存（如存入 Redis）、深拷贝。
- JDK 原生方式：类实现 `Serializable`，用 `ObjectOutputStream.writeObject()` / `ObjectInputStream.readObject()`。
- 细节：反序列化时**不会调用**该可序列化类自身的构造器，而是调用其**第一个不可序列化父类**的无参构造器（所以该父类必须有可访问的无参构造器）；不可序列化父类中的字段不会被保存，恢复后是该构造器初始化的值。

### Q10：`serialVersionUID` 有什么作用？不显式声明有什么风险？【高频】

1. 它是类的**序列化版本号**。反序列化时，JVM 比较字节流中记录的 UID 与本地类的 UID，不一致就抛 `InvalidClassException`。
2. 不显式声明时，JVM 会根据类名、接口、字段、方法等结构信息**自动计算**一个值，风险有两点：
   - 类稍作修改（加字段、加方法）计算结果就会变化，旧数据无法反序列化；
   - 计算结果对编译器实现敏感，不同编译器/环境编译的同一个类可能得到不同值。`Serializable` 的 Javadoc 因此**强烈建议显式声明**。
3. 显式声明为 `private static final long serialVersionUID = 1L;` 后，新增字段时旧数据仍可反序列化（新字段取默认值），删除字段时多余的数据被忽略。
4. 如果是**不兼容的修改**（如改字段类型），应主动修改 UID，让旧数据明确失败而不是产生错误数据。

### Q11：`transient` 和 `static` 字段会被序列化吗？如何自定义序列化？【高频】

- `transient` 修饰的字段**不参与默认序列化**，反序列化后为该类型默认值（`null`、`0`、`false`）。常用于密码等敏感字段或可以重新计算的字段。
- `static` 字段属于类而不属于对象，**不会被序列化**。在同一个 JVM 中反序列化后看到的 static 值是当前类中的值，并不是从文件中恢复的（详见上文第 13.3 节的 `nation` 例子）。
- 自定义序列化：在类中声明私有的 `writeObject(ObjectOutputStream)` / `readObject(ObjectInputStream)` 方法，JVM 会通过反射调用它们，可以手动写出 `transient` 字段（例如加密后写出）。`ArrayList` 的 `elementData` 就是 `transient` 的，再通过自己的 `writeObject` 只序列化实际存在的元素，避免浪费空间。
- 单例保护：反序列化会创建新对象从而破坏单例，可通过 `readResolve()` 返回已有实例；**枚举单例**由 JVM 保证反序列化时返回同一实例，天然安全。

### Q12：`Serializable` 和 `Externalizable` 有什么区别？【中频】

| 对比 | `Serializable` | `Externalizable` |
| --- | --- | --- |
| 接口 | 标记接口，无方法 | 继承 `Serializable`，必须实现 `writeExternal`、`readExternal` |
| 序列化内容 | JVM 自动处理所有非 `static`、非 `transient` 字段 | 完全由程序员决定写哪些数据，`transient` 对其无意义 |
| 构造器 | 不调用本类构造器 | 反序列化时先调用 **public 无参构造器**，再调用 `readExternal`，没有则抛异常 |
| 性能/体积 | 反射 + 元数据多，较慢、较大 | 手动控制，通常更快、更小 |
| 使用难度 | 简单 | 繁琐，类结构变化要手动维护 |

### Q13：JDK 原生序列化有什么问题？有哪些替代方案？【高频】

问题：

1. **安全风险**：`readObject()` 会根据字节流实例化任意可序列化类并执行其回调方法，攻击者构造恶意字节流（利用 "gadget chain"，著名案例是 2015 年的 Apache Commons Collections 反序列化漏洞）可导致**远程代码执行**。因此**永远不要反序列化不可信的数据**。JDK 9 引入了 `ObjectInputFilter`（JEP 290，后来也回移植到 JDK 8u121 等版本）用于白名单过滤，JDK 17 又增加了上下文相关的过滤器工厂（JEP 415）。
2. **不跨语言**：只能 Java 读写。
3. **性能差、体积大**：包含大量类元数据。
4. 版本兼容性需要靠 `serialVersionUID` 小心维护。

替代方案：

| 方案 | 特点 |
| --- | --- |
| JSON（Jackson、Gson、Fastjson） | 文本格式、可读性好、跨语言，最常用于 Web 接口；体积和性能一般 |
| Protobuf（Google） | 二进制、需要 `.proto` 定义 schema，体积小、速度快、跨语言、向后兼容好，gRPC 默认 |
| Hessian | 二进制、跨语言，Dubbo 早期默认 |
| Kryo | Java 专用，速度快，常用于 Spark、Flink 等内部 |
| Thrift、Avro | 跨语言 RPC/大数据场景 |

注意：JSON 库同样有过反序列化漏洞（如 Fastjson 的 autoType 问题），开启多态类型反序列化时要谨慎。

### Q14：如何用序列化实现深拷贝？【中频】

`Object.clone()` 默认是浅拷贝，引用类型字段只复制引用。把对象序列化到内存再反序列化出来，得到的对象图完全独立，即深拷贝：

```java
@SuppressWarnings("unchecked")
public static <T extends Serializable> T deepCopy(T obj) throws IOException, ClassNotFoundException {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
        oos.writeObject(obj);
    }
    try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
        return (T) ois.readObject();
    }
}
```

- 前提：对象图中所有类都实现 `Serializable`；`transient` 字段不会被拷贝。
- 缺点：性能较差。生产中也常用 JSON 序列化或手写拷贝构造器/拷贝方法来实现深拷贝。

### 三、NIO 与高性能 IO

### Q15：BIO、NIO、AIO 有什么区别？【高频】

| 对比 | BIO（Blocking IO） | NIO（Non-blocking IO / New IO） | AIO（Asynchronous IO，NIO.2） |
| --- | --- | --- | --- |
| 引入版本 | JDK 1.0（`java.io`、`java.net`） | JDK 1.4（`java.nio`） | JDK 7（`AsynchronousSocketChannel` 等） |
| 模型 | 同步阻塞 | 同步非阻塞 + IO 多路复用 | 异步非阻塞（回调或 `Future`） |
| 面向 | 流（Stream），单向 | 缓冲区（Buffer）+ 通道（Channel），通道双向 | 缓冲区 + 异步通道 |
| 线程模型 | 一个连接一个线程，`read`/`accept` 阻塞 | 一个线程通过 `Selector` 管理多个连接 | 操作系统完成 IO 后通知应用 |
| 适用场景 | 连接数少且固定，编程简单 | 连接数多、连接短或轻操作（聊天、网关），Netty 基于它 | 连接数多且操作重；但 Linux 上 JDK 的 AIO 底层仍基于 epoll 模拟，优势不明显，实际用得少 |

通俗理解：BIO 是在窗口一直等饭做好；NIO 是一个服务员轮询多个窗口，哪个好了就取哪个；AIO 是点完餐留下电话，做好了店家通知你。

### Q16：NIO 的三大核心组件是什么？【高频】

1. **Channel（通道）**：类似流，但**双向**可读可写，且可配合非阻塞模式。常见：`FileChannel`、`SocketChannel`、`ServerSocketChannel`、`DatagramChannel`。
2. **Buffer（缓冲区）**：数据读写都必须经过 Buffer。核心属性 `capacity`（容量）、`limit`（读/写上限）、`position`（当前位置）、`mark`。
   - 写模式切换到读模式要调用 `flip()`（`limit = position; position = 0`）；
   - `clear()` 重置为写模式（并不清除数据），`compact()` 保留未读数据，`rewind()` 重读；
   - `ByteBuffer.allocate()` 分配堆内缓冲区，`allocateDirect()` 分配堆外直接内存，减少一次 JVM 堆与内核之间的拷贝，但分配/回收成本更高。
3. **Selector（选择器）**：一个线程监听多个 Channel 的事件（`OP_ACCEPT`、`OP_CONNECT`、`OP_READ`、`OP_WRITE`），通过 `select()` 获取就绪的 `SelectionKey` 再处理，实现 IO 多路复用。Channel 必须先 `configureBlocking(false)` 才能注册到 Selector（`FileChannel` 不能设为非阻塞，因此不能注册）。Linux 上默认实现基于 epoll。

### Q17：`File` 类能读写文件内容吗？NIO.2 的 `Files`/`Path` 有什么优势？【中频】

- **`File` 不能读写文件内容**，它只是文件/目录路径的抽象，用于创建、删除、重命名、获取属性等（详见上文第 2~4 节）；读写内容要用 IO 流。
- `File` 的不足：很多方法失败时只返回 `false` 而不说明原因（如 `delete()`）、对符号链接和文件属性支持弱、目录遍历性能差。
- JDK 7 引入 NIO.2：`Path`（替代 `File`）、`Paths`/`Path.of()`（JDK 11+）、工具类 `Files`：

```java
Path p = Paths.get("data", "a.txt");                        // JDK 11+ 也可用 Path.of("data", "a.txt")
List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
String s = Files.readString(p);                               // JDK 11+
Files.write(p, "hello".getBytes(StandardCharsets.UTF_8));
Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
try (Stream<Path> stream = Files.walk(Paths.get("dir"))) {   // 递归遍历目录，需要关闭
    stream.filter(Files::isRegularFile).forEach(System.out::println);
}
```

- 优势：API 简洁、失败时抛出具体异常（如 `NoSuchFileException`、`DirectoryNotEmptyException`）、支持文件属性/符号链接/`WatchService` 目录监听。`File` 与 `Path` 可通过 `file.toPath()`、`path.toFile()` 互转。

### Q18：什么是零拷贝？Java 中如何使用？【中频】

传统"读文件再通过 socket 发送"（`read` + `write`）的过程：**4 次上下文切换、4 次数据拷贝**（磁盘→内核缓冲区 DMA、内核→用户缓冲区 CPU、用户→socket 缓冲区 CPU、socket 缓冲区→网卡 DMA）。零拷贝的目标是减少 CPU 拷贝和上下文切换：

| 方式 | 原理 | 效果 | Java 对应 |
| --- | --- | --- | --- |
| `mmap` + `write` | 把内核缓冲区映射到用户空间，省去内核→用户的拷贝 | 3 次拷贝、4 次切换 | `FileChannel.map()` 返回 `MappedByteBuffer`（RocketMQ 使用） |
| `sendfile` | 数据在内核中直接从文件缓冲区送到 socket，不经过用户空间 | 3 次拷贝、2 次切换；Linux 2.4+ 且网卡支持 SG-DMA 时，CPU 拷贝也可省去，只剩 2 次 DMA 拷贝 | `FileChannel.transferTo()/transferFrom()`（Linux 上底层使用 `sendfile`，Kafka 使用） |

"零拷贝"指的是没有 CPU 在内核和用户空间之间搬运数据，并不是完全没有拷贝。Netty 中的"零拷贝"还包括 `CompositeByteBuf`、`slice` 等在用户态避免内存复制的手段，含义更广。

### 四、编码、Properties 及其他

### Q19：乱码是怎么产生的？如何避免？【高频】

1. 根本原因：**编码和解码使用的字符集不一致**（详见上文第 15 节）。例如文件用 GBK 保存（汉字 2 字节），程序按 UTF-8 解码（汉字通常 3 字节）。
2. 其他常见原因：字节流按单字节读取或数组边界截断了多字节字符后再转成字符串（详见上文第 6 节）；`new String(bytes)`、`getBytes()` 不指定字符集，使用平台默认编码。
3. 避免方法：
   - 读写都**显式指定字符集**：`new InputStreamReader(in, StandardCharsets.UTF_8)`、`new String(bytes, StandardCharsets.UTF_8)`、`str.getBytes(StandardCharsets.UTF_8)`；
   - JDK 11+ 可用 `new FileReader(file, StandardCharsets.UTF_8)`；
   - 项目统一使用 UTF-8（源码文件、IDE、数据库、HTTP 头）。
4. 版本差异：JDK 18 之前默认字符集取决于操作系统（中文 Windows 通常是 GBK）；**JDK 18（JEP 400）起默认字符集统一为 UTF-8**。
5. 常识：ASCII 1 字节；GBK 汉字 2 字节；UTF-8 是变长编码（1~4 字节，常用汉字 3 字节）；Java 内部 `char` 使用 UTF-16。

### Q20：`Properties` 和 `Hashtable` 是什么关系？使用时要注意什么？【中频】

1. `Properties extends Hashtable<Object, Object>`，因此**线程安全**（方法用 `synchronized` 修饰），key 和 value **都不能为 `null`**（详见上文第 17 节）。
2. 建议使用 `getProperty`/`setProperty`（只接受 `String`），而不要用继承来的 `put`/`get` 放入非 `String` 对象，否则 `store`、`getProperty` 等方法可能出问题。
3. 编码问题：`load(InputStream)` 按 **ISO-8859-1** 读取，非拉丁字符需要写成 `\uXXXX` 转义；要直接读含中文的配置文件，使用 `load(Reader)` 并指定 UTF-8。`store(OutputStream, ...)` 写出时会把中文转为 unicode 转义，这就是上文中文"变成 unicode"的原因。
4. 补充：`Hashtable` 是遗留类，一般场景下普通 Map 推荐 `HashMap`，并发场景推荐 `ConcurrentHashMap`；`Properties` 作为读写配置文件的工具类仍很常用。

---

## 19. 本章重点回顾

- [ ] `File` 对象只是内存中的对象，`createNewFile()` 才真正创建文件；目录在 Java 中也被当作文件；`mkdir()` 一级、`mkdirs()` 多级；`delete()` 只能删空目录。
- [ ] 输入/输出是站在**程序（内存）**的角度；按单位分字节流/字符流，按流向分输入/输出流，按角色分节点流/处理流。
- [ ] 四个抽象基类：`InputStream`、`OutputStream`、`Reader`、`Writer`，子类名以父类名为后缀。
- [ ] `read()` 返回读到的数据，`read(byte[]/char[])` 返回实际读取的长度，**读完都返回 -1**；`readLine()` 读完返回 **`null`**。
- [ ] 用数组读写时一定用 `new String(buf, 0, len)` 和 `write(buf, 0, len)`。
- [ ] 字节流单字节读取中文会乱码（UTF-8 汉字 3 字节）。
- [ ] `FileOutputStream(path, true)` / `FileWriter(path, true)` 为追加，默认覆盖；文件不存在会自动创建。
- [ ] `FileWriter`、`BufferedWriter`、`OutputStreamWriter`、`PrintWriter` 必须 `close()` 或 `flush()` 才能写入；`close()` = `flush()` + 关闭。
- [ ] 处理流使用**修饰器模式**：内部持有父类类型的流引用，可包装任意子类，增强功能；**关闭外层流即可**，底层会关闭节点流。
- [ ] 字符流不要拷贝二进制文件；字节流文本、二进制都能拷贝。
- [ ] 序列化：实现 `Serializable`；建议加 `serialVersionUID`；`static`、`transient` 不序列化；属性类型也要可序列化；可继承；读写顺序一致；反序列化后向下转型需要类可访问。
- [ ] `System.in`：编译类型 `InputStream`，运行类型 `BufferedInputStream`；`System.out`：`PrintStream`；`System.setOut()` 可修改输出位置。
- [ ] 乱码根源是编码与解码不一致；用 `InputStreamReader`/`OutputStreamWriter` 指定编码解决。
- [ ] `Properties` 继承 `Hashtable`，`load`/`list`/`getProperty`/`setProperty`/`store`；`setProperty` 无则创建、有则修改；`store(OutputStream)` 中文存为 unicode。
