# 第 17 章 多线程基础 —— 学习笔记

> 本章源码位于 `src/com/hspedu/` 下，按知识点分包：`CpuNum`（核数）、`threaduse`（创建线程）、`ticket`（售票问题）、`exit_`（通知退出）、`method`（常用方法、守护线程）、`state_`（线程状态）、`syn`（同步、互斥锁、死锁）、`homework`（作业）。`Thread.uml` 是 `Thread` / `Runnable` / `FunctionalInterface` 的类图。

---

## 一、线程相关概念

### 1.1 程序、进程、线程

| 概念 | 含义 | 举例 |
| --- | --- | --- |
| 程序（program） | 为完成特定任务、用某种语言编写的**一组指令的集合**，即我们写的代码，是静态的 | 磁盘上的 `QQ.exe` |
| 进程（process） | **运行中的程序**。启动一个进程，操作系统就会为它分配内存空间。进程是程序的一次执行过程，有自身的产生、存在和消亡过程（动态） | 打开 QQ 就启动了一个进程 |
| 线程（thread） | 由进程创建的，是**进程的一个实体**；一个进程可以拥有多个线程 | QQ 同时打开多个聊天窗口；迅雷同时下载多个文件 |

细节：

1. 进程是操作系统分配资源（内存）的单位；线程是 CPU 调度执行的单位，同一进程内的多个线程共享进程的资源（堆、方法区）。
2. 一个 Java 程序启动后至少有一个 `main` 线程（另外 JVM 还有 GC 等后台线程）。
3. `main` 线程结束 **不代表** 进程结束：只要还有其他用户线程在运行，进程就不会退出（课上用 `jconsole` 观察到 main 先结束、`Thread-0` 仍在运行）。

### 1.2 单线程与多线程

- **单线程**：同一时刻，只允许执行一个线程。
- **多线程**：同一时刻，可以执行多个线程。

### 1.3 并发与并行

| | 并发（concurrency） | 并行（parallelism） |
| --- | --- | --- |
| 定义 | 同一时刻，多个任务**交替执行**，造成“貌似同时”的错觉 | 同一时刻，多个任务**真正同时执行** |
| 硬件 | 单核 CPU 实现的多任务就是并发 | 多核 CPU 才能实现 |
| 关系 | 二者可以同时存在：多核 CPU 上任务数多于核数时，既有并行又有并发 | |

### 1.4 获取 CPU 数量

```java
Runtime runtime = Runtime.getRuntime();   // 单例，获取运行时对象
int cpuNums = runtime.availableProcessors(); // 当前 JVM 可用的处理器（逻辑核）数
System.out.println("当前有cpu 个数=" + cpuNums);
```

注意：`availableProcessors()` 返回的是**逻辑处理器数**（开启超线程时通常是物理核数的 2 倍），不是 CPU 芯片数量。

示例代码：`CpuNum.java`

---

## 二、创建线程的两种方式

Java 中创建线程有两种基本方式（本章内容）：

1. 继承 `Thread` 类，重写 `run` 方法；
2. 实现 `Runnable` 接口，重写 `run` 方法。

类关系（见 `Thread.uml`）：`Runnable` 是一个 `@FunctionalInterface`，只有一个抽象方法 `void run()`；`Thread` 类本身 **实现了 `Runnable` 接口**。

```
FunctionalInterface (注解)
        ▲
    Runnable  ── void run()
        ▲ implements
     Thread   ── start() / start0() / run() / ...
```

### 2.1 方式一：继承 Thread 类

**语法**

```java
class Cat extends Thread {
    int times = 0;
    @Override
    public void run() {               // 重写 run，写自己的业务代码
        while (true) {
            System.out.println("喵喵, 我是小猫咪" + (++times)
                    + " 线程名=" + Thread.currentThread().getName());
            try {
                Thread.sleep(1000);   // 休眠 1 秒（IDEA 中 ctrl+alt+t 快速包 try-catch）
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            if (times == 80) break;   // 退出循环 → run 结束 → 线程结束
        }
    }
}

// 使用
Cat cat = new Cat();
cat.start();    // 启动线程，最终会执行 cat 的 run 方法
for (int i = 0; i < 60; i++) {
    System.out.println("主线程 i=" + i);
    Thread.sleep(1000);
}
```

**使用细节**

1. 一个类继承了 `Thread`，这个类就可以当作线程使用。
2. 重写 `run` 方法写业务逻辑。`Thread` 类的 `run` 方法其实是实现了 `Runnable` 接口的 `run`：
   ```java
   @Override
   public void run() {
       if (target != null) {   // target 是构造时传入的 Runnable
           target.run();
       }
   }
   ```
3. 当 main 线程启动一个子线程 `Thread-0` 后，**主线程不会阻塞，会继续往下执行**，此时主线程和子线程**交替执行**。
4. 子线程默认名为 `Thread-0`、`Thread-1`……；主线程名为 `main`。用 `Thread.currentThread().getName()` 获取当前正在执行的线程名。
5. `run` 方法执行完毕，线程就结束了。

**底层原理：为什么调用 `start()` 而不是 `run()`？**

