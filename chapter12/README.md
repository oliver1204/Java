# 第 12 章 异常（Exception）学习笔记

本章内容：

1. 异常的概念与引入
2. 异常体系图（`Throwable` → `Error` / `Exception`）
3. 常见的运行时异常和编译异常
4. 异常处理概述：`try-catch-finally` 与 `throws`
5. `try-catch-finally` 的细节和 `return` 执行顺序（面试题）
6. `throws` 的细节
7. 自定义异常
8. `throw` 和 `throws` 的区别
9. 本章作业

---

## 一、异常的引入与概念

### 1.1 引入

```java
int num1 = 10;
int num2 = 0;
int res = num1 / num2;          // 抛出 ArithmeticException
System.out.println("程序继续运行....");   // 不会执行
```

解读：

1. 执行到 `num1 / num2` 时，因为 `num2 = 0`，程序会出现（抛出）异常 `ArithmeticException`。
2. 抛出异常后，程序就退出、崩溃了，下面的代码不再执行。
3. 这样的程序不好：一个不算致命的问题，就导致整个系统崩溃。
4. Java 设计者提供了**异常处理机制**来解决这个问题。如果程序员认为一段代码可能出现异常，可以使用 `try-catch` 来处理，从而保证程序的**健壮性**。即使出现了异常，程序也可以继续执行。

```java
try {
    int res = num1 / num2;
} catch (Exception e) {
    System.out.println("出现异常的原因=" + e.getMessage());   // 出现异常的原因=/ by zero
}
System.out.println("程序继续运行....");                       // 会执行
```

IDEA 快捷键：选中代码 → `Ctrl + Alt + T` → 选择 `try/catch`。

示例代码：`exception_/Exception01.java`

### 1.2 基本概念

Java 语言中，将程序执行中发生的不正常情况称为“异常”。（**开发过程中的语法错误和逻辑错误不是异常**。）

执行过程中所发生的异常事件可分为两大类：

1. **`Error`（错误）**：Java 虚拟机无法解决的严重问题，如 JVM 系统内部错误、资源耗尽等严重情况。比如 `StackOverflowError`（栈溢出）和 `OutOfMemoryError`（OOM，内存溢出）。**`Error` 是严重错误，程序会崩溃。**
2. **`Exception`**：其它因编程错误或偶然的外在因素导致的一般性问题，可以使用针对性的代码进行处理。例如空指针访问、试图读取不存在的文件、网络连接中断等。`Exception` 又分为两大类：
   - **运行时异常**（程序运行时发生的异常）
   - **编译时异常**（编程时，编译器检查出的异常）

---

## 二、异常体系图

本章的 `Throwable.uml` 就是异常体系类图，整理如下（括号中是 JDK 中完整的继承链）：

```
java.lang.Object
└── java.lang.Throwable  (implements java.io.Serializable)
    ├── java.lang.Error                          错误
    │   ├── StackOverflowError                   （实际继承链：VirtualMachineError → Error）
    │   └── OutOfMemoryError                     （实际继承链：VirtualMachineError → Error）
    └── java.lang.Exception                      异常
        ├── java.lang.RuntimeException           运行时异常
        │   ├── NullPointerException             空指针异常
        │   ├── ArithmeticException              数学运算异常
        │   ├── ArrayIndexOutOfBoundsException   数组下标越界（实际：IndexOutOfBoundsException → RuntimeException）
        │   ├── ClassCastException               类型转换异常
        │   └── NumberFormatException            数字格式不正确（实际：IllegalArgumentException → RuntimeException）
        ├── java.io.FileNotFoundException        编译异常（实际：IOException → Exception）
        └── java.lang.ClassNotFoundException     编译异常（实际：ReflectiveOperationException → Exception）
```

### 体系图小结

1. 异常分为两大类：**运行时异常**和**编译时异常**。
2. **运行时异常**，编译器检查不出来，一般是指编程时的逻辑错误，是程序员应该避免出现的异常。`java.lang.RuntimeException` 类及它的子类都是运行时异常。
3. 对于运行时异常，**可以不做处理**，因为这类异常很普遍，若全处理可能会对程序的可读性和运行效率产生影响。
4. **编译时异常**，是编译器要求**必须处理**的异常，否则代码不能通过编译。

| 对比项 | 运行时异常（unchecked） | 编译时异常（checked） |
| --- | --- | --- |
| 范围 | `RuntimeException` 及其子类 | `Exception` 的子类中除 `RuntimeException` 体系以外的 |
| 编译器是否检查 | 不检查 | 检查 |
| 是否必须处理 | 不强制，没处理时默认 `throws` | 必须 `try-catch` 或 `throws`，否则编译不通过 |
| 产生原因 | 多为程序逻辑错误 | 多为外部因素（文件、网络、数据库等） |

---

## 三、常见的运行时异常

### 3.1 NullPointerException 空指针异常

当应用程序试图在需要对象的地方使用 `null` 时，抛出该异常。

```java
String name = null;
System.out.println(name.length());   // NullPointerException
```

示例代码：`exception_/NullPointerException_.java`

### 3.2 ArithmeticException 数学运算异常

当出现异常的运算条件时抛出该异常。例如，一个整数“除以零”时。

```java
int res = 10 / 0;   // ArithmeticException: / by zero
```

### 3.3 ArrayIndexOutOfBoundsException 数组下标越界异常

用非法索引访问数组时抛出的异常。如果索引为负或大于等于数组大小，则该索引为非法索引。

```java
int[] arr = {1, 2, 4};
for (int i = 0; i <= arr.length; i++) {   // i 会取到 3，越界
    System.out.println(arr[i]);
}
```

示例代码：`exception_/ArrayIndexOutOfBoundsException_.java`

### 3.4 ClassCastException 类型转换异常

当试图将对象强制转换为**不是实例的子类**时，抛出该异常。

```java
class A {}
class B extends A {}
class C extends A {}

A b = new B();     // 向上转型
B b2 = (B) b;      // 向下转型，OK（b 的运行类型就是 B）
C c2 = (C) b;      // ClassCastException：B 和 C 没有关系
```

