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

## 面试重点

> 本模块按主题整理第 17 章相关的常见面试题，不局限于课程源码，部分内容（`Callable`、线程池、`volatile`、CAS、`ThreadLocal`、锁升级等）属于课程之后的 JUC 进阶知识，但面试中几乎必问，提前建立印象。标注：【高频】几乎必问；【中频】常见追问。

### 一、基础概念

### Q1：进程和线程有什么区别？【高频】

- **进程**是操作系统**资源分配**的基本单位，拥有独立的地址空间（代码、数据、堆、文件句柄等）；**线程**是 CPU **调度执行**的基本单位，是进程内的一条执行路径。
- 同一进程内的多个线程**共享**进程的堆和方法区（JDK 8+ 为元空间），但每个线程有**私有**的程序计数器、虚拟机栈、本地方法栈。
- 开销：创建/切换进程代价大（要切换地址空间）；线程更轻量，但共享数据带来线程安全问题。
- 健壮性：一个进程崩溃一般不影响其他进程；一个线程出问题（如 OOM 导致 JVM 退出）可能拖垮整个进程。
- 一个 Java 程序运行起来就是一个 JVM 进程，里面至少有 `main` 线程以及 GC 等后台线程。详见上文第一节 1.1。

### Q2：并发和并行的区别？【中频】

| | 并发（Concurrency） | 并行（Parallelism） |
| --- | --- | --- |
| 含义 | 同一**时间段**内多个任务交替执行 | 同一**时刻**多个任务同时执行 |
| 硬件 | 单核即可（时间片轮转造成“同时”的错觉） | 需要多核 CPU |
| 关注点 | 任务的结构与协调（共享资源、同步） | 执行效率（真正同时计算） |

多核机器上通常是并发与并行同时存在。详见上文第一节 1.3。

### Q3：什么是线程安全？导致线程不安全的根源是什么？【高频】

- **线程安全**：多个线程同时访问某个对象/方法时，无论调度顺序如何，也无需调用方额外同步，都能得到正确的结果。
- 并发编程的三大特性，破坏任意一个都可能导致线程不安全：

  | 特性 | 含义 | 问题来源 | 保障手段 |
  | --- | --- | --- | --- |
  | 原子性 | 一组操作要么全部执行，要么都不执行，中间不被打断 | 线程切换（如 `i++` 是读-改-写三步） | `synchronized`、`Lock`、原子类 |
  | 可见性 | 一个线程修改了共享变量，其他线程能立即看到 | CPU 缓存 / 工作内存 | `volatile`、`synchronized`、`Lock`、`final` |
  | 有序性 | 程序按代码顺序执行 | 编译器和 CPU 的指令重排序 | `volatile`、`synchronized`、happens-before 规则 |

- 上文第三节售票超卖就是“判断余票 + 卖票”非原子导致的。
- 常见的线程安全手段：互斥同步（加锁）、非阻塞同步（CAS）、无同步方案（不共享：局部变量、`ThreadLocal`；不可变对象：`String`、`final`）。

### 二、线程的创建与启动

### Q4：创建线程有哪几种方式？【高频】

1. **继承 `Thread`**，重写 `run()`；
2. **实现 `Runnable`**，传给 `new Thread(runnable)`（JDK 8 起可写成 Lambda）；
3. **实现 `Callable<V>` + `FutureTask`**：有返回值、能抛受检异常；
4. **线程池**（`ExecutorService`）：`execute(Runnable)` / `submit(Callable)`，实际开发首选。
5. （JDK 21 起）**虚拟线程**：`Thread.ofVirtual().start(r)`、`Executors.newVirtualThreadPerTaskExecutor()`。

```java
// Callable + FutureTask
FutureTask<Integer> task = new FutureTask<>(() -> 1 + 1);
new Thread(task).start();
Integer result = task.get();   // 阻塞直到拿到结果

// 线程池
ExecutorService pool = Executors.newFixedThreadPool(2); // 演示用，生产不推荐，见 Q30
Future<Integer> f = pool.submit(() -> 42);
pool.shutdown();
```