`start()` 的源码（JDK 8，老师课上简化后的核心）：

```java
// (1)
public synchronized void start() {
    // 实际源码还会检查 threadStatus != 0 时抛出 IllegalThreadStateException
    start0();
}
// (2) start0 是本地方法，由 JVM 调用，底层是 C/C++ 实现
// 真正实现多线程效果的是 start0()，而不是 run()
private native void start0();
```

执行流程：

```
cat.start()
   └─> start0()   (native，JVM 创建一个新的操作系统线程)
          └─> 线程进入可运行状态，具体什么时候执行由 CPU 调度决定
                 └─> 被调度后，在新线程中回调 cat.run()
```

对比：

| 调用方式 | 是否创建新线程 | 执行线程 | 效果 |
| --- | --- | --- | --- |
| `cat.start()` | 是 | 新线程 `Thread-0` | main 继续往下执行，两个线程交替运行 |
| `cat.run()` | 否 | 当前线程 `main` | `run` 只是一个**普通方法**，会把 `run` 执行完毕才继续向下执行（串行），打印的线程名是 `main` |

**易错点**

- `start()` 调用后线程**不一定立即执行**，只是变成可运行状态，由 CPU 统一调度。
- 同一个线程对象**只能 `start()` 一次**，再次调用会抛出 `IllegalThreadStateException`。

示例代码：`threaduse/Thread01.java`

### 2.2 方式二：实现 Runnable 接口

**为什么需要**：Java 是单继承的，如果一个类已经继承了某个父类（如 `class Tiger extends Animal`），就无法再继承 `Thread`，此时通过实现 `Runnable` 接口来创建线程。

**语法**

```java
class Dog implements Runnable {   // 实现 Runnable
    int count = 0;
    @Override
    public void run() {           // 普通方法
        while (true) {
            System.out.println("小狗汪汪叫..hi" + (++count) + Thread.currentThread().getName());
            try { Thread.sleep(1000); } catch (InterruptedException e) { e.printStackTrace(); }
            if (count == 10) break;
        }
    }
}

Dog dog = new Dog();
// dog.start();  // 错误！Runnable 中没有 start 方法
Thread thread = new Thread(dog);  // 把实现了 Runnable 的对象放入 Thread
thread.start();
```

**细节**

1. `Runnable` 接口只有 `run()`，**没有 `start()`**，所以不能直接 `dog.start()`。
2. 必须创建 `Thread` 对象，把 `Runnable` 实现类对象作为构造参数传入，再调用 `thread.start()`。
3. 这里底层使用了**设计模式中的代理模式（静态代理）**：`Thread` 是代理类，`Dog` 是被代理的目标对象。

**底层原理：用 ThreadProxy 模拟 Thread 的静态代理**

```java
// 线程代理类，模拟了一个极简的 Thread 类
class ThreadProxy implements Runnable {
    private Runnable target = null;   // 属性，类型是 Runnable

    public ThreadProxy(Runnable target) { this.target = target; }

    @Override
    public void run() {
        if (target != null) {
            target.run();             // 动态绑定（运行类型 Tiger）
        }
    }

    public void start() { start0(); } // 真正实现多线程的方法
    public void start0() { run(); }   // 模拟：真实的 start0 是 native 的，会新开线程再回调 run
}

class Tiger extends Animal implements Runnable {
    public void run() { System.out.println("老虎嗷嗷叫...."); }
}

Tiger tiger = new Tiger();
ThreadProxy threadProxy = new ThreadProxy(tiger);
threadProxy.start();   // start → start0 → run → target.run()（即 tiger.run()）
```

调用链：`thread.start()` → `start0()`（native 新建线程）→ `Thread.run()` → `target.run()` → 动态绑定执行 `Dog/Tiger` 的 `run()`。

注意：这个模拟类中的 `start0()` 只是普通地调用了 `run()`，**并没有真正创建线程**，只是为了说明代理的调用关系。

示例代码：`threaduse/Thread02.java`

### 2.3 多个子线程案例

main 线程启动两个子线程：一个每隔 1 秒输出 `hello,world`，一个每隔 1 秒输出 `hi`，各自计数到一定次数后退出。

```java
Thread thread1 = new Thread(new T1());
Thread thread2 = new Thread(new T2());
thread1.start();
thread2.start();
```

结论：多个线程之间各自独立执行、交替输出；main 线程启动完子线程就结束了，但进程要等两个子线程都结束才退出。

示例代码：`threaduse/Thread03.java`

### 2.4 继承 Thread vs 实现 Runnable

| 对比项 | 继承 `Thread` | 实现 `Runnable` |
| --- | --- | --- |
| 本质 | 从 JDK 设计看没有本质区别：`Thread` 本身就实现了 `Runnable` 接口 | 同左 |
| 继承限制 | 受单继承限制，不能再继承其他类 | **避免了单继承的限制** |
| 启动方式 | `new Cat().start()` | `new Thread(dog).start()` |
| 资源共享 | 每个线程是独立对象，共享数据需要 `static` | **适合多个线程共享同一个资源**：`T t = new T(); new Thread(t).start(); new Thread(t).start();` 两个线程操作同一个 `t` |
| 推荐 | | **建议使用 `Runnable`** |