示例代码：`exception_/ClassCastException_.java`

### 3.5 NumberFormatException 数字格式不正确异常

当应用程序试图将字符串转换成一种数值类型，但该字符串不能转换为适当格式时，抛出该异常。使用该异常可以确保输入的是满足条件的数字。

```java
String name = "韩顺平教育";
int num = Integer.parseInt(name);   // NumberFormatException
```

示例代码：`exception_/NumberFormatException_.java`

---

## 四、编译异常

编译异常是指在**编译期间就必须处理**的异常，否则代码不能通过编译。

常见的编译异常：

| 异常 | 说明 |
| --- | --- |
| `SQLException` | 操作数据库时，查询表可能发生异常 |
| `IOException` | 操作文件时发生的异常 |
| `FileNotFoundException` | 操作一个不存在的文件时发生异常 |
| `ClassNotFoundException` | 加载类，而该类不存在时发生异常 |
| `EOFException` | 操作文件，到文件末尾时发生异常 |
| `IllegalArgumentException` | 参数异常（注意：它实际是 `RuntimeException` 的子类，属于运行时异常） |

```java
try {
    FileInputStream fis = new FileInputStream("d:\\aa.jpg");  // 可能抛出 FileNotFoundException
    int len;
    while ((len = fis.read()) != -1) {                         // 可能抛出 IOException
        System.out.println(len);
    }
    fis.close();
} catch (IOException e) {          // FileNotFoundException 是 IOException 的子类，一起捕获
    e.printStackTrace();
}
```

如果把 `try-catch` 去掉，代码会直接编译报错。

示例代码：`exception_/Exception02.java`

---

## 五、异常处理概述

异常处理就是当异常发生时，对异常的处理方式。有两种：

### 5.1 方式一：try-catch-finally

程序员在代码中捕获发生的异常，自行处理。

```java
try {
    代码 / 可能有异常
} catch (Exception e) {
    // 捕获到异常
    // 1. 当异常发生时，系统将异常封装成 Exception 对象 e，传递给 catch
    // 2. 得到异常对象后，程序员自己处理
    // 3. 如果没有发生异常，catch 代码块不执行
} finally {
    // 1. 不管 try 代码块是否有异常发生，始终要执行 finally
    // 2. 所以，通常将释放资源的代码放在 finally
}
```

### 5.2 方式二：throws

将发生的异常抛出，交给调用者（方法）来处理，**最顶级的处理者就是 JVM**。

处理流程（假设调用链 `JVM → main → f1 → f2`，`f2` 中发生了异常）：

1. `f2` 可以 `try-catch-finally` 自己处理，也可以 `throws` 抛给调用者 `f1`。
2. `f1` 同样有两种选择：`try-catch-finally` 或继续 `throws` 给 `main`。
3. `main` 也可以 `try-catch-finally` 或 `throws` 给 JVM。
4. JVM 处理异常的方式：**输出异常信息（堆栈），然后退出程序**。

> **二选一**：`try-catch-finally` 和 `throws` 二选一即可。如果程序员**没有显式处理异常，默认就是 `throws`**。

---

## 六、try-catch 异常处理

### 6.1 说明

Java 提供 `try` 和 `catch` 块来处理异常。`try` 块用于包含可能出错的代码，`catch` 块用于处理 `try` 块中发生的异常。可以根据需要在程序中有多个 `try...catch` 块。

### 6.2 try-catch 使用细节（重点）

1. **如果异常发生了，则异常发生后面的代码不会执行，直接进入到 `catch` 块。**
2. **如果异常没有发生，则顺序执行 `try` 的代码块，不会进入到 `catch`。**
3. **如果希望不管是否发生异常，都执行某段代码（比如关闭连接、释放资源等），则使用 `finally {}`。**

```java
try {
    String str = "韩顺平";
    int a = Integer.parseInt(str);       // 发生异常，下面这句不执行
    System.out.println("数字：" + a);
} catch (NumberFormatException e) {
    System.out.println("异常信息=" + e.getMessage());
} finally {
    System.out.println("finally代码块被执行...");
}
System.out.println("程序继续...");
```

输出：

```
异常信息=For input string: "韩顺平"
finally代码块被执行...
程序继续...
```

示例代码：`try_/TryCatchDetail.java`

4. **可以有多个 `catch` 语句，捕获不同的异常（进行不同的业务处理），要求父类异常在后，子类异常在前**，比如（`Exception` 在后，`NullPointerException` 在前）。**如果发生异常，只会匹配一个 `catch`。**

```java
try {
    Person person = new Person();
    // person = null;
    System.out.println(person.getName());   // 可能 NullPointerException
    int n1 = 10;
    int n2 = 0;
    int res = n1 / n2;                      // ArithmeticException
} catch (NullPointerException e) {          // 子类在前
    System.out.println("空指针异常=" + e.getMessage());
} catch (ArithmeticException e) {
    System.out.println("算术异常=" + e.getMessage());
} catch (Exception e) {                     // 父类在后
    System.out.println(e.getMessage());
} finally {
}
```

如果把 `catch (Exception e)` 写在最前面，后面的子类 `catch` 永远不会被匹配到，**编译器会报错**。

示例代码：`try_/TryCatchDetail02.java`

5. **可以进行 `try-finally` 配合使用**，这种用法相当于**没有捕获异常**，因此程序会直接崩掉/退出。应用场景：执行一段代码，不管是否发生异常，都必须执行某个业务逻辑。

```java
try {
    int n1 = 10;
    int n2 = 0;
    System.out.println(n1 / n2);
} finally {
    System.out.println("执行了finally..");
}
System.out.println("程序继续执行..");   // 不会执行
```

输出：先输出 `执行了finally..`，然后程序抛出 `ArithmeticException` 异常信息并退出。

示例代码：`try_/TryCatchDetail03.java`

> 补充（JDK 7+）：一个 `catch` 可以同时捕获多个**没有继承关系**的异常：`catch (NullPointerException | ArithmeticException e) { ... }`。

### 6.3 try-catch-finally 执行顺序小结