追问“本质上有几种”：**真正创建线程的只有 `new Thread(...).start()` 一种**，其余方式只是提供“要执行的任务”（`Runnable`/`Callable`），`FutureTask` 本身就实现了 `Runnable`，线程池内部也是 `new Thread` 来执行任务。继承 `Thread` vs 实现 `Runnable` 的对比详见上文第二节 2.4。

### Q5：`Runnable` 和 `Callable` 有什么区别？【高频】

| | `Runnable` | `Callable<V>` |
| --- | --- | --- |
| 方法 | `void run()` | `V call() throws Exception` |
| 返回值 | 无 | 有，通过 `Future.get()` 获取 |
| 受检异常 | 不能抛出，只能内部 try-catch | 可以抛出，`get()` 时包装成 `ExecutionException` |
| 使用 | `new Thread(r)`、`execute`、`submit` | 不能直接传给 `Thread`，需包装成 `FutureTask` 或交给线程池 `submit` |

`Future.get()` 会阻塞当前线程，可用 `get(timeout, unit)` 设置超时；JDK 8 的 `CompletableFuture` 支持异步回调与组合，避免阻塞等待。

### Q6：`start()` 和 `run()` 的区别？【高频】

- `start()`：启动一个新线程，JVM 调用 native 的 `start0()` 创建线程，线程进入就绪态，**由新线程**在获得 CPU 后执行 `run()`；`start()` 本身立即返回。
- `run()`：只是一个普通方法，直接调用时**在当前线程中同步执行**，不会创建新线程。
- 详见上文第二节 2.1 的源码分析。

### Q7：同一个线程对象调用两次 `start()` 会怎样？【中频】

抛出 `IllegalThreadStateException`。`start()` 内部检查线程状态 `threadStatus != 0`（不是 `NEW`）就抛异常；线程一旦启动就不能再回到 `NEW`，执行结束后也不能“重启”，需要重新 `new` 一个 `Thread`。

### 三、线程状态与常用方法

### Q8：线程有哪些状态？如何转换？【高频】

`Thread.State` 共 6 种：`NEW`、`RUNNABLE`（含操作系统层面的 Ready 和 Running）、`BLOCKED`、`WAITING`、`TIMED_WAITING`、`TERMINATED`。

| 转换 | 触发方式 |
| --- | --- |
| NEW → RUNNABLE | `start()` |
| RUNNABLE → BLOCKED | 竞争 `synchronized` 锁失败 |
| BLOCKED → RUNNABLE | 获得锁 |
| RUNNABLE → WAITING | `Object.wait()`、`Thread.join()`、`LockSupport.park()`（均不带超时） |
| RUNNABLE → TIMED_WAITING | `Thread.sleep(ms)`、`wait(ms)`、`join(ms)`、`LockSupport.parkNanos/parkUntil` |
| WAITING/TIMED_WAITING → RUNNABLE | `notify/notifyAll`、`unpark`、超时、被中断（`wait` 醒来后要重新抢锁，抢不到则进入 BLOCKED） |
| RUNNABLE → TERMINATED | `run()` 正常结束或抛出未捕获异常 |

注意：线程因 **I/O 阻塞**（如 `Scanner` 等待键盘输入）时，Java 层面的状态仍是 `RUNNABLE`。状态转换图详见上文第七节。

### Q9：`BLOCKED` 和 `WAITING` 有什么区别？【中频】

- `BLOCKED`：**被动**的，线程想进入 `synchronized` 块/方法但锁被别人持有，在锁的入口队列（EntryList）中等待，锁释放后自动参与竞争。
- `WAITING`：**主动**的，线程自己调用了 `wait()`/`join()`/`park()`，放弃 CPU（`wait` 还会释放锁），需要等**其他线程显式唤醒**（`notify`/`unpark`）或目标线程结束。
- 另外，`ReentrantLock.lock()` 抢锁失败时底层用 `LockSupport.park()` 挂起，所以线程状态是 `WAITING` 而不是 `BLOCKED`。