---

## 三、多线程售票问题（线程安全问题的引出）

**需求**：模拟三个售票窗口同时售票，共 100 张。

两种写法：

```java
// 方式一：继承 Thread，票数用 static 共享
class SellTicket01 extends Thread {
    private static int ticketNum = 100;   // 让多个线程共享 ticketNum
    public void run() {
        while (true) {
            if (ticketNum <= 0) { System.out.println("售票结束..."); break; }
            try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
            System.out.println("窗口 " + Thread.currentThread().getName()
                    + " 售出一张票 剩余票数=" + (--ticketNum));
        }
    }
}
new SellTicket01().start(); new SellTicket01().start(); new SellTicket01().start();

// 方式二：实现 Runnable，三个 Thread 共享同一个对象
SellTicket02 sellTicket02 = new SellTicket02();   // 普通成员 ticketNum = 100
new Thread(sellTicket02).start();
new Thread(sellTicket02).start();
new Thread(sellTicket02).start();
```

**问题**：两种方式都会出现 **超卖**（剩余票数出现 0、-1、-2）和**重复卖票**。

**原因分析**（以剩 1 张票为例）：

```
ticketNum = 1
线程A: 判断 1 <= 0 ? 否 → 进入 sleep
线程B: 判断 1 <= 0 ? 否 → 进入 sleep    (A 还没来得及 --)
线程C: 判断 1 <= 0 ? 否 → 进入 sleep
A 醒来: --ticketNum → 0
B 醒来: --ticketNum → -1
C 醒来: --ticketNum → -2      ← 超卖
```

“判断 + 修改” 不是一个原子操作，多个线程同时操作共享数据时，一个线程判断后、修改前被其他线程插入，就产生了数据错乱。此外 `--ticketNum` 本身也不是原子操作（读-改-写三步），会导致重复卖同一张票。解决方法见第八节 **线程同步 `synchronized`**。

示例代码：`ticket/SellTicket.java`

---

## 四、通知线程退出

**概念**：线程的 `run` 方法执行完毕，线程自动退出。如果希望**由其他线程（如 main）来控制某个线程终止**，可以使用**变量控制 `run` 方法退出**的方式，称为“通知方式”。

```java
class T extends Thread {
    private int count = 0;
    private boolean loop = true;          // 控制变量
    public void run() {
        while (loop) {
            try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
            System.out.println("T 运行中...." + (++count));
        }
    }
    public void setLoop(boolean loop) { this.loop = loop; }   // 对外提供修改入口
}

T t1 = new T();
t1.start();
Thread.sleep(10 * 1000);   // 主线程休眠 10 秒
t1.setLoop(false);         // 通知 t1 退出：loop=false → while 结束 → run 结束 → 线程终止
```

**细节**

1. main 要控制 t1 终止，必须能修改 `loop` → 提供 `setLoop` 方法（或持有对象引用）。
2. 这是一种“协作式”终止：只是通知，真正的退出由线程自己在下一次检查条件时完成。
3. 不要使用已废弃的 `stop()` 强行终止线程（不安全）。
4. 补充（课外知识）：严格来说，一个线程修改普通变量对另一个线程不保证立即可见，生产代码中控制变量通常用 `volatile boolean`。本例中循环里有 `sleep`/`println`，实际运行通常能正常退出。

示例代码：`exit_/ThreadExit_.java`

---

## 五、线程常用方法

### 5.1 方法一览

| 方法 | 类型 | 作用 |
| --- | --- | --- |
| `setName(String)` | 实例 | 设置线程名称，使之与参数 `name` 相同 |
| `getName()` | 实例 | 返回线程名称 |
| `start()` | 实例 | 使线程开始执行；JVM 底层调用 `start0()` |
| `run()` | 实例 | 调用线程对象的 `run` 方法（普通方法调用） |
| `setPriority(int)` | 实例 | 更改线程优先级 |
| `getPriority()` | 实例 | 获取线程优先级 |
| `sleep(long ms)` | **静态** | 让**当前正在执行的线程**休眠（暂停执行）指定毫秒 |
| `interrupt()` | 实例 | 中断线程 |
| `yield()` | **静态** | 线程礼让：让出 CPU，让其他线程执行 |
| `join()` | 实例 | 线程插队：插队的线程一旦插队成功，必先执行完它的所有任务 |
| `setDaemon(boolean)` | 实例 | 设为守护线程 |
| `getState()` | 实例 | 获取线程状态 |
| `Thread.currentThread()` | **静态** | 获取当前正在执行的线程对象 |

### 5.2 第一组：setName / setPriority / sleep / interrupt