1. 如果**没有出现异常**，则执行 `try` 块中所有语句，不执行 `catch` 块中语句；如果有 `finally`，最后还需要执行 `finally` 里面的语句。
2. 如果**出现异常**，则 `try` 块中异常发生后，`try` 块剩下的语句不再执行，将执行 `catch` 块中的语句；如果有 `finally`，最后还需要执行 `finally` 里面的语句。

### 6.4 return 执行顺序练习（面试题，重点）

**核心结论**：

- `finally` 块**一定会执行**（除非在之前调用了 `System.exit()` 等极端情况）。
- 如果 `try` 或 `catch` 中有 `return`，执行到 `return 表达式;` 时，会先计算表达式的值，**把结果保存到一个临时变量中**，然后去执行 `finally`，`finally` 执行完后再**返回临时变量中保存的值**。
- 如果 `finally` 中也有 `return`，则会**直接从 `finally` 中返回**，`try` / `catch` 中准备返回的值被覆盖。

**练习 1**：

```java
public static int method() {
    try {
        String[] names = new String[3];        // 元素都是 null
        if (names[1].equals("tom")) {          // NullPointerException
            System.out.println(names[1]);
        } else {
            names[3] = "hspedu";
        }
        return 1;
    } catch (ArrayIndexOutOfBoundsException e) {
        return 2;
    } catch (NullPointerException e) {         // 捕获
        return 3;
    } finally {                                // 必须执行
        return 4;
    }
}
System.out.println(method());   // 4
```

分析：`names[1]` 是 `null`，调用 `equals` 发生空指针，进入 `catch (NullPointerException)` 准备返回 3，但 `finally` 中有 `return 4`，最终返回 **4**。

示例代码：`try_/TryCatchExercise01.java`

**练习 2**：

```java
public static int method() {
    int i = 1;
    try {
        i++;                                   // i = 2
        String[] names = new String[3];
        if (names[1].equals("tom")) {          // 空指针
            System.out.println(names[1]);
        } else {
            names[3] = "hspedu";
        }
        return 1;
    } catch (ArrayIndexOutOfBoundsException e) {
        return 2;
    } catch (NullPointerException e) {
        return ++i;                            // i = 3
    } finally {
        return ++i;                            // i = 4，直接返回
    }
}
System.out.println(method());   // 4
```

示例代码：`try_/TryCatchExercise02.java`

**练习 3（最容易错）**：

```java
public static int method() {
    int i = 1;
    try {
        i++;                                   // i = 2
        String[] names = new String[3];
        if (names[1].equals("tom")) {          // 空指针
            System.out.println(names[1]);
        } else {
            names[3] = "hspedu";
        }
        return 1;
    } catch (ArrayIndexOutOfBoundsException e) {
        return 2;
    } catch (NullPointerException e) {
        return ++i;                            // i = 3 => 保存临时变量 temp = 3
    } finally {
        ++i;                                   // i = 4
        System.out.println("i=" + i);          // i=4
    }
}
System.out.println(method());
```

输出：

```
i=4
3
```

分析：`catch` 中 `return ++i;` 先把 `i` 变成 3，并把返回值 3 保存到临时变量；然后执行 `finally`，`i` 变成 4 并输出 `i=4`；`finally` 中没有 `return`，所以方法最终返回的是临时变量中保存的 **3**，而不是 4。

示例代码：`try_/TryCatchExercise03.java`

### 6.5 try-catch 最佳实践：反复输入直到输入整数

需求：如果用户输入的不是一个整数，就提示他反复输入，直到输入一个整数为止。

思路：

1. 创建 `Scanner` 对象；
2. 使用无限循环接收输入；
3. 将输入的值转成 `int`；
4. 如果转换时抛出异常，说明输入的内容不能转成 `int`，提示后继续循环；
5. 如果没有抛出异常，则 `break` 退出循环。

```java
Scanner scanner = new Scanner(System.in);
int num = 0;
String inputStr = "";
while (true) {
    System.out.println("请输入一个整数:");
    inputStr = scanner.next();
    try {
        num = Integer.parseInt(inputStr);   // 可能抛出 NumberFormatException
        break;                              // 转换成功才会执行到这里
    } catch (NumberFormatException e) {
        System.out.println("你输入的不是一个整数:");
    }
}
System.out.println("你输入的值是=" + num);
```

示例代码：`try_/TryCatchExercise04.java`

---

## 七、throws 异常处理

### 7.1 基本介绍

1. 如果一个方法（中的语句执行时）**可能生成某种异常，但是并不能确定如何处理这种异常**，则此方法应**显式地声明抛出异常**，表明该方法将不对这些异常进行处理，而**由该方法的调用者负责处理**。
2. 在方法声明中用 `throws` 语句可以声明抛出异常的列表，`throws` 后面的异常类型可以是**方法中产生的异常类型，也可以是它的父类**。

```java
public void f2() throws FileNotFoundException, NullPointerException, ArithmeticException {
    // FileNotFoundException 是编译异常，必须处理：
    // 要么 try-catch-finally，要么 throws 给调用 f2 的方法处理
    FileInputStream fis = new FileInputStream("d://aa.txt");
}
```

解读：

1. 这里的异常是一个 `FileNotFoundException` **编译异常**。
2. 可以使用 `try-catch-finally` 处理。
3. 也可以使用 `throws` 抛出异常，让调用 `f2` 方法的调用者处理。
4. `throws` 后面的异常类型可以是方法中产生的异常类型，**也可以是它的父类**（如 `throws Exception`）。
5. `throws` 关键字后也可以是**异常列表**，即可以抛出多个异常，用逗号分隔。

示例代码：`throws_/Throws01.java`

### 7.2 throws 使用细节（重点）

1. **对于编译异常，程序中必须处理**，比如 `try-catch` 或者 `throws`。
2. **对于运行时异常，程序中如果没有处理，默认就是 `throws` 的方式处理**。

   ```java
   public static void f2() /* throws ArithmeticException */ {   // 相当于隐含了 throws
       int n1 = 10;
       int n2 = 0;
       double res = n1 / n2;
   }
   ```