### Q10：`sleep()` 和 `wait()` 的区别？【高频】

| | `Thread.sleep(ms)` | `Object.wait()` |
| --- | --- | --- |
| 所属类 | `Thread` 的**静态**方法 | `Object` 的实例方法 |
| 是否释放锁 | **不释放** | **释放**当前对象的锁 |
| 使用前提 | 任何地方都可调用 | 必须在 `synchronized` 中、持有该对象锁，否则抛 `IllegalMonitorStateException` |
| 唤醒方式 | 时间到自动醒来 | `notify/notifyAll`、超时（`wait(ms)`）、被中断 |
| 用途 | 暂停执行 | 线程间协作（如生产者-消费者） |

相同点：都会让出 CPU，都会响应中断并抛出 `InterruptedException`。上文第十节“释放锁与不释放锁”可对照记忆。

### Q11：为什么 `wait()/notify()` 必须在 `synchronized` 中调用？为什么定义在 `Object` 中而不是 `Thread` 中？【高频】

- **必须持有锁**：`wait/notify` 操作的是对象监视器（monitor）的等待队列（WaitSet），调用者必须先拥有这个 monitor，否则抛 `IllegalMonitorStateException`。更深层的原因是避免**丢失唤醒（lost wake-up）**：“检查条件 → wait” 和 “修改条件 → notify” 必须是互斥的，否则可能出现消费者刚检查完条件、还没 `wait`，生产者就已经 `notify` 了，导致消费者永远睡下去。
- **定义在 `Object` 中**：Java 中**任何对象都可以作为锁**，等待/唤醒是“针对某把锁”的操作，等待队列挂在锁对象的 monitor 上，所以放在所有对象的父类 `Object` 中；而一个线程可能持有多把锁，放在 `Thread` 上就无法表达“在哪把锁上等待”。

### Q12：`notify()` 和 `notifyAll()` 的区别？为什么 `wait()` 要放在 `while` 循环中？【中频】

- `notify()` 唤醒该对象 WaitSet 中的**一个**线程（规范规定选择哪个是任意的，不要依赖唤醒顺序）；`notifyAll()` 唤醒**全部**等待线程，它们再竞争锁。
- 一般推荐 `notifyAll()`，`notify()` 可能唤醒了“错误”的线程（例如生产者唤醒了生产者），导致所有线程都在等待。
- 被唤醒的线程**不会立即执行**，要先重新获得锁；而且可能发生**虚假唤醒（spurious wakeup）**，或者被唤醒时条件已被别的线程改掉，所以必须用 `while` 重新检查条件：

```java
synchronized (lock) {
    while (!condition) {   // 不能用 if
        lock.wait();
    }
    // 条件满足，执行业务
}
```

### Q13：`yield()` 和 `join()` 的作用？【中频】

- `Thread.yield()`：静态方法，提示调度器当前线程愿意让出 CPU，线程从 Running 回到 Ready（状态仍是 `RUNNABLE`），**不释放锁**，也**不保证**让出成功（只是一个 hint）。
- `t.join()`：当前线程等待线程 `t` 执行结束后再继续，当前线程进入 `WAITING`（`join(ms)` 为 `TIMED_WAITING`）。传统实现中 `join` 是用 `synchronized` + `wait()` 实现的：循环判断 `t.isAlive()` 并在 `t` 这个对象上 `wait`，`t` 结束时 JVM 会对它调用 `notifyAll`。所以 `join` 会释放的是 `t` 对象的锁，不会释放当前线程持有的其他锁。
- 详见上文第五节 5.3。

### Q14：说说线程的中断（interrupt）机制。【高频】

- 中断是一种**协作式**机制：`t.interrupt()` 只是给线程 `t` 设置一个中断标志位，**不会强制停止线程**，线程是否、何时结束由它自己决定。
- 如果线程正处于 `sleep/wait/join` 等可中断阻塞中，会立即抛出 `InterruptedException`，并且**清除中断标志**（标志被重置为 `false`）。
- 两个查询方法：

  | 方法 | 类型 | 作用对象 | 是否清除标志 |
  | --- | --- | --- | --- |
  | `Thread.interrupted()` | 静态 | **当前线程** | **会清除**（返回后置为 false） |
  | `t.isInterrupted()` | 实例 | 线程 `t` | 不清除 |