```java
T t = new T();
t.setName("老韩");
t.setPriority(Thread.MIN_PRIORITY);  // 1
t.start();

for (int i = 0; i < 5; i++) {        // 主线程打印 5 次 hi
    Thread.sleep(1000);
    System.out.println("hi " + i);
}
System.out.println(t.getName() + " 线程的优先级 =" + t.getPriority()); // 1
t.interrupt();   // 中断 t 线程的休眠

class T extends Thread {
    public void run() {
        while (true) {
            for (int i = 0; i < 100; i++)
                System.out.println(Thread.currentThread().getName() + "  吃包子~~~~" + i);
            try {
                System.out.println(Thread.currentThread().getName() + " 休眠中~~~");
                Thread.sleep(20000);   // 休眠 20 秒
            } catch (InterruptedException e) {
                // 当该线程被 interrupt 时，就会 catch 到一个 InterruptedException，可以加入自己的业务代码
                System.out.println(Thread.currentThread().getName() + "被 interrupt了");
            }
        }
    }
}
```

执行效果：“老韩”吃 100 个包子后休眠 20 秒；main 在 5 秒后调用 `interrupt()`，“老韩”提前被唤醒，打印“被 interrupt了”，然后继续下一轮吃包子。

**使用细节**

1. `start()` 底层会创建新的线程、调用 `run`；`run` 只是一个简单的方法调用，不会启动新线程。
2. 线程优先级范围：

   | 常量 | 值 |
   | --- | --- |
   | `Thread.MIN_PRIORITY` | 1 |
   | `Thread.NORM_PRIORITY` | 5（默认） |
   | `Thread.MAX_PRIORITY` | 10 |

   优先级只是给调度器的“建议”，**高优先级不保证一定先执行**，依赖操作系统。
3. `interrupt()` 中断线程，但**并没有真正结束线程**，所以一般用于**中断正在休眠（或等待）的线程**：被中断的线程会从 `sleep` 中提前醒来并抛出 `InterruptedException`，至于之后做什么，由 catch 块中的代码决定。
4. `sleep` 是 `Thread` 的**静态方法**，作用于“当前线程”：在哪个线程中调用就让哪个线程休眠。`t.sleep(1000)` 写法虽然能编译，但休眠的仍然是当前线程而不是 `t`。
5. `sleep` 会抛出受检异常 `InterruptedException`，必须处理（在 `run` 中只能 try-catch，因为重写的 `run` 不能声明抛出受检异常）。

示例代码：`method/ThreadMethod01.java`

### 5.3 第二组：yield（礼让）与 join（插队）

| | `yield()` | `join()` |
| --- | --- | --- |
| 含义 | 线程礼让：让出 CPU，让其他线程执行 | 线程插队：`t2.join()` 让 t2 插到当前线程前面 |
| 调用方式 | 静态方法 `Thread.yield()`，作用于当前线程 | 实例方法 `t2.join()`，在**被插队的线程**中调用 |
| 是否一定成功 | **不一定成功**，礼让的时间不确定；CPU 资源充足时一般不会礼让 | **一定成功**：插队成功后必先执行完插队线程的所有任务，当前线程才继续 |
| 当前线程状态 | 仍是 RUNNABLE（可能马上又被调度） | 进入 WAITING（或带超时的 TIMED_WAITING） |

```java
// 主线程（小弟）和子线程（老大）每秒各吃一个包子，共 20 个
// 主线程吃到第 5 个时，让老大先吃完
for (int i = 1; i <= 20; i++) {
    Thread.sleep(1000);
    System.out.println("主线程(小弟) 吃了 " + i + " 包子");
    if (i == 5) {
        System.out.println("主线程(小弟) 让 子线程(老大) 先吃");
        t2.join();          // 插队：t2 先执行完毕，main 才继续
        // Thread.yield();  // 礼让：不一定成功
        System.out.println("线程(老大) 吃完了 主线程(小弟) 接着吃..");
    }
}
```

- 用 `join`：输出到“小弟吃了 5 个”后，只有老大在吃，直到老大吃完 20 个，小弟才接着吃第 6 个。
- 用 `yield`：多数情况下两者仍然交替吃，看不出礼让效果。

示例代码：`method/ThreadMethod02.java`

### 5.4 课堂练习：join

**题目**：主线程每隔 1 秒输出 `hi`，共 10 次；当输出到第 5 次 `hi` 后，启动一个子线程（实现 `Runnable`），每隔 1 秒输出 `hello`，等该线程输出 10 次 `hello` 后退出，主线程再继续输出 `hi`，直到主线程结束。

```java
Thread t3 = new Thread(new T3());   // 子线程
for (int i = 1; i <= 10; i++) {
    System.out.println("hi " + i);
    if (i == 5) {                    // 主线程输出了 5 次 hi
        t3.start();                  // 启动子线程输出 hello
        t3.join();                   // 立即将 t3 插入到 main 线程，让 t3 先执行完
    }
    Thread.sleep(1000);
}
```

要点：`join()` 必须在 `start()` 之后调用才有插队效果（未启动的线程调用 `join` 会立即返回）。

示例代码：`method/ThreadMethodExercise.java`

---

## 六、用户线程与守护线程