3. **子类重写父类的方法时，对抛出异常的规定：子类重写的方法，所抛出的异常类型要么和父类抛出的异常一致，要么为父类抛出的异常类型的子类型。**（和重写时“访问权限不能缩小、返回类型可以是子类”的思路一致：子类不能比父类“抛出更大的异常”。）

   ```java
   class Father {
       public void method() throws RuntimeException { }
   }
   class Son extends Father {
       @Override
       public void method() throws ArithmeticException { }   // OK，是 RuntimeException 的子类
       // public void method() throws Exception { }          // 错误，比父类的大
   }
   ```

4. **在 `throws` 过程中，如果有方法 `try-catch`，就相当于处理了异常，就可以不必 `throws`。**

5. **调用一个抛出编译异常的方法，调用者必须处理这个编译异常**：

   ```java
   public static void f1() throws FileNotFoundException {
       // f3() 抛出的是编译异常，所以 f1 必须处理：
       // 要么 try-catch-finally，要么继续 throws
       f3();
   }
   public static void f3() throws FileNotFoundException {
       FileInputStream fis = new FileInputStream("d://aa.txt");
   }
   ```

6. **调用一个抛出运行时异常的方法，调用者可以不显式处理**，因为 Java 有默认处理机制（默认 `throws`）：

   ```java
   public static void f4() {
       f5();     // OK
   }
   public static void f5() throws ArithmeticException { }
   ```

示例代码：`throws_/ThrowsDetail.java`

---

## 八、自定义异常

### 8.1 基本概念

当程序中出现了某些“错误”，但该错误信息并没有在 `Throwable` 子类中描述处理，这时可以自己设计异常类，用于描述该错误信息。

### 8.2 自定义异常的步骤

1. **定义类**：自定义异常类名（程序员自己写），继承 `Exception` 或 `RuntimeException`。
2. 如果继承 `Exception`，属于**编译异常**。
3. 如果继承 `RuntimeException`，属于**运行异常**（一般来说，继承 `RuntimeException`）。

### 8.3 应用实例

需求：接收 `Person` 对象年龄时，要求范围在 18 ~ 120 之间，否则抛出一个自定义异常（要求继承 `RuntimeException`），并给出提示信息。

```java
public static void main(String[] args) /* throws AgeException */ {
    int age = 180;
    if (!(age >= 18 && age <= 120)) {
        // 通过构造器设置异常信息
        throw new AgeException("年龄需要在 18~120之间");
    }
    System.out.println("你的年龄范围正确.");
}

class AgeException extends RuntimeException {
    public AgeException(String message) {
        super(message);      // 调用父类构造器，把信息保存起来，e.getMessage() 可以获取
    }
}
```

输出：程序抛出异常并终止，控制台打印 `Exception in thread "main" ...AgeException: 年龄需要在 18~120之间` 及堆栈。

**为什么一般继承 `RuntimeException`**：把自定义异常做成运行时异常，好处是可以使用**默认的处理机制**（默认 `throws`），调用方不必显式处理，比较方便。如果继承 `Exception`，它就成了编译异常，`main` 方法上就必须写 `throws AgeException` 或者 `try-catch`。

示例代码：`customexception_/CustomException.java`

---

## 九、throw 和 throws 的区别

| 对比项 | 意义 | 位置 | 后面跟的东西 |
| --- | --- | --- | --- |
| `throws` | 异常处理的一种方式（声明方法可能抛出的异常，交给调用者处理） | **方法声明处** | **异常类型**（可以多个，用逗号分隔） |
| `throw` | **手动生成异常对象**的关键字 | **方法体中** | **异常对象**（一次一个） |

```java
public void f() throws AgeException {           // throws：声明处，跟异常类型
    throw new AgeException("年龄不合法");         // throw：方法体中，跟异常对象
}
```

**练习**：输出什么？

```java
class ReturnExceptionDemo {
    static void methodA() {
        try {
            System.out.println("进入方法A");
            throw new RuntimeException("制造异常");
        } finally {
            System.out.println("用A方法的finally");
        }
    }
    static void methodB() {
        try {
            System.out.println("进入方法B");
            return;
        } finally {
            System.out.println("调用B方法的finally");
        }
    }
}

try {
    ReturnExceptionDemo.methodA();
} catch (Exception e) {
    System.out.println(e.getMessage());
}
ReturnExceptionDemo.methodB();
```

输出：

```
进入方法A
用A方法的finally      <- 抛出异常前先执行 finally
制造异常              <- 异常被 main 中的 catch 捕获，输出 getMessage()
进入方法B
调用B方法的finally    <- return 之前也会先执行 finally
```

示例代码：`throws_/ThrowException.java`

---

## 十、本章作业

### 作业 1：命令行参数两数相除

题目：编写应用程序 `EcmDef.java`，接收命令行的两个参数（整数），计算两数相除。计算两个数相除要求使用方法 `cal(int n1, int n2)`。对数据格式不正确（`NumberFormatException`）、缺少命令行参数（`ArrayIndexOutOfBoundsException`）、除 0（`ArithmeticException`）进行异常处理。

关键实现思路：

1. 先验证参数个数，不是 2 个就**手动抛出** `ArrayIndexOutOfBoundsException("参数个数不对")`（用到 `throw`）。
2. 用 `Integer.parseInt` 把 `args[0]`、`args[1]` 转成整数，可能抛出 `NumberFormatException`。
3. 调用 `cal(n1, n2)`，可能抛出 `ArithmeticException`。
4. 用三个 `catch` 分别处理三种异常。

```java
try {
    if (args.length != 2) {
        throw new ArrayIndexOutOfBoundsException("参数个数不对");
    }
    int n1 = Integer.parseInt(args[0]);
    int n2 = Integer.parseInt(args[1]);
    double res = cal(n1, n2);              // 可能抛出 ArithmeticException
    System.out.println("计算结果是=" + res);
} catch (ArrayIndexOutOfBoundsException e) {
    System.out.println(e.getMessage());
} catch (NumberFormatException e) {
    System.out.println("参数格式不正确，需要输出整数");
} catch (ArithmeticException e) {
    System.out.println("出现了除0的异常");
}

public static double cal(int n1, int n2) {
    return n1 / n2;     // 注意：这里是整数除法，结果再转为 double，如 7/2 得到 3.0
}
```