- 正确处理 `InterruptedException`：要么继续向上抛，要么在 catch 中**恢复中断标志** `Thread.currentThread().interrupt()`，不要“吞掉”异常，否则上层代码无法感知中断。
- 等待 `synchronized` 锁（`BLOCKED`）的线程**不响应中断**；`ReentrantLock.lockInterruptibly()` 可以响应。
- 上文第五节 5.2 用 `interrupt()` 提前唤醒休眠线程，就是利用了第二条。

### Q15：如何正确地停止一个线程？为什么 `stop()` 被废弃？【高频】

- 正确做法：让 `run()` 方法**自然结束**。
  1. 使用 `volatile boolean` 标志位（上文第四节“通知线程退出”用的就是控制变量，**严格来说该变量应加 `volatile` 保证可见性**，课程示例因循环内有 `sleep` 等原因通常也能停下来，但不能依赖）；
  2. 使用中断：循环条件判断 `!Thread.currentThread().isInterrupted()`，并在 catch `InterruptedException` 时退出或恢复标志。中断还能唤醒正在 `sleep/wait` 的线程，比单纯的标志位响应更及时。
  3. 线程池中用 `shutdown()`（不再接收新任务，执行完已有任务）/ `shutdownNow()`（对工作线程调用 `interrupt()`，并返回未执行的任务）。
- `stop()` 被废弃的原因：它会让线程在**任意位置**抛出 `ThreadDeath` 并**立即释放所有持有的锁**，可能导致被保护的数据处于**不一致状态**（比如转账只扣了款没加款），且无法预知、难以排查。`suspend()/resume()` 被废弃是因为 `suspend` 挂起时**不释放锁**，容易死锁。
- 版本：`stop/suspend/resume` 早在 JDK 1.2 就已标记废弃；**JDK 20 起 `Thread.stop()` 直接抛出 `UnsupportedOperationException`**。

### Q16：什么是守护线程？有什么特点？【中频】

- 守护线程（Daemon）是为用户线程服务的后台线程，典型如 GC 线程。**当 JVM 中所有用户线程都结束时，JVM 退出，守护线程随之被终止**。
- `setDaemon(true)` 必须在 `start()` 之前调用，否则抛 `IllegalThreadStateException`。
- 守护线程创建的子线程默认也是守护线程（继承父线程属性）。
- 守护线程被终止时**不保证 `finally` 块执行**，所以不要在守护线程中做 I/O、释放资源等必须完成的工作。
- 详见上文第六节。

### Q17：线程优先级有用吗？【中频】

- 范围 `1~10`（`MIN_PRIORITY=1`、`NORM_PRIORITY=5`、`MAX_PRIORITY=10`），新线程默认继承创建者的优先级（`main` 线程为 5）。
- 优先级只是给操作系统调度器的**建议**，Java 线程映射到 OS 线程，不同系统优先级级数不同（Linux 下普通线程默认甚至忽略 Java 优先级），**不能依赖优先级来保证执行顺序或程序正确性**。

### 四、synchronized 与锁

### Q18：`synchronized` 有哪些用法？锁的是什么？【高频】

| 用法 | 锁对象 |
| --- | --- |
| 修饰实例方法 | 当前实例 `this` |
| 修饰静态方法 | 当前类的 `Class` 对象（`类名.class`） |
| 同步代码块 `synchronized (obj) {}` | 括号中指定的对象 |

- 关键点：**多个线程必须竞争同一把锁才能互斥**。实例锁与类锁是两把不同的锁，一个线程调用静态同步方法、另一个调用实例同步方法，**不会互斥**。
- 不要用 `String` 常量、`Integer` 等包装类做锁（字符串常量池共享、包装类缓存/自动装箱会导致锁对象被意外共享或变化）。
- 详见上文第八节 8.2、8.4。