| | 用户线程 | 守护线程（Daemon） |
| --- | --- | --- |
| 别名 | 工作线程 | 后台线程 |
| 结束条件 | 当线程的任务执行完，或以通知方式结束 | 一般是为工作线程服务的：**当所有用户线程结束，守护线程自动结束** |
| 典型例子 | `main` 线程、我们自己创建的线程（默认） | **垃圾回收机制（GC）** |

```java
MyDaemonThread myDaemonThread = new MyDaemonThread();  // run 中是无限循环
// 希望 main 线程结束后，子线程自动结束 → 设为守护线程
myDaemonThread.setDaemon(true);   // 必须在 start() 之前设置
myDaemonThread.start();

for (int i = 1; i <= 10; i++) {   // main 线程（用户线程）
    System.out.println("宝强在辛苦的工作...");
    Thread.sleep(1000);
}
// main 结束后，JVM 中已无用户线程，守护线程随之终止，程序退出
```

**细节**

1. `setDaemon(true)` **必须在 `start()` 之前调用**，否则抛 `IllegalThreadStateException`。
2. 如果不设为守护线程，`MyDaemonThread` 是无限循环的用户线程，main 结束后程序永远不会退出。
3. 判断依据是“**所有用户线程**都结束”，不是“main 线程结束”。
4. 由守护线程创建的线程默认也是守护线程。

示例代码：`method/ThreadMethod03.java`

---

## 七、线程的生命周期（线程状态）

### 7.1 Thread.State 枚举

JDK 中用枚举 `Thread.State` 表示线程状态，线程在某一时刻只能处于其中一种状态：

| 状态 | 说明 |
| --- | --- |
| `NEW` | 尚未启动的线程（`new` 之后、`start()` 之前） |
| `RUNNABLE` | 在 JVM 中执行的线程（可细分为 **Ready 就绪** 和 **Running 运行中**） |
| `BLOCKED` | 被阻塞、**等待监视器锁**的线程（等待进入 `synchronized` 块/方法） |
| `WAITING` | 无限期等待另一个线程执行特定操作（`wait()`、`join()`、`LockSupport.park()`） |
| `TIMED_WAITING` | 在指定等待时间内等待（`sleep(ms)`、`wait(ms)`、`join(ms)` 等） |
| `TERMINATED` | 已退出的线程 |

“线程七种状态”的说法：官方枚举是 **6 个**，课程中把 `RUNNABLE` 拆成 **Ready（就绪）** 和 **Running（运行）** 两个子状态，于是一共 7 种。

### 7.2 状态转换图

```
                         start()
   NEW (新建) ─────────────────────────┐
                                       ▼
            ┌───────────────── RUNNABLE（可运行）─────────────────┐
            │                                                    │
            │   Ready（就绪） ──被调度器选中──▶ Running（运行中）   │
            │        ▲  ◀──yield() / 时间片用完──      │          │
            └────────┼─────────────────────────────────┼──────────┘
                     │                                 │
      回到 RUNNABLE  │                                 │  进入等待/阻塞
   ┌─────────────────┴──────────┐        ┌─────────────┴──────────────────────────┐
   │ 获得锁                      │        │ 等待进入 synchronized（锁被占用）       │──▶ BLOCKED
   │ notify/notifyAll/unpark    │        │ wait() / join() / LockSupport.park()   │──▶ WAITING
   │ 被 join 的线程结束          │        │ sleep(ms) / wait(ms) / join(ms)        │──▶ TIMED_WAITING
   │ 超时时间到 / 被 interrupt   │        └────────────────────────────────────────┘
   └────────────────────────────┘
                                       Running ──run() 执行完毕/异常结束──▶ TERMINATED（终止）
```

文字版转换规则：

1. `NEW` --`start()`--> `RUNNABLE`（Ready）。
2. `Ready` --被调度器选中--> `Running`；`Running` --`yield()` 或时间片用完--> `Ready`。
3. `Running` --等待进入 `synchronized` 块/方法（锁被别人持有）--> `BLOCKED`；获得锁后 --> `RUNNABLE`。
4. `Running` --`wait()` / `join()` / `LockSupport.park()`--> `WAITING`；`notify()`/`notifyAll()`/被 join 的线程结束/`unpark()` --> `RUNNABLE`。
5. `Running` --`sleep(time)` / `wait(time)` / `join(time)` / `parkNanos` / `parkUntil`--> `TIMED_WAITING`；时间结束或被唤醒 --> `RUNNABLE`。
6. `run()` 执行完毕（或异常终止）--> `TERMINATED`。

### 7.3 代码观察线程状态

```java
T t = new T();   // run 中每秒打印一次 hi，共 10 次
System.out.println(t.getName() + " 状态 " + t.getState());   // NEW
t.start();
while (Thread.State.TERMINATED != t.getState()) {
    System.out.println(t.getName() + " 状态 " + t.getState()); // 大多为 TIMED_WAITING（sleep 中），偶尔 RUNNABLE
    Thread.sleep(500);
}
System.out.println(t.getName() + " 状态 " + t.getState());   // TERMINATED
```

输出示意：

```
Thread-0 状态 NEW
Thread-0 状态 RUNNABLE
hi 0
Thread-0 状态 TIMED_WAITING
Thread-0 状态 TIMED_WAITING
hi 1
...
Thread-0 状态 TERMINATED
```