运行方式：IDEA 中在 Program arguments 填写 `10 2`，或命令行 `java Homework01 10 2`。

示例代码：`homework/Homework01.java`

### 作业 2：说出代码是否会发生异常

```java
public static void main(String[] args) {
    if (args[4].equals("john")) {        // 可能发生 NullPointerException
        System.out.println("AA");
    } else {
        System.out.println("BB");
    }
    Object o = args[2];                  // String -> Object，向上转型
    Integer i = (Integer) o;             // 一定会发生 ClassCastException
}
```

分析：

- 不传命令行参数时，`args.length = 0`，执行 `args[4]` 发生的是 **`ArrayIndexOutOfBoundsException`**。
- 如果参数足够但 `args[4]` 为 `null`，则会发生 `NullPointerException`（命令行传入的参数实际上不会是 `null`，这里是题目的考察点）。
- `o` 的运行类型是 `String`，强转成 `Integer` 一定发生 **`ClassCastException`**。

示例代码：`homework/Homework02.java`

### 作业 3：写出程序结果

```java
public static void func() {
    try {
        throw new RuntimeException();
    } finally {
        System.out.println("B");
    }
}
public static void main(String[] args) {
    try {
        func();
        System.out.println("A");     // func 抛出异常，这句不执行
    } catch (Exception e) {
        System.out.println("C");
    }
    System.out.println("D");
}
```

输出：

```
B
C
D
```

分析：`func` 中抛出异常但没有 `catch`，先执行 `finally` 输出 B，异常抛给 `main`；`main` 中 `func()` 后面的 `A` 不执行，被 `catch` 捕获输出 C；异常已处理，程序继续输出 D。

示例代码：`homework/Homework03.java`

### 作业 4：写出程序结果

```java
public static void main(String[] args) {
    try {
        showExce();
        System.out.println("A");
    } catch (Exception e) {
        System.out.println("B");
    } finally {
        System.out.println("C");
    }
    System.out.println("D");
}
public static void showExce() throws Exception {
    throw new Exception();
}
```

输出：

```
B
C
D
```

分析：`showExce` 抛出的 `Exception` 是编译异常，所以方法声明了 `throws Exception`，调用处 `main` 用 `try-catch` 处理。异常发生后 `A` 不执行，进入 `catch` 输出 B，然后 `finally` 输出 C，最后继续输出 D。

示例代码：`homework/Homework04.java`

---

## 面试重点

> 本模块汇总与异常相关的常见 Java 面试题，不局限于课程源码。【高频】表示几乎必问，【中频】表示经常出现或作为追问。

### （一）异常体系

### Q1：说一下 Java 的异常体系【高频】

- 顶层是 `java.lang.Throwable`，只有它及其子类的对象才能被 `throw` / `catch`。下面分为两支（详见上文第二节体系图）：
  - **`Error`**：JVM 层面的严重问题，程序一般无法处理，也不应该捕获。如 `OutOfMemoryError`、`StackOverflowError`（都是 `VirtualMachineError` 的子类）、`NoClassDefFoundError`、`ExceptionInInitializerError`。
  - **`Exception`**：程序可以处理的异常，又分为：
    - **运行时异常（unchecked）**：`RuntimeException` 及其子类；
    - **编译时异常（checked）**：`Exception` 中除 `RuntimeException` 体系外的其他异常。
- `Throwable` 的常用方法：`getMessage()`、`toString()`（类名 + message）、`printStackTrace()`、`getCause()`、`getStackTrace()`、`addSuppressed()` / `getSuppressed()`（JDK 7）。

### Q2：Error 和 Exception 有什么区别？【高频】

| 对比项 | `Error` | `Exception` |
| --- | --- | --- |
| 含义 | 系统级 / JVM 级的严重错误 | 程序级别的异常情况 |
| 能否恢复 | 一般无法恢复 | 大多可以捕获后恢复或处理 |
| 是否应该捕获 | 不应该（语法上可以） | 应该按需处理 |
| 编译器检查 | 属于 unchecked，不检查 | `RuntimeException` 不检查，其余检查 |
| 例子 | `OutOfMemoryError`、`StackOverflowError`、`NoClassDefFoundError` | `IOException`、`SQLException`、`NullPointerException` |

### Q3：checked 异常和 unchecked 异常的区别？【高频】

- **unchecked**：`RuntimeException` 及其子类 + `Error` 及其子类。编译器不强制处理，多由程序逻辑错误引起，应该通过修改代码避免（比如判空），而不是到处 `try-catch`。
- **checked**：其余 `Exception`。编译器强制要求 `try-catch` 或 `throws`，多由外部环境引起（文件、网络、数据库），调用者有机会恢复。
- 对比表详见上文“体系图小结”。
- **延伸**：checked 异常的争议——强制处理导致大量空 `catch` 或层层 `throws`，并且与 Lambda / Stream 配合不友好（函数式接口的方法没有声明 checked 异常）。所以 Spring 等框架倾向于把 checked 异常包装成 unchecked 异常（如 `SQLException` → `DataAccessException`）。Kotlin、C# 等语言则没有 checked 异常。

### Q4：说出几个常见的异常【高频】

| 类别 | 异常 | 常见原因 |
| --- | --- | --- |
| 运行时异常 | `NullPointerException` | 对 `null` 调用方法、访问字段、自动拆箱 |
| | `ArrayIndexOutOfBoundsException` / `IndexOutOfBoundsException` | 数组、`List` 下标越界 |
| | `ClassCastException` | 强制类型转换失败 |
| | `ArithmeticException` | 整数除以 0 |
| | `NumberFormatException` | `Integer.parseInt("abc")` |
| | `IllegalArgumentException` / `IllegalStateException` | 参数不合法 / 对象状态不对 |
| | `ConcurrentModificationException` | 用 for-each 遍历集合时调用集合的 `remove` |
| | `UnsupportedOperationException` | 修改 `Arrays.asList()`、`List.of()` 返回的不可变/定长列表 |
| 编译时异常 | `IOException`、`FileNotFoundException`、`EOFException` | IO 操作 |
| | `SQLException` | 数据库操作 |
| | `ClassNotFoundException` | `Class.forName()` 找不到类 |
| | `InterruptedException` | `sleep()`、`wait()`、`join()` 时线程被中断 |
| | `CloneNotSupportedException` | 未实现 `Cloneable` 却调用 `clone()` |
| 错误 | `StackOverflowError`、`OutOfMemoryError`、`NoClassDefFoundError` | 见 Q15、Q16 |