### Q19：`synchronized` 的底层原理？【高频】

- **同步代码块**：编译后生成 `monitorenter` 和 `monitorexit` 字节码指令（通常有**两个** `monitorexit`，一个用于正常退出，一个在异常表中用于异常退出，保证异常时也能释放锁）。
- **同步方法**：字节码中没有上述指令，而是在方法的访问标志中设置 **`ACC_SYNCHRONIZED`**，JVM 调用方法时检查该标志，隐式获取/释放 monitor。
- **monitor**：每个对象都可以关联一个监视器（HotSpot 中为 C++ 实现的 `ObjectMonitor`），主要字段有 `_owner`（持有锁的线程）、`_recursions`（重入次数）、`_EntryList`（等锁的线程，`BLOCKED`）、`_WaitSet`（调用 `wait` 的线程，`WAITING`）。
- **对象头 Mark Word**：锁的状态记录在对象头的 Mark Word 中（64 位 JVM 为 8 字节），通过最后的锁标志位区分：`01` 无锁/偏向锁（再用 1 位偏向标志区分）、`00` 轻量级锁、`10` 重量级锁（指向 monitor）、`11` GC 标记。
- 用 `javap -c -v Xxx.class` 可以查看字节码验证。

### Q20：说说 `synchronized` 的锁升级过程。【高频】

JDK 6 对 `synchronized` 做了大量优化，引入偏向锁、轻量级锁，锁状态随竞争加剧逐步升级：

1. **无锁**。
2. **偏向锁**：适用于“只有一个线程反复获取锁”的场景。第一次获取时用 CAS 把线程 ID 写入 Mark Word，之后该线程再进入时只需比较线程 ID，无需 CAS。出现其他线程竞争时撤销偏向（需要在安全点进行，开销较大）。
3. **轻量级锁**：适用于“多个线程交替执行、竞争不激烈”。线程在栈帧中创建锁记录（Lock Record），用 CAS 把 Mark Word 替换为指向锁记录的指针；失败则**自旋**（JDK 6 起为自适应自旋）一段时间重试。
4. **重量级锁**：自旋仍失败或竞争激烈时膨胀为重量级锁，Mark Word 指向 `ObjectMonitor`，抢不到锁的线程被**挂起**（`BLOCKED`），依赖操作系统互斥量，涉及用户态/内核态切换，开销最大。

注意的版本差异：

- **JDK 15 起偏向锁默认禁用并被标记废弃（JEP 374）**，原因是现代应用多线程竞争普遍，偏向锁撤销成本高、维护复杂，收益不明显；之后的版本中相关参数和实现已被移除。所以在新版 JDK 上回答时应说明：默认是 **无锁 → 轻量级锁 → 重量级锁**。
- 常说“锁只能升级不能降级”，是指同一次加锁过程中的状态变化；实际上 HotSpot 会在特定时机对空闲的重量级 monitor 进行“锁收缩”（deflation），不必在面试中展开，但别说得太绝对。
- 其他优化：**锁消除**（JIT 逃逸分析发现锁对象不会被其他线程访问，直接去掉锁）、**锁粗化**（对同一对象连续加解锁合并为一次）。

### Q21：什么是可重入锁？`synchronized` 是可重入的吗？【中频】

- 可重入：同一个线程在已经持有锁的情况下，可以**再次获取同一把锁**而不会被自己阻塞。
- `synchronized` 和 `ReentrantLock` 都是可重入锁。实现方式是记录持有者线程和重入次数（`_recursions` / AQS 的 `state`），每进入一次 +1，退出一次 -1，减为 0 才真正释放。
- 意义：避免同一线程递归调用、或同步方法调用同一对象的另一个同步方法、子类同步方法调用父类同步方法时**自己把自己锁死**。

### Q22：`synchronized` 和 `ReentrantLock` 的区别？【高频】