**易错点**

- `RUNNABLE` 不代表正在 CPU 上运行，也可能在就绪队列中等待调度。
- `sleep` 中的线程是 `TIMED_WAITING`，不是 `BLOCKED`；`BLOCKED` 专指等待 `synchronized` 锁。

示例代码：`state_/ThreadState_.java`

---

## 八、线程同步：synchronized

### 8.1 线程同步机制

1. 在多线程编程中，一些敏感数据不允许被多个线程同时访问，此时就使用同步访问技术，保证数据在**任何同一时刻，最多有一个线程访问**，以保证数据的完整性。
2. 也可以这样理解：线程同步，即当有一个线程在对内存进行操作时，其他线程都不可以对这个内存地址进行操作，直到该线程完成操作，其他线程才能对该内存地址进行操作。

### 8.2 两种同步方式

```java
// 1. 同步代码块
synchronized (对象) {   // 得到对象的锁，才能操作同步代码
    // 需要被同步的代码
}

// 2. 同步方法：synchronized 放在方法声明中，表示整个方法为同步方法
public synchronized void m(String name) {
    // 需要被同步的代码
}
```

### 8.3 用同步解决售票问题

```java
class SellTicket03 implements Runnable {
    private int ticketNum = 100;     // 让多个线程共享 ticketNum
    private boolean loop = true;     // 控制 run 方法的变量
    Object object = new Object();

    public /*synchronized*/ void sell() {   // 同一时刻只能有一个线程执行同步部分
        synchronized (/*this*/ object) {     // 锁 this 或同一个 object 都可以
            if (ticketNum <= 0) {
                System.out.println("售票结束...");
                loop = false;
                return;
            }
            try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
            System.out.println("窗口 " + Thread.currentThread().getName()
                    + " 售出一张票 剩余票数=" + (--ticketNum));
        }
    }

    @Override
    public void run() {
        while (loop) {
            sell();
        }
    }
}

SellTicket03 st = new SellTicket03();
new Thread(st).start();   // 三个线程共享同一个 st 对象 → this / object 是同一把锁
new Thread(st).start();
new Thread(st).start();
```

关键点：把“判断余量 + 卖票（--）”这一整段放进同步区，使其成为原子操作，就不会再出现超卖。

示例代码：`syn/SellTicket.java`

### 8.4 互斥锁

**基本介绍**

1. Java 中引入了对象互斥锁的概念，来保证共享数据操作的完整性。
2. **每个对象都对应一个可称为“互斥锁”的标记**，这个标记用来保证在任一时刻，只能有一个线程访问该对象。
3. 关键字 `synchronized` 来与对象的互斥锁联系。当某个对象用 `synchronized` 修饰时，表明该对象在任一时刻只能由一个线程访问。
4. 同步的局限性：导致程序的**执行效率降低**。
5. 同步方法（**非静态的**）的锁可以是 **`this`**，也可以是**其他对象（要求是同一个对象）**。
6. 同步方法（**静态的**）的锁为**当前类本身**，即 `类名.class`。

**静态与非静态的锁对象**

```java
// 非静态同步方法：锁在 this 对象
public synchronized void sell() { }
// 等价于在方法体内
public void sell() {
    synchronized (this) { }      // 也可以 synchronized (object)，只要多个线程用的是同一个 object
}

// 静态同步方法：锁加在 SellTicket03.class 上
public synchronized static void m1() { }
// 静态方法中实现同步代码块，必须用 类名.class（静态方法里没有 this）
public static void m2() {
    synchronized (SellTicket03.class) {
        System.out.println("m2");
    }
}
```

| 写法 | 锁对象 |
| --- | --- |
| `public synchronized void m()` | `this` |
| `synchronized (this) { }` | `this` |
| `synchronized (obj) { }` | `obj`（必须多个线程共享同一个 obj） |
| `public static synchronized void m()` | `当前类.class` |
| 静态方法中 `synchronized (类名.class) { }` | `类名.class` |

**注意事项和细节**

1. 同步方法如果没有使用 `static` 修饰：默认锁对象为 `this`。
2. 如果方法使用 `static` 修饰，默认锁对象：`当前类.class`。
3. 实现的落地步骤：
   - 需要先分析上锁的代码（哪些代码操作了共享数据）；
   - 选择同步代码块或同步方法；
   - **要求多个线程的锁对象为同一个即可！**
4. 同步代码块的范围比同步方法小，执行效率更高，**优先使用同步代码块**（同步范围越小越好）。
5. `this` 对象锁是**非公平锁**：锁释放后，哪个等待线程抢到锁是不确定的（作业二注释）。

**易错点（经典）：继承 Thread 方式锁 this 无效**

```java
class SellTicket01 extends Thread {
    private static int ticketNum = 100;
    public void run() {
        synchronized (this) { ... }   // 错误！
    }
}
new SellTicket01().start();  // 3 个不同的 SellTicket01 对象
new SellTicket01().start();  // 每个线程的 this 都不同 → 不是同一把锁 → 锁不住
new SellTicket01().start();
```