- 补充：**JDK 14（JEP 358）** 引入 Helpful NullPointerExceptions，**JDK 15 起默认开启**，NPE 的提示信息会指明具体哪个变量为 `null`，例如 `Cannot invoke "String.length()" because "s" is null`。

### （二）try-catch-finally

### Q5：try-catch-finally 的执行顺序？finally 中有 return 会怎样？【高频】

- 执行顺序详见上文第 6.3、6.4 节。核心：
  1. `try` 中发生异常后，剩余代码不执行，跳到匹配的 `catch`（多个 `catch` 只会进入一个，子类异常要写在父类前面，否则编译报错）；
  2. 无论是否发生异常，最后都执行 `finally`。
- **`finally` 中有 `return`**：
  - 会**覆盖** `try` / `catch` 中的 `return` 值；
  - 还会**吞掉异常**：如果 `try` 或 `catch` 中抛出了异常没有被处理，`finally` 中的 `return` 会让方法正常返回，异常就消失了。

```java
public static int test() {
    try {
        throw new RuntimeException("出错了");
    } finally {
        return 1;          // 异常被吞掉，方法正常返回 1
    }
}
```

- 同理，`finally` 中抛出的新异常也会**覆盖**原来的异常。所以：**不要在 `finally` 中写 `return`，也尽量不要在 `finally` 中抛异常**（《阿里巴巴 Java 开发手册》也有此规定，IDE 会给出警告）。

### Q6：try 中 return 了，finally 修改了返回的变量，返回值会变吗？【高频】

- **基本类型**：不会变。执行 `return 表达式;` 时，先计算表达式的值并**保存到一个临时的局部变量槽中**，然后执行 `finally`，最后返回保存的值（字节码层面就是 `istore` 暂存，`finally` 执行完再 `iload` + `ireturn`）。详见上文第 6.4 节练习 3。
- **引用类型**：暂存的是**引用（地址）**。`finally` 中修改对象的内容，**会**体现在返回结果上；让变量指向新对象，**不会**影响返回结果。

```java
public static StringBuilder test() {
    StringBuilder sb = new StringBuilder("a");
    try {
        return sb;                    // 暂存的是 sb 指向的对象的引用
    } finally {
        sb.append("b");               // 修改对象内容 → 返回 "ab"
        sb = new StringBuilder("c");  // 改变引用 → 对返回值没有影响
    }
}
System.out.println(test());           // ab
```

### Q7：finally 一定会执行吗？【高频】

正常情况下（包括 `try` / `catch` 中有 `return`、`break`、`continue` 或抛出异常）都会执行。以下情况**不会执行**：

1. 在 `try` / `catch` 中调用了 `System.exit(int)` 或 `Runtime.getRuntime().halt(int)`，JVM 直接退出；
2. JVM 崩溃，或进程被强制杀死（`kill -9`）、机器断电；
3. 程序根本没有进入 `try` 块（比如在 `try` 之前就 `return` 或抛出异常）；
4. `try` 中出现死循环或一直阻塞，永远走不到 `finally`；
5. **守护线程**：所有非守护线程结束后 JVM 退出，守护线程中尚未执行的 `finally` 不会执行。

- 澄清：**线程被中断（`interrupt()`）不会跳过 `finally`**。`interrupt()` 只是设置中断标志，阻塞方法会抛出 `InterruptedException`，这是一个普通异常，`finally` 照常执行。

### Q8：throw 和 throws 的区别？【高频】

| 对比项 | `throw` | `throws` |
| --- | --- | --- |
| 位置 | 方法体内 | 方法声明处 |
| 后面跟 | 一个异常**对象** | 一个或多个异常**类型** |
| 作用 | 手动抛出异常，一定会抛出 | 声明方法**可能**抛出的异常，交给调用者处理 |
| 本质 | 产生异常 | 处理异常的一种方式（向上抛） |

- 详见上文第九节。补充：`throw` 后面的语句是不可达代码，写了会编译报错。

### Q9：try-with-resources 是什么？和 try-finally 相比有什么优势？【高频】

- **JDK 7** 引入。在 `try (...)` 中声明的资源，会在 `try` 块结束后**自动调用 `close()`**，前提是资源实现了 `java.lang.AutoCloseable` 接口（JDK 7 新增；`java.io.Closeable` 从 JDK 7 起继承它）。

```java
try (FileInputStream in = new FileInputStream("a.txt");
     FileOutputStream out = new FileOutputStream("b.txt")) {
    // 使用资源
} catch (IOException e) {
    e.printStackTrace();
}   // 自动按 out → in 的顺序关闭
```

- **细节**：
  - 多个资源按**声明的相反顺序**关闭；
  - `close()` 在 `catch` 和 `finally` **之前**执行；
  - 资源变量隐式为 `final`；
  - **JDK 9** 起可以直接使用外部声明的 final / 事实上 final 的变量：`try (in; out) { ... }`。
- **相比 try-finally 的优势**：
  1. 代码简洁，不需要在 `finally` 中判空、再嵌套 `try-catch` 调用 `close()`；
  2. **不会丢失异常**：如果 `try` 块和 `close()` 都抛出异常，try-finally 写法中 `close()` 的异常会覆盖 `try` 中的主异常；try-with-resources 会保留主异常，并把 `close()` 抛出的异常作为**被抑制异常（suppressed）**附加到主异常上，可以通过 `e.getSuppressed()` 获取。

### Q10：一个 catch 能捕获多个异常吗？有什么限制？【中频】