| 对比项 | `synchronized` | `ReentrantLock` |
| --- | --- | --- |
| 实现层面 | JVM 关键字，基于 monitor | JDK 类（`java.util.concurrent.locks`），基于 AQS |
| 加锁/释放 | 自动，异常时也会释放 | 手动 `lock()`，**必须在 `finally` 中 `unlock()`** |
| 可重入 | 是 | 是 |
| 公平性 | 非公平 | 默认非公平，可 `new ReentrantLock(true)` 设为公平 |
| 可中断 | 等锁时不可中断 | `lockInterruptibly()` 可中断 |
| 超时/尝试 | 不支持 | `tryLock()`、`tryLock(timeout, unit)` |
| 条件队列 | 一个（`wait/notify`） | 可创建多个 `Condition`，精准唤醒（`await/signal`） |
| 性能 | JDK 6 优化后与 `ReentrantLock` 接近 | 高竞争下略有优势，功能更丰富 |

选择建议：简单场景优先 `synchronized`（简洁、不会忘记释放）；需要可中断、超时、公平锁、多条件时用 `ReentrantLock`。

```java
Lock lock = new ReentrantLock();
lock.lock();
try {
    // 临界区
} finally {
    lock.unlock();
}
```

### 五、volatile 与 Java 内存模型

### Q23：`volatile` 有什么作用？能保证原子性吗？【高频】

- **保证可见性**：对 `volatile` 变量的写会立即刷新到主内存，读会从主内存重新读取，一个线程的修改对其他线程立即可见。
- **禁止指令重排序**：通过插入内存屏障实现；JMM 规定对 `volatile` 变量的写 happens-before 之后对它的读。
- **不保证原子性**：`count++` 是“读-改-写”三步，`volatile` 无法让它变成原子操作，多线程累加仍会出错，需要 `synchronized` 或 `AtomicInteger`。
- 典型应用：
  1. 状态标志位（如停止线程的 `volatile boolean running`，见 Q15）；
  2. **双重检查锁（DCL）单例**中的 `instance` 必须加 `volatile`：`instance = new Singleton()` 分为“分配内存 → 初始化 → 赋值引用”，后两步可能重排序，其他线程可能拿到**未初始化完成**的对象。

```java
public class Singleton {
    private static volatile Singleton instance;
    private Singleton() {}
    public static Singleton getInstance() {
        if (instance == null) {
            synchronized (Singleton.class) {
                if (instance == null) {
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }
}
```

### Q24：`synchronized` 和 `volatile` 的区别？【高频】

| | `volatile` | `synchronized` |
| --- | --- | --- |
| 修饰对象 | 只能修饰变量 | 方法、代码块 |
| 原子性 | 不保证 | 保证 |
| 可见性 | 保证 | 保证（解锁前把修改刷回主内存，加锁时重新读取） |
| 有序性 | 禁止重排序 | 保证临界区作为整体串行执行（临界区内部仍可能重排） |
| 是否阻塞 | 不会阻塞线程 | 可能阻塞 |
| 开销 | 轻量 | 相对较重（有锁优化） |

一句话：`volatile` 是轻量级的可见性/有序性保证，适合“一写多读”的状态标志；涉及复合操作时用 `synchronized` 或原子类。

### 六、死锁、活锁与饥饿

### Q25：什么是死锁？产生的必要条件？如何预防和排查？【高频】

- **死锁**：两个或多个线程互相持有对方需要的资源，又都在等待对方释放，导致所有线程永远阻塞。示例详见上文第九节。
- **四个必要条件**（同时满足才会死锁）：
  1. **互斥**：资源同一时刻只能被一个线程占用；
  2. **占有且等待**（请求与保持）：持有资源的同时又申请新资源；
  3. **不可剥夺**：资源只能由持有者主动释放；
  4. **循环等待**：线程之间形成首尾相接的资源等待环。
- **预防**（破坏条件 2~4，互斥通常无法破坏）：
  - **按固定顺序加锁**（破坏循环等待，最常用），例如转账时按账户 ID 大小顺序加锁；
  - 一次性申请所有资源（破坏占有且等待）；
  - 使用 `tryLock(timeout)`，拿不到就释放已持有的锁并重试（破坏不可剥夺）；
  - 缩小锁范围、避免在持锁时调用外部方法、尽量不嵌套加锁。