解决：锁一个所有线程共享的对象，例如 `static Object lock = new Object()` 或 `SellTicket01.class`。

### 8.5 同步代码执行流程（作业二注释中的讲解）

1. 多个线程执行到 `synchronized (this)` 时，就会去**争夺 `this` 对象锁**；
2. 哪个线程争夺到（获取）`this` 对象锁，就执行 `synchronized` 代码块，执行完后会**释放** `this` 对象锁；
3. 争夺不到 `this` 对象锁的线程就进入 **`BLOCKED`**，准备继续争夺；
4. `this` 对象锁是非公平锁。

---

## 九、线程的死锁

**概念**：多个线程都占用了对方的锁资源，但不肯相让，导致了死锁。在编程中一定要避免死锁的发生。

生活类比：妈妈说“你先完成作业，才让你玩手机”；小明说“你先让我玩手机，我才完成作业”。

```java
class DeadLockDemo extends Thread {
    static Object o1 = new Object();   // 保证多线程共享同一个对象，这里使用 static
    static Object o2 = new Object();
    boolean flag;

    public DeadLockDemo(boolean flag) { this.flag = flag; }

    @Override
    public void run() {
        if (flag) {
            synchronized (o1) {        // A 先持有 o1
                System.out.println(Thread.currentThread().getName() + " 进入1");
                synchronized (o2) {    // 再尝试获取 o2
                    System.out.println(Thread.currentThread().getName() + " 进入2");
                }
            }
        } else {
            synchronized (o2) {        // B 先持有 o2
                System.out.println(Thread.currentThread().getName() + " 进入3");
                synchronized (o1) {    // 再尝试获取 o1
                    System.out.println(Thread.currentThread().getName() + " 进入4");
                }
            }
        }
    }
}

DeadLockDemo A = new DeadLockDemo(true);  A.setName("A线程");
DeadLockDemo B = new DeadLockDemo(false); B.setName("B线程");
A.start(); B.start();
```

**执行流程分析**

1. `flag` 为 `true` 时，线程 A 先得到/持有 `o1` 对象锁，然后尝试去获取 `o2` 对象锁；
2. 如果线程 A 得不到 `o2` 对象锁，就会 `BLOCKED`；
3. `flag` 为 `false` 时，线程 B 先得到/持有 `o2` 对象锁，然后尝试去获取 `o1` 对象锁；
4. 如果线程 B 得不到 `o1` 对象锁，就会 `BLOCKED`；
5. 两者互相等待对方释放锁 → 死锁。典型输出只有 `A线程 进入1`、`B线程 进入3`，然后程序卡住不退出。

**注意**

- `o1`、`o2` 用 `static` 修饰，是为了让两个线程对象共享同一把锁；否则各锁各的，不会死锁。
- 死锁不是每次必现（取决于调度时机），但只要存在“交叉加锁”就有风险。
- 避免方式（补充）：多个线程**按相同顺序**获取锁；减少嵌套加锁；缩小同步范围。

示例代码：`syn/DeadLock_.java`

---

## 十、释放锁与不释放锁

### 10.1 会释放锁的操作

1. 当前线程的**同步方法、同步代码块执行结束**。例：上厕所，完事出来。
2. 当前线程在同步代码块、同步方法中遇到 **`break`、`return`**。例：没有正常地完事，经理叫他修改 bug，不得已出来。
3. 当前线程在同步代码块、同步方法中出现了**未处理的 `Error` 或 `Exception`**，导致异常结束。例：没有正常地完事，发现忘带纸，不得已出来。
4. 当前线程在同步代码块、同步方法中执行了线程对象（锁对象）的 **`wait()`** 方法，当前线程暂停，并释放锁。例：没有正常完事，觉得需要酝酿下，所以出来等会再进去。

### 10.2 不会释放锁的操作

1. 线程执行同步代码块或同步方法时，程序调用 **`Thread.sleep()`、`Thread.yield()`** 方法暂停当前线程的执行，**不会释放锁**。例：上厕所，太困了，在坑位上眯了一会。
2. 线程执行同步代码块时，其他线程调用了该线程的 **`suspend()`** 方法将该线程挂起，该线程**不会释放锁**。

提示：应尽量避免使用 `suspend()` 和 `resume()` 来控制线程，这两个方法已经**过时（不推荐使用）**。

| 操作 | 是否释放锁 |
| --- | --- |
| 同步代码执行完毕 / `break` / `return` | 释放 |
| 未处理的异常导致退出同步代码 | 释放 |
| 锁对象调用 `wait()` | 释放 |
| `Thread.sleep()` | **不释放** |
| `Thread.yield()` | **不释放** |
| `suspend()` 挂起 | **不释放** |

**面试题：`sleep()` 和 `wait()` 的区别？**

| | `sleep()` | `wait()` |
| --- | --- | --- |
| 所属 | `Thread` 的静态方法 | `Object` 的实例方法 |
| 锁 | 不释放锁 | 释放锁 |
| 使用位置 | 任何地方 | 必须在同步代码中由锁对象调用，否则抛 `IllegalMonitorStateException` |
| 唤醒 | 时间到或被 `interrupt` | `notify()`/`notifyAll()`、超时或被中断 |