- **JDK 7** 起支持多异常捕获：`catch (IOException | SQLException e)`（详见上文第 6.2 节补充）。
- 限制：
  1. 用 `|` 连接的异常类型之间**不能有继承关系**，否则编译报错（直接写父类即可）；
  2. 此时异常变量 `e` 是**隐式 `final`**，不能重新赋值。
- 同时 JDK 7 还改进了“精确重抛”：在 `catch (Exception e)` 中直接 `throw e;`，如果 `e` 没有被重新赋值，编译器能推断出实际可能抛出的具体 checked 异常类型，方法声明中只需 `throws` 这些具体类型。

### （三）自定义异常与最佳实践

### Q11：自定义异常为什么一般继承 RuntimeException？【高频】

- 继承 `Exception` 是 checked 异常，调用链上每一层都必须 `try-catch` 或 `throws`，代码臃肿、侵入性强；继承 `RuntimeException` 则可以只在需要的地方（比如全局异常处理器）统一处理。
- 业务异常（参数校验失败、余额不足、用户不存在等）通常调用方也无法真正“恢复”，适合 unchecked。
- **Spring 事务**默认只在抛出 `RuntimeException` 或 `Error` 时回滚，checked 异常默认不回滚（需要 `@Transactional(rollbackFor = Exception.class)`）。业务异常继承 `RuntimeException` 可以让事务按预期回滚。
- 规范写法：提供多个构造器，尤其是**带 `cause` 的构造器**，保证异常链不断；通常还带上错误码。

```java
public class BusinessException extends RuntimeException {
    private final int code;
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
    public BusinessException(int code, String message, Throwable cause) {
        super(message, cause);       // 保留原始异常
        this.code = code;
    }
    public int getCode() { return code; }
}
```

### Q12：异常处理有哪些最佳实践？【高频】

1. **不要吞掉异常**：禁止空的 `catch` 块；至少要记录日志，或者转换后重新抛出。
2. **不要用异常控制正常流程**：比如用 `catch (IndexOutOfBoundsException)` 来结束循环、用 `NumberFormatException` 判断字符串是否是数字。异常的创建开销大，语义也不清晰；能用 `if` 预检查的（判空、判断下标）就预检查。
3. **保留异常链**：包装异常时要把原异常作为 `cause` 传入 `new XxxException("msg", e)`，否则丢失根因和堆栈。
4. **捕获具体的异常**，不要直接 `catch (Exception e)`，更不要 `catch (Throwable t)`（会把 `OutOfMemoryError` 等也吃掉）。
5. **用日志框架记录**，不要用 `e.printStackTrace()`（输出到标准错误流，无法控制级别和输出位置）。记录时要把异常对象传给日志：`log.error("下单失败, orderId={}", id, e)`，而不是只记录 `e.getMessage()`。
6. **不要既记录日志又重新抛出**同一个异常，会导致重复打印；在边界层（如 Controller 的全局异常处理 `@RestControllerAdvice`）统一处理。
7. **`finally` 中不要 `return`、不要抛异常**（见 Q5）；资源释放优先使用 **try-with-resources**。
8. 早抛出、晚捕获（throw early, catch late）：在发现问题的地方尽早抛出，在有能力处理的地方再捕获。
9. 方法签名中 `throws` 的异常要写到 Javadoc 的 `@throws` 中。

### Q13：什么是异常链？如何使用？【中频】

- 捕获一个底层异常后，抛出一个更高层、更符合业务语义的异常，同时把底层异常作为“原因（cause）”保存下来，就形成了异常链。
- 用法：
  - 构造器：`new RuntimeException("保存用户失败", e)`；
  - 或者 `initCause(e)`（只能调用一次）；
  - 获取：`getCause()`。
- 打印堆栈时会出现 `Caused by: ...`，可以一直追溯到根本原因。
- 例子：DAO 层捕获 `SQLException`，包装成 `DataAccessException` 抛给 Service 层。

### Q14：子类重写父类方法时，对抛出的异常有什么要求？【高频】

- 子类重写的方法**不能抛出比父类方法更宽泛的 checked 异常**：
  - 可以抛出相同的异常、父类异常的子类，或者不抛出 checked 异常；
  - 父类方法没有声明 checked 异常时，子类重写方法也不能声明 checked 异常（只能在内部 `try-catch` 或包装成 unchecked 抛出）。
- **unchecked 异常不受限制**，子类可以随意抛出。
- 原因：多态。调用方是按父类类型编写的 `try-catch`，如果子类抛出更宽泛的异常，调用方就无法处理。
- 构造器不同：构造器不能被重写，子类构造器会调用父类构造器（`super(...)`），所以子类构造器**必须声明**父类构造器抛出的 checked 异常（或其父类），可以多但不能少。
- 详见上文第 7.2 节。

### （四）Error 相关辨析

### Q15：NoClassDefFoundError 和 ClassNotFoundException 有什么区别？【高频】

| 对比项 | `ClassNotFoundException` | `NoClassDefFoundError` |
| --- | --- | --- |
| 类型 | checked 异常（`Exception`） | 错误（`Error`，继承 `LinkageError`） |
| 触发场景 | **动态加载**类时找不到：`Class.forName()`、`ClassLoader.loadClass()`、`ClassLoader.findSystemClass()` | 类在**编译时存在**，但**运行时**JVM 要用它（`new`、调用静态方法等）时找不到它的定义 |
| 常见原因 | 类名写错、驱动 jar 没引入（如 JDBC 的 `Class.forName("com.mysql.cj.jdbc.Driver")`） | 运行时 classpath 缺少 jar、jar 版本冲突；或者该类**静态初始化失败**：第一次抛出 `ExceptionInInitializerError`，之后再使用该类就抛出 `NoClassDefFoundError: Could not initialize class Xxx` |

### Q16：StackOverflowError 和 OutOfMemoryError 有什么区别？【高频】

