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