---

## 十一、本章作业

### 作业一：键盘输入 Q 让另一个线程退出

**题目**：

1. 在 `main` 方法中启动两个线程；
2. 第 1 个线程循环随机打印 100 以内的整数；
3. 直到第 2 个线程从键盘读取了 “Q” 命令。

**实现思路**

- 线程 A：`while (loop)` 中每隔 1 秒打印 `(int)(Math.random() * 100 + 1)`，提供 `setLoop` 方法 —— 即第四节的**通知方式**退出。
- 线程 B：持有 A 的引用（**构造器中直接传入 A 对象**），循环用 `Scanner` 读取输入，读到 `Q` 时调用 `a.setLoop(false)` 通知 A 退出，自身 `break` 退出。

```java
A a = new A();
B b = new B(a);   // 一定要注意：把 a 传给 b，b 才能控制 a
a.start();
b.start();

// B 的 run
while (true) {
    System.out.println("请输入你指令(Q)表示退出:");
    char key = scanner.next().toUpperCase().charAt(0);  // 转大写，q/Q 都可以
    if (key == 'Q') {
        a.setLoop(false);                  // 以通知的方式结束 a 线程
        System.out.println("b线程退出.");
        break;
    }
}
```

示例代码：`homework/Homework01.java`

### 作业二：两个用户同时取款

**题目**：

1. 有 2 个用户分别从同一张卡上取钱（总额 10000）；
2. 每次都取 1000，当余额不足时就不能取款了；
3. 不能出现超取现象 → 线程同步问题。

**实现思路**

1. 涉及多个线程共享资源（同一张卡的余额），所以使用**实现 `Runnable`** 的方式：一个 `T` 对象、两个 `Thread`。
2. 把“判断余额 + 扣款”放进 `synchronized (this)` 代码块中，保证原子性。
3. 把 `sleep(1000)` 放在同步块**外面**，这样休眠时不占着锁，另一个用户有机会取款（`sleep` 不释放锁，放在里面会导致一个线程长时间独占）。

```java
class T implements Runnable {
    private int money = 10000;
    public void run() {
        while (true) {
            synchronized (this) {   // 两个线程共享同一个 T 对象，this 是同一把锁
                if (money < 1000) {
                    System.out.println("余额不足");
                    break;          // break 也会释放锁
                }
                money -= 1000;
                System.out.println(Thread.currentThread().getName()
                        + " 取出了1000 当前余额=" + money);
            }
            try { Thread.sleep(1000); } catch (InterruptedException e) { e.printStackTrace(); }
        }
    }
}

T t = new T();
Thread thread1 = new Thread(t); thread1.setName("t1");
Thread thread2 = new Thread(t); thread2.setName("t2");
thread1.start(); thread2.start();
```

结果：t1、t2 交替（顺序不固定）取款，余额 9000 → 0，然后两个线程都打印“余额不足”退出，不会出现负数。

示例代码：`homework/Homework02.java`

---

## 本章重点回顾

- [ ] 能说清程序 / 进程 / 线程的区别，并发与并行的区别；会用 `Runtime.getRuntime().availableProcessors()` 获取逻辑核数。
- [ ] 掌握两种创建线程方式：继承 `Thread`、实现 `Runnable`（推荐，避免单继承、便于共享资源）。
- [ ] 理解 `start()` → `start0()`（native）才真正创建线程；直接调用 `run()` 只是普通方法调用，在当前线程串行执行。
- [ ] 理解 `Thread` 对 `Runnable` 的静态代理：`Thread.run()` 中调用 `target.run()`。
- [ ] 同一线程对象只能 `start()` 一次。
- [ ] 能分析售票超卖的原因（“判断+修改”非原子）。
- [ ] 会用控制变量 + setter “通知”线程退出。
- [ ] 常用方法：`setName/getName`、`setPriority`（1~10，默认 5）、`sleep`（静态、作用于当前线程）、`interrupt`（中断休眠，不结束线程）、`yield`（礼让不一定成功）、`join`（插队一定成功）。
- [ ] 守护线程：`setDaemon(true)` 必须在 `start()` 前；所有用户线程结束时守护线程自动结束；GC 是守护线程。
- [ ] 线程状态：6 个枚举值（RUNNABLE 细分 Ready/Running 即“7 种”），能画出转换图；`BLOCKED` 是等锁，`sleep` 是 `TIMED_WAITING`。
- [ ] `synchronized` 同步代码块与同步方法；非静态同步方法锁 `this`，静态同步方法锁 `类.class`；**多个线程必须使用同一把锁**；继承 `Thread` 方式锁 `this` 无效。
- [ ] 优先使用同步代码块，同步范围越小效率越高。
- [ ] 死锁的成因（交叉持有、互相等待），能写出死锁示例。
- [ ] 释放锁：执行完、`break/return`、未处理异常、`wait()`；不释放锁：`sleep()`、`yield()`、`suspend()`。