| 对比项 | `StackOverflowError` | `OutOfMemoryError` |
| --- | --- | --- |
| 发生区域 | 虚拟机栈 / 本地方法栈 | 堆、元空间、直接内存等，以及栈无法扩展或无法创建新线程时 |
| 原因 | 线程请求的栈深度超过允许的最大深度 | 内存不够分配，且 GC 后仍无法回收出足够空间 |
| 典型场景 | 无限递归、递归过深、对象之间 `toString()` / `hashCode()` 互相调用 | 内存泄漏、一次加载大量数据、创建过多线程、动态生成大量类 |
| 相关参数 | `-Xss` 设置每个线程的栈大小 | `-Xms` / `-Xmx`（堆）、`-XX:MaxMetaspaceSize`（元空间，JDK 8+）、`-XX:MaxDirectMemorySize` |

- 常见的 OOM 提示信息：`Java heap space`（堆）、`GC overhead limit exceeded`（GC 时间占比过高但回收很少）、`Metaspace`（JDK 8+，JDK 7 及以前是 `PermGen space`）、`unable to create new native thread`、`Direct buffer memory`。
- 排查：加 `-XX:+HeapDumpOnOutOfMemoryError` 在 OOM 时生成堆转储文件，再用 MAT、VisualVM 等工具分析。
- 二者都是 `VirtualMachineError` 的子类，语法上可以 `catch`，但通常不应该捕获后继续运行。

### Q17：ExceptionInInitializerError 是什么？【中频】

- 类在**静态初始化**（静态变量赋值、静态代码块）过程中抛出了未捕获的异常，JVM 会把它包装成 `ExceptionInInitializerError` 抛出，原异常可以通过 `getCause()` 获取。
- 此后这个类被标记为初始化失败，再次使用会抛出 `NoClassDefFoundError`（见 Q15）。
- 静态代码块中不能直接抛出 checked 异常（编译不通过），只能抛出 unchecked 异常，或者在内部 `try-catch`。

### （五）性能与底层

### Q18：异常对性能有什么影响？try-catch 会影响性能吗？【中频】

- **`try-catch` 本身几乎没有开销**：编译后会生成一张**异常表**（Exception Table，记录 `from`、`to`、`target`、`type`），没有异常发生时代码正常顺序执行，不额外执行指令。异常发生时 JVM 查异常表跳转到对应的 `catch`，找不到就弹出栈帧向上层查找。
- **真正的开销在创建和抛出异常**：
  - 创建异常对象时，构造器会调用 `fillInStackTrace()` 遍历当前线程的调用栈生成堆栈信息，调用栈越深越慢；
  - 抛出后需要逐层展开栈帧、查找异常表。
- 所以：不要用异常控制正常流程；对于频繁抛出且不需要堆栈的业务异常，可以重写 `fillInStackTrace()` 直接返回 `this`，或者使用 **JDK 7** 新增的构造器 `Throwable(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace)`，传 `writableStackTrace = false` 关闭堆栈收集（代价是排查问题时没有堆栈）。
- **HotSpot 的一个现象**：同一个位置频繁抛出 `NullPointerException`、`ArithmeticException`、`ArrayIndexOutOfBoundsException` 等 JVM 隐式异常时，C2 编译器会优化为抛出一个预先创建好的、**没有堆栈信息**的异常对象（`-XX:+OmitStackTraceInFastThrow`，默认开启）。线上日志中只看到 `java.lang.NullPointerException` 而没有堆栈，往往就是这个原因，可以用 `-XX:-OmitStackTraceInFastThrow` 关闭，或者往前翻找最早的日志。

### Q19：JVM 是如何处理异常的？异常没有被捕获会怎样？【中频】

1. 方法中发生异常时，JVM 创建异常对象（或执行 `athrow` 指令抛出程序创建的异常对象）；
2. 在当前方法的异常表中查找能处理该异常类型、且范围覆盖当前指令的条目，找到就跳转到对应的 `catch` 代码；
3. 找不到就**弹出当前栈帧**，回到调用者重复第 2 步（这就是 `throws` 一层层向上抛的过程）；
4. 一直到线程的 `run()` / `main()` 都没有处理，线程终止，交给线程的 `UncaughtExceptionHandler`，默认行为是打印异常堆栈。`main` 线程（且没有其他非守护线程）因此结束后，JVM 退出。
- 注意：子线程中未捕获的异常**不会传递到父线程**，也不会让整个 JVM 退出；线程池中用 `submit()` 提交的任务，异常会被封装在 `Future` 中，只有调用 `get()` 时才以 `ExecutionException` 的形式抛出，不调用就“静默失败”。

---

## 本章重点回顾

- [ ] 异常体系：`Throwable` 下分 `Error`（严重错误，如 `StackOverflowError`、`OutOfMemoryError`）和 `Exception`；`Exception` 分运行时异常（`RuntimeException` 及子类）和编译时异常。
- [ ] 五个常见运行时异常：`NullPointerException`、`ArithmeticException`、`ArrayIndexOutOfBoundsException`、`ClassCastException`、`NumberFormatException`。
- [ ] 常见编译异常：`IOException`、`FileNotFoundException`、`ClassNotFoundException`、`SQLException`、`EOFException`。
- [ ] 编译异常必须处理；运行时异常可以不处理，默认 `throws`，最终交给 JVM（打印异常信息并退出程序）。
- [ ] 异常处理二选一：`try-catch-finally` 自己处理，或 `throws` 交给调用者。
- [ ] `try` 中异常发生后剩余代码不执行；多个 `catch` 子类在前父类在后，只会匹配一个；`finally` 总会执行，常用于释放资源；`try-finally` 相当于没有捕获异常。
- [ ] `return` 执行顺序：`try`/`catch` 中 `return` 的值先存入临时变量，执行 `finally` 后再返回；`finally` 中有 `return` 则以 `finally` 为准。
- [ ] `throws` 后可以是异常类型的父类，也可以是异常列表；子类重写方法抛出的异常必须和父类一致或是其子类型；调用抛出编译异常的方法时必须处理。
- [ ] 自定义异常：继承 `Exception`（编译异常）或 `RuntimeException`（运行异常，一般推荐），通过构造器 `super(message)` 传入信息。
- [ ] `throw` 在方法体中、后跟异常对象，用于手动生成异常；`throws` 在方法声明处、后跟异常类型，是一种异常处理方式。