- **排查**：
  1. `jps -l` 找到进程 ID，`jstack <pid>` 打印线程栈，输出末尾会有 `Found one Java-level deadlock:`，并列出各线程等待的锁和持有的锁；
  2. 图形化工具：`jconsole`（“检测死锁”按钮）、`VisualVM`、JDK Mission Control；
  3. 代码中用 `ThreadMXBean.findDeadlockedThreads()` 检测。

### Q26：什么是活锁和饥饿？与死锁有什么区别？【中频】

| | 状态 | 描述 | 解决 |
| --- | --- | --- | --- |
| 死锁 | 线程阻塞，不执行 | 互相等待对方释放资源 | 见 Q25 |
| 活锁 | 线程**一直在运行**，但没有进展 | 线程互相“谦让”，不断重试又不断失败（比如两人在走廊里同时向同一侧避让） | 重试时加入**随机退避时间** |
| 饥饿 | 部分线程长期得不到执行 | 高优先级线程或非公平锁下其他线程一直抢占资源 | 公平锁、避免持锁过久、合理设置优先级 |

### 七、ThreadLocal、CAS 与线程池（JUC 进阶）

### Q27：`ThreadLocal` 的原理是什么？为什么会内存泄漏？【高频】

- 作用：为每个线程提供变量的**独立副本**，实现线程隔离（以空间换时间，不共享就没有线程安全问题）。典型场景：每个线程独立的 `SimpleDateFormat`、数据库连接/事务上下文、请求的用户信息。
- 原理：数据**并不存在 `ThreadLocal` 里**，而是存在每个 `Thread` 对象的 `threadLocals` 属性（类型 `ThreadLocal.ThreadLocalMap`）中。`ThreadLocalMap` 的 Entry 以 **`ThreadLocal` 对象为 key（弱引用）**、存储的值为 value（强引用）；`get/set` 时先拿到当前线程的 map，再以当前 `ThreadLocal` 为 key 查找。哈希冲突采用**开放地址法（线性探测）**。
- 内存泄漏：key 是弱引用，`ThreadLocal` 外部强引用消失后 key 会在 GC 时被回收变成 `null`，但 value 仍被 `Thread → ThreadLocalMap → Entry → value` 强引用链引用。若线程长期存活（**线程池中的线程会被复用**），这些 value 就无法回收。`get/set/remove` 时会顺带清理部分 key 为 `null` 的 Entry，但不能完全依赖。
- 为什么 key 用弱引用：若 key 是强引用，`ThreadLocal` 对象本身也无法回收，泄漏更严重；弱引用至少让 key 能被回收，并为后续清理提供标记。
- 最佳实践：用完后**在 `finally` 中调用 `remove()`**；在线程池场景中这还能避免上一个任务的数据“串”到下一个任务。`ThreadLocal` 通常声明为 `private static final`。
- 父子线程传值：`InheritableThreadLocal`（创建子线程时拷贝），线程池场景可用阿里开源的 `TransmittableThreadLocal`。

### Q28：什么是 CAS？原子类的原理？什么是 ABA 问题？【高频】

- **CAS（Compare And Swap）**：包含三个操作数——内存值 V、预期值 A、新值 B，**当且仅当 V == A 时才把 V 更新为 B**，否则什么都不做；整个比较+交换由 CPU 指令（如 x86 的 `lock cmpxchg`）保证原子性。是一种**乐观锁**思想：不加锁，失败就重试。
- **原子类**（`AtomicInteger`、`AtomicLong`、`AtomicReference` 等）：用 `volatile` 修饰内部的 value 保证可见性，用 CAS（`Unsafe`，JDK 9 起部分改用 `VarHandle`）+ **自旋**实现原子更新，例如 `incrementAndGet()`。
- CAS 的问题：
  1. **ABA 问题**：值从 A 变成 B 又变回 A，CAS 认为没变过。解决：加版本号，使用 `AtomicStampedReference`（版本戳）或 `AtomicMarkableReference`（布尔标记）。
  2. **自旋开销**：竞争激烈时长时间自旋浪费 CPU。高并发计数可用 JDK 8 的 `LongAdder`（分段累加，最后求和）。
  3. **只能保证一个变量**的原子操作，多个变量需要加锁或封装成对象用 `AtomicReference`。
- 悲观锁（`synchronized`、`ReentrantLock`）vs 乐观锁（CAS）：写多冲突多用悲观锁，读多冲突少用乐观锁。

### Q29：线程池的核心参数有哪些？任务提交后的执行流程？拒绝策略有哪些？【高频】

`ThreadPoolExecutor` 构造器的 7 个参数：

| 参数 | 含义 |
| --- | --- |
| `corePoolSize` | 核心线程数，默认即使空闲也不会被回收（`allowCoreThreadTimeOut(true)` 可回收） |
| `maximumPoolSize` | 最大线程数 |
| `keepAliveTime` + `unit` | 非核心线程空闲多久后被回收 |
| `workQueue` | 任务队列，如 `ArrayBlockingQueue`（有界）、`LinkedBlockingQueue`（默认容量 `Integer.MAX_VALUE`）、`SynchronousQueue`（不存储） |
| `threadFactory` | 创建线程的工厂，常用来给线程起有意义的名字 |
| `handler` | 拒绝策略 |

执行流程（`execute`）：

1. 当前线程数 < `corePoolSize` → 创建核心线程执行任务；
2. 否则尝试放入 `workQueue`；
3. 队列已满且线程数 < `maximumPoolSize` → 创建**非核心线程**执行该任务；
4. 队列满且线程数已达最大值 → 执行**拒绝策略**。

（注意是“先排队，后扩容到最大线程数”，不是核心线程满了就马上开到最大线程数。）

四种内置拒绝策略：

| 策略 | 行为 |
| --- | --- |
| `AbortPolicy`（默认） | 抛出 `RejectedExecutionException` |
| `CallerRunsPolicy` | 由提交任务的线程自己执行该任务（起到减缓提交速度的作用） |
| `DiscardPolicy` | 静默丢弃该任务 |
| `DiscardOldestPolicy` | 丢弃队列中最老的任务，然后重新尝试提交 |

也可以实现 `RejectedExecutionHandler` 自定义（如记录日志、持久化后重试）。线程数经验值：CPU 密集型约 `N+1`，I/O 密集型约 `2N`（N 为 CPU 核数，可用上文第一节 1.4 的 `availableProcessors()` 获取），最终以压测为准。

追问 `execute` vs `submit`：`execute` 只接收 `Runnable`、无返回值，任务异常会直接抛出在工作线程中；`submit` 返回 `Future`，任务中的异常被封装在 `Future` 里，**不调用 `get()` 就看不到异常**。

### Q30：为什么不建议用 `Executors` 创建线程池？【高频】

《阿里巴巴 Java 开发手册》明确规定线程池不允许使用 `Executors` 创建，而应通过 `ThreadPoolExecutor` 显式指定参数，原因是有资源耗尽风险：

| 方法 | 问题 |
| --- | --- |
| `newFixedThreadPool`、`newSingleThreadExecutor` | 使用 `LinkedBlockingQueue`，队列长度为 `Integer.MAX_VALUE`，任务堆积可能导致 **OOM** |
| `newCachedThreadPool` | `maximumPoolSize` 为 `Integer.MAX_VALUE`，可能创建大量线程导致 **OOM** 或系统资源耗尽 |
| `newScheduledThreadPool` | 最大线程数为 `Integer.MAX_VALUE`，且使用无界的 `DelayedWorkQueue`，同样有任务堆积风险 |

此外，显式创建可以自定义 `ThreadFactory` 给线程命名（方便 `jstack` 排查问题）、选择合适的拒绝策略，让使用者清楚线程池的运行规则。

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
