# 第 20 章 坦克大战（3）—— IO 存盘读盘、防重叠与音乐 学习笔记

> 本章是第 19 章 IO 流知识在坦克大战中的综合应用，源码位于 `src/` 下：
> - `com/hspedu/tankgame5/`：坦克大战 0.5 —— 敌人坦克防重叠、记录击毁数、退出时存盘、继续上局（读盘恢复）
> - `com/hspedu/tankgame6/`：坦克大战 0.6 —— 记录文件不存在时的处理、记录文件改到 `src` 下、播放背景音乐（`AePlayWave`）
> - `myRecord.txt`：存盘文件示例；`111.wav`：背景音乐
>
> 前置知识：第 16 章绘图/事件、第 18 章 `tankgame4`（子弹、命中、爆炸、敌人线程）、第 19 章 `BufferedReader`/`BufferedWriter`、`FileReader`/`FileWriter`。

---

## 一、本章版本演进总览

| 版本 | 新增功能 | 新增/修改的类 |
| --- | --- | --- |
| 0.5 | 敌人坦克之间不能重叠 | `EnemyTank.isTouchEnemyTank()`、`setEnemyTanks()` |
| 0.5 | 面板右侧显示“累积击毁敌方坦克”数量 | `Recorder`（静态计数）、`MyPanel.showInfo()` |
| 0.5 | 关闭窗口时把击毁数、存活敌人坐标方向写入文件 | `Recorder.keepRecord()`、窗口 `addWindowListener` |
| 0.5 | 启动时选择 1 新游戏 / 2 继续上局，继续时从文件恢复敌人 | `Node`、`Recorder.getNodesAndEnemyTankRec()`、`MyPanel(String key)` |
| 0.6 | 记录文件不存在时，只能开新游戏 | `MyPanel` 构造器中 `File.exists()` 判断 |
| 0.6 | 记录文件从 `e:\\myRecord.txt` 改为 `src\\myRecord.txt` | `Recorder.recordFile` |
| 0.6 | 游戏开始时播放背景音乐 | `AePlayWave extends Thread` |

---

## 二、坦克大战 0.5（tankgame5）

### 2.1 防止敌人坦克重叠运动

#### 新增需求

敌人坦克随机移动时，彼此之间不能重叠（不能“穿过”另一辆坦克）。

#### 实现思路

1. 判断要在 `EnemyTank` 内部进行（它自己决定能否往前走），因此 `EnemyTank` 需要拿到**所有敌人坦克的集合**：增加成员 `Vector<EnemyTank> enemyTanks`，并提供 `setEnemyTanks()`，由 `MyPanel` 在创建敌人坦克时把**自己的** `enemyTanks` 传进去（所有坦克共享同一个 Vector 对象）。
2. 编写 `isTouchEnemyTank()`：让当前坦克（`this`）和集合中**其他每一辆**坦克比较（`enemyTank != this`，不和自己比较）。
3. 比较方法：当前坦克朝某个方向前进时，只有**车头一侧的两个角**可能先碰到别人 → 判断这两个角的坐标是否落入另一辆坦克的矩形区域内。
4. 另一辆坦克的矩形区域取决于它的方向：
   - 上/下：x 范围 `[x, x+40]`，y 范围 `[y, y+60]`
   - 右/左：x 范围 `[x, x+60]`，y 范围 `[y, y+40]`
5. 在 `run` 的移动循环中，**边界判断 && 不重叠** 时才移动。

#### 当前坦克各方向需要检查的两个角

| 当前坦克方向 | 检查点 1 | 检查点 2 |
| --- | --- | --- |
| 上 0（40×60） | 左上角 `(x, y)` | 右上角 `(x+40, y)` |
| 右 1（60×40） | 右上角 `(x+60, y)` | 右下角 `(x+60, y+40)` |
| 下 2（40×60） | 左下角 `(x, y+60)` | 右下角 `(x+40, y+60)` |
| 左 3（60×40） | 左上角 `(x, y)` | 左下角 `(x, y+40)` |

每个方向又要分“对方是上/下”和“对方是左/右”两种情况，所以一共 4 × 2 × 2 = 16 个判断。

#### 关键代码（以当前坦克向上为例）

```java
public class EnemyTank extends Tank implements Runnable {
    Vector<Shot> shots = new Vector<>();
    // 增加成员，EnemyTank 可以得到敌人坦克的 Vector
    Vector<EnemyTank> enemyTanks = new Vector<>();
    boolean isLive = true;

    // 将 MyPanel 的成员 enemyTanks 设置到 EnemyTank 的成员 enemyTanks
    public void setEnemyTanks(Vector<EnemyTank> enemyTanks) {
        this.enemyTanks = enemyTanks;
    }

    // 判断当前敌人坦克，是否和 enemyTanks 中的其他坦克发生重叠或者碰撞
    public boolean isTouchEnemyTank() {
        switch (this.getDirect()) {
            case 0: // 上
                for (int i = 0; i < enemyTanks.size(); i++) {
                    EnemyTank enemyTank = enemyTanks.get(i);
                    if (enemyTank != this) {               // 不和自己比较
                        // 对方是上/下：x [ex, ex+40]，y [ey, ey+60]
                        if (enemyTank.getDirect() == 0 || enemyTank.getDirect() == 2) {
                            // 当前坦克左上角 (x, y)
                            if (this.getX() >= enemyTank.getX()
                                    && this.getX() <= enemyTank.getX() + 40
                                    && this.getY() >= enemyTank.getY()
                                    && this.getY() <= enemyTank.getY() + 60) {
                                return true;
                            }
                            // 当前坦克右上角 (x+40, y)
                            if (this.getX() + 40 >= enemyTank.getX()
                                    && this.getX() + 40 <= enemyTank.getX() + 40
                                    && this.getY() >= enemyTank.getY()
                                    && this.getY() <= enemyTank.getY() + 60) {
                                return true;
                            }
                        }
                        // 对方是右/左：x [ex, ex+60]，y [ey, ey+40]
                        if (enemyTank.getDirect() == 1 || enemyTank.getDirect() == 3) {
                            // 左上角、右上角同理，只是范围换成 60 × 40
                            ...
                        }
                    }
                }
                break;
            case 1: ... // 右：检查右上角、右下角
            case 2: ... // 下：检查左下角、右下角
            case 3: ... // 左：检查左上角、左下角
        }
        return false;
    }
}
```

```java
// run 中的移动：边界条件 && 不重叠
case 0:  // 向上
    for (int i = 0; i < 30; i++) {
        if (getY() > 0 && !isTouchEnemyTank()) {
            moveUp();
        }
        try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
    }
    break;
// 右：getX() + 60 < 1000 && !isTouchEnemyTank()
// 下：getY() + 60 < 750  && !isTouchEnemyTank()
// 左：getX() > 0          && !isTouchEnemyTank()
```

```java
// MyPanel 创建敌人时把集合交给每一辆坦克
EnemyTank enemyTank = new EnemyTank((100 * (i + 1)), 0);
enemyTank.setEnemyTanks(enemyTanks);   // 将 enemyTanks 设置给 enemyTank !!!
```

#### 注意点

1. `setEnemyTanks` 这一步不能漏（老师用了三个感叹号）：如果不设置，每辆坦克的 `enemyTanks` 是自己 `new` 出来的空 Vector，判断永远返回 `false`。
2. 传入的是**同一个 Vector 对象的引用**，所以 MyPanel 中移除被击毁的坦克后，各敌人坦克看到的集合也同步变化。
3. 用 `enemyTank != this` 比较的是**引用（地址）**，正是要排除“自己”这个对象。
4. 这个算法是一种简化：只检查车头的两个角，并且只检查敌人之间，**不检查与我方坦克的重叠**。
5. 判断用的是“即将前进时的当前位置”，坦克会在刚好接触时停下（再随机换方向后可以离开）。

示例代码：`tankgame5/EnemyTank.java`

---

### 2.2 记录并显示击毁敌方坦克数

#### 新增需求

在游戏区域右侧显示“您累积击毁敌方坦克 N”，N 随击毁实时增加。

#### 实现思路

1. 新建 `Recorder` 类，专门负责记录信息并与文件交互；击毁数用**静态变量** `allEnemyTankNum` 保存，提供静态方法 `addAllEnemyTankNum()`、`getAllEnemyTankNum()`（全局只需一份，不必创建对象）。
2. 在 `hitTank` 中，击中后计数加 1；但 `hitTank` 敌我通用，**只有被击中的是敌人坦克才计数** → 用 `instanceof` 判断运行类型。
3. 在 `paint` 中调用 `showInfo(g)` 画出提示文字、一个敌方坦克图标和数字。窗口加宽到 `1300×950`，右侧（x ≥ 1000）作为信息区。

#### 关键代码

```java
// Recorder
private static int allEnemyTankNum = 0;
public static void addAllEnemyTankNum() { Recorder.allEnemyTankNum++; }
public static int getAllEnemyTankNum() { return allEnemyTankNum; }

// MyPanel.hitTank 中（两个分支都加上）
s.isLive = false;
enemyTank.isLive = false;
enemyTanks.remove(enemyTank);
// 因为 enemyTank 可以是 Hero 也可以是 EnemyTank
if (enemyTank instanceof EnemyTank) {
    Recorder.addAllEnemyTankNum();
}
Bomb bomb = new Bomb(enemyTank.getX(), enemyTank.getY());
bombs.add(bomb);

// MyPanel：显示我方击毁敌方坦克的信息
public void showInfo(Graphics g) {
    g.setColor(Color.BLACK);
    Font font = new Font("宋体", Font.BOLD, 25);
    g.setFont(font);
    g.drawString("您累积击毁敌方坦克", 1020, 30);
    drawTank(1020, 60, g, 0, 0);          // 画出一个敌方坦克（drawTank 内部会把颜色改成 cyan）
    g.setColor(Color.BLACK);              // 这里需要重新设置成黑色
    g.drawString(Recorder.getAllEnemyTankNum() + "", 1080, 100);
}

@Override
public void paint(Graphics g) {
    super.paint(g);
    g.fillRect(0, 0, 1000, 750);   // 游戏区域黑色背景
    showInfo(g);
    ...
}
```

#### 注意点

1. 画完坦克图标后必须**重新 `setColor(Color.BLACK)`**，否则数字会是 `drawTank` 设置的青色。
2. `drawString` 的坐标是文字左下角，所以 y 取 30、100 这样的正值。
3. 信息区在 x = 1020 处，必须把窗口宽度调大（`setSize(1300, 950)`），否则看不到。
4. 0.5 版还在 `hitTank` 的 `case 1/3` 分支**补上了** `enemyTanks.remove(enemyTank)`（0.4 版漏掉了）。

---

### 2.3 退出游戏时存盘

#### 新增需求

关闭窗口时，把“击毁数”和“所有存活敌人坦克的坐标和方向”保存到文件，以便下次继续。

#### 存盘文件格式

```
2            ← 第 1 行：累积击毁敌方坦克数 allEnemyTankNum
274 91 1     ← 之后每行一个存活的敌人坦克：x y direct（空格分隔）
...
```

（即项目中 `src/myRecord.txt` 的内容：击毁了 2 辆，剩 1 辆敌人在 `(274, 91)`、方向向右。）

#### 实现思路

1. `Recorder.keepRecord()`：用 `BufferedWriter`（包装 `FileWriter`）写文件，先写击毁数，再遍历敌人坦克集合，把存活坦克的 `x y direct` 逐行写入。
2. `Recorder` 怎么拿到敌人坦克集合？老师的 OOP 思路：**定义一个属性，然后通过 `setXxx` 得到** —— `Recorder` 增加静态属性 `Vector<EnemyTank> enemyTanks`，`MyPanel` 构造器中调用 `Recorder.setEnemyTanks(enemyTanks)` 把自己的集合交给它。
3. 何时调用？**窗口关闭时** → 给 `JFrame` 添加窗口监听器，在 `windowClosing` 中调用 `Recorder.keepRecord()`，再 `System.exit(0)`。

#### 关键代码

```java
public class Recorder {
    private static int allEnemyTankNum = 0;
    private static BufferedWriter bw = null;
    private static BufferedReader br = null;
    private static String recordFile = "e:\\myRecord.txt";
    // 定义 Vector，指向 MyPanel 对象的敌人坦克 Vector
    private static Vector<EnemyTank> enemyTanks = null;

    public static void setEnemyTanks(Vector<EnemyTank> enemyTanks) {
        Recorder.enemyTanks = enemyTanks;
    }

    // 当游戏退出时，将 allEnemyTankNum 和敌人坦克的坐标、方向保存到 recordFile
    public static void keepRecord() {
        try {
            bw = new BufferedWriter(new FileWriter(recordFile));
            bw.write(allEnemyTankNum + "\r\n");
            for (int i = 0; i < enemyTanks.size(); i++) {      // 遍历敌人坦克的 Vector
                EnemyTank enemyTank = enemyTanks.get(i);
                if (enemyTank.isLive) {                        // 建议判断
                    String record = enemyTank.getX() + " " + enemyTank.getY() + " " + enemyTank.getDirect();
                    bw.write(record + "\r\n");                 // 写入到文件
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (bw != null) {
                    bw.close();                                // 关闭外层流（会刷新缓冲区）
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
```

```java
// HspTankGame05 构造器：在 JFrame 中增加相应关闭窗口的处理
this.addWindowListener(new WindowAdapter() {
    @Override
    public void windowClosing(WindowEvent e) {
        Recorder.keepRecord();
        System.exit(0);
    }
});
```

#### 注意点

1. **`WindowAdapter` 适配器类**：`WindowListener` 接口有 7 个方法，`WindowAdapter` 对它们做了空实现，我们用**匿名内部类**只重写需要的 `windowClosing` 即可。
2. `BufferedWriter` 必须 `close()`（或 `flush()`），否则数据还在缓冲区中，文件可能是空的；`close` 放在 `finally` 中保证执行。
3. `new FileWriter(recordFile)` 是**覆盖模式**，每次存盘都重写整个文件，这正是需要的。
4. 写入的 `"\r\n"` 是 Windows 换行；`readLine()` 读取时能识别 `\r\n`、`\n`、`\r` 三种换行，所以跨平台读取没问题（也可以用 `bw.newLine()`）。
5. 被击毁的坦克已经从 `enemyTanks` 中移除，所以写进文件的就是剩余的敌人。
6. `"e:\\myRecord.txt"` 是 Windows 绝对路径，在 Mac/Linux 上无效，0.6 版改为项目相对路径。

---

### 2.4 继续上局游戏（读盘恢复）

#### 新增需求

启动时在控制台提示 `请输入选择 1: 新游戏 2: 继续上局`；选择 2 时，恢复上局的击毁数和敌人坦克的位置、方向。

#### 实现思路

1. 新建 **`Node` 类**：一个 `Node` 对象表示一个敌人坦克的信息（`x`、`y`、`direct`），用于暂存从文件读出的数据。
2. `Recorder.getNodesAndEnemyTankRec()`：用 `BufferedReader` 读文件 —— 第 1 行 `Integer.parseInt` 后赋给 `allEnemyTankNum`；之后循环 `readLine()`，每行 `split(" ")` 得到 3 个字符串，转成 int 创建 `Node`，放入 `Vector<Node> nodes` 返回。
3. `HspTankGame05` 构造器中先用 `Scanner` 读取用户选择 `key`，再 `new MyPanel(key)`。
4. `MyPanel(String key)`：`switch (key)`：
   - `"1"`：和以前一样创建 3 辆初始敌人坦克；
   - `"2"`：遍历 `nodes`，用每个 `Node` 的坐标和方向创建敌人坦克（同样要 `setEnemyTanks`、启动线程、配一颗子弹）。

#### 关键代码

```java
// Node：一个 Node 对象，表示一个敌人坦克的信息
public class Node {
    private int x;
    private int y;
    private int direct;
    // 构造器 + getter/setter
}
```

```java
// Recorder：读取 recordFile，恢复相关信息（在继续上局的时候调用）
private static Vector<Node> nodes = new Vector<>();

public static Vector<Node> getNodesAndEnemyTankRec() {
    try {
        br = new BufferedReader(new FileReader(recordFile));
        allEnemyTankNum = Integer.parseInt(br.readLine());   // 第 1 行：击毁数
        String line = "";                                    // 形如 "255 40 0"
        while ((line = br.readLine()) != null) {             // 循环读取文件，生成 nodes 集合
            String[] xyd = line.split(" ");
            Node node = new Node(Integer.parseInt(xyd[0]), Integer.parseInt(xyd[1]),
                    Integer.parseInt(xyd[2]));
            nodes.add(node);
        }
    } catch (IOException e) {
        e.printStackTrace();
    } finally {
        try {
            if (br != null) br.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    return nodes;
}
```

```java
// HspTankGame05：启动前让用户选择
static Scanner scanner = new Scanner(System.in);
public HspTankGame05() {
    System.out.println("请输入选择 1: 新游戏 2: 继续上局");
    String key = scanner.next();
    mp = new MyPanel(key);
    ...
    this.setSize(1300, 950);
}
```

```java
// MyPanel 构造器
public MyPanel(String key) {
    nodes = Recorder.getNodesAndEnemyTankRec();
    Recorder.setEnemyTanks(enemyTanks);   // 将 MyPanel 对象的 enemyTanks 设置给 Recorder
    hero = new Hero(500, 100);

    switch (key) {
        case "1":                          // 新游戏
            for (int i = 0; i < enemyTankSize; i++) {
                EnemyTank enemyTank = new EnemyTank((100 * (i + 1)), 0);
                enemyTank.setEnemyTanks(enemyTanks);
                enemyTank.setDirect(2);
                new Thread(enemyTank).start();
                Shot shot = new Shot(enemyTank.getX() + 20, enemyTank.getY() + 60, enemyTank.getDirect());
                enemyTank.shots.add(shot);
                new Thread(shot).start();
                enemyTanks.add(enemyTank);
            }
            break;
        case "2":                          // 继续上局游戏
            for (int i = 0; i < nodes.size(); i++) {
                Node node = nodes.get(i);
                EnemyTank enemyTank = new EnemyTank(node.getX(), node.getY());
                enemyTank.setEnemyTanks(enemyTanks);
                enemyTank.setDirect(node.getDirect());
                new Thread(enemyTank).start();
                Shot shot = new Shot(enemyTank.getX() + 20, enemyTank.getY() + 60, enemyTank.getDirect());
                enemyTank.shots.add(shot);
                new Thread(shot).start();
                enemyTanks.add(enemyTank);
            }
            break;
        default:
            System.out.println("你的输入有误...");
    }
    // 初始化爆炸图片 ...
}
```

#### 整体存盘/读盘流程

```
启动 → 控制台输入 1/2 → new MyPanel(key)
         │
         ├─ Recorder.getNodesAndEnemyTankRec()：读文件 → allEnemyTankNum + Vector<Node>
         ├─ Recorder.setEnemyTanks(enemyTanks)：让 Recorder 指向面板的敌人集合
         └─ key=="1" 新建 3 辆敌人；key=="2" 按 nodes 恢复敌人
游戏中 → 击毁敌人：Recorder.addAllEnemyTankNum()，showInfo 实时显示
关闭窗口 → windowClosing → Recorder.keepRecord()：写击毁数 + 存活敌人 x y direct → System.exit(0)
```

#### 注意点

1. 0.5 版的构造器**无论选 1 还是 2 都会读文件**：
   - 文件存在时，击毁数会从文件中恢复，所以选“新游戏”时击毁数也会接着上次累积（显示文字本身就是“累积击毁”）；
   - 文件不存在时，`new FileReader` 抛出 `FileNotFoundException`（被 `catch (IOException e)` 捕获并打印），选 2 时也恢复不出任何敌人 → 0.6 版处理。
2. `switch` 对 `String` 的支持从 JDK 7 开始；比较的是字符串内容（`equals`），所以 `case "1"` 可以匹配控制台输入的 `"1"`。
3. 继续上局时，敌人初始子弹仍按 `(x+20, y+60)`（即向下时的炮口）创建，方向用的是坦克方向，所以如果坦克不朝下，第一颗子弹的出发点会和炮口对不上（小瑕疵）。
4. 我方坦克的位置没有存盘，继续上局时总是在 `(500, 100)`。
5. 读取时要保证文件格式与写入一致：第一行必须是数字，否则 `Integer.parseInt` 抛 `NumberFormatException`（它不是 `IOException`，上面的 catch 不会捕获）。

示例代码：`tankgame5/Recorder.java`、`tankgame5/Node.java`、`tankgame5/MyPanel.java`、`tankgame5/HspTankGame05.java`

---

## 三、坦克大战 0.6（tankgame6）

### 3.1 记录文件不存在时，只能开新游戏

#### 新增需求

如果是第一次玩（还没有存盘文件），即使用户选择“继续上局”，也只能开新游戏。

#### 实现思路

在 `MyPanel` 构造器开头用 `File` 判断记录文件是否存在：存在才去读盘；不存在就提示，并把 `key` 强制改为 `"1"`。`Recorder` 提供 `getRecordFile()` 返回文件路径。

```java
public MyPanel(String key) {
    // 先判断记录的文件是否存在
    // 如果存在，就正常执行；如果文件不存在，提示，只能开启新游戏，key = "1"
    File file = new File(Recorder.getRecordFile());
    if (file.exists()) {
        nodes = Recorder.getNodesAndEnemyTankRec();
    } else {
        System.out.println("文件不存在，只能开启新的游戏");
        key = "1";
    }
    Recorder.setEnemyTanks(enemyTanks);
    ...
}
```

注意：`key` 是方法参数（局部变量），在方法内部重新赋值只影响构造器中后面的 `switch`，这正是这里需要的效果。

### 3.2 记录文件改到项目 src 下

```java
// 把记录文件保存到 src 下
// private static String recordFile = "e:\\myRecord.txt";
private static String recordFile = "src\\myRecord.txt";
```

**注意点**

1. 相对路径是相对于**程序运行时的工作目录**（在 IDEA 中默认是项目根目录，即 `chapter20/`），所以文件位于 `chapter20/src/myRecord.txt`。
2. `\\` 是 Windows 路径分隔符。在 macOS/Linux 上反斜杠不是分隔符，`"src\\myRecord.txt"` 会被当作当前目录下一个名字叫 `src\myRecord.txt` 的文件；跨平台应写 `"src/myRecord.txt"`（Windows 也认 `/`）或使用 `File.separator`。下面的音乐路径 `"src\\111.wav"` 同理。

### 3.3 播放背景音乐：AePlayWave

#### 新增需求

游戏启动时播放一段背景音乐（`src/111.wav`）。

#### 实现思路

1. 播放音乐是一个持续的、阻塞式的读写过程，如果放在主流程中会卡住游戏 → 把播放器做成**线程**：`AePlayWave extends Thread`，在 `run` 中播放。
2. 使用 Java 自带的 `javax.sound.sampled` 包：获取音频输入流 → 获取格式 → 打开输出线路 → 循环“读一块数据、写一块到声卡” → 最后排空并关闭。
3. 在 `MyPanel` 构造器末尾 `new AePlayWave("src\\111.wav").start();` 启动。

#### 关键代码

```java
public class AePlayWave extends Thread {
    private String filename;

    public AePlayWave(String wavfile) {          // 构造器，指定文件
        filename = wavfile;
    }

    public void run() {
        File soundFile = new File(filename);
        AudioInputStream audioInputStream = null;
        try {
            audioInputStream = AudioSystem.getAudioInputStream(soundFile);   // 1. 获取音频输入流
        } catch (Exception e1) {
            e1.printStackTrace();
            return;
        }

        AudioFormat format = audioInputStream.getFormat();                  // 2. 音频格式
        SourceDataLine auline = null;
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        try {
            auline = (SourceDataLine) AudioSystem.getLine(info);            // 3. 获取并打开输出线路
            auline.open(format);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        auline.start();
        int nBytesRead = 0;
        byte[] abData = new byte[512];                                      // 这是缓冲
        try {
            while (nBytesRead != -1) {                                      // 4. 循环读、写
                nBytesRead = audioInputStream.read(abData, 0, abData.length);
                if (nBytesRead >= 0)
                    auline.write(abData, 0, nBytesRead);
            }
        } catch (IOException e) {
            e.printStackTrace();
            return;
        } finally {
            auline.drain();                                                 // 5. 播完缓冲区剩余数据
            auline.close();
        }
    }
}

// MyPanel 构造器末尾：播放指定的音乐
new AePlayWave("src\\111.wav").start();
```

#### 注意点

1. 读写循环和第 19 章的文件拷贝完全一样：`read` 返回实际读取的字节数，返回 `-1` 表示读到末尾。
2. `AudioSystem` 默认支持 `wav` 等格式，**不支持 mp3**（需要第三方库）。
3. 这个类老师说明是直接拿来用的工具类，理解“为什么是线程”和“读-写循环”即可。
4. 音乐只播放一遍，播完线程结束；若要循环播放，可在外层再套循环（重新获取音频流）。

### 3.4 其他小改动

- `Shot.run()` 中注释掉了 `System.out.println("子弹 x=" + x + " y=" + y);`，避免控制台被大量输出刷屏（调试输出在功能稳定后应去掉）。
- `MyPanel` 删除了未使用的 `import java.io.FileInputStream;`，`Recorder` 删除了未使用的 `import java.nio.Buffer;`，`Hero` 删除了未使用的 `import java.util.Vector;`。

示例代码：`tankgame6/`

---

## 四、坦克大战整体回顾（0.1 → 0.6）

| 版本 | 章节 | 主要功能 | 用到的知识 |
| --- | --- | --- | --- |
| 0.1 | 16 | 画出我方坦克 | `JFrame`/`JPanel`/`paint`/`Graphics`、封装 |
| 0.2 | 16 | 四方向绘制、WDSA 移动、画敌人 | `KeyListener`、`repaint`、`Vector` |
| 0.3 | 18 | 按 J 发射子弹 | `Runnable` 子弹线程、面板定时重绘线程 |
| 0.4 | 18 | 命中、爆炸、敌人随机移动/发弹、边界、敌人击中我方 | 多线程协作、`isLive` 通知线程退出、矩形碰撞检测、`drawImage` |
| 0.5 | 20 | 防重叠、击毁计数、存盘、继续上局 | 静态工具类、`instanceof`、`BufferedReader/Writer`、`WindowAdapter` |
| 0.6 | 20 | 文件不存在处理、相对路径、背景音乐 | `File.exists()`、`javax.sound.sampled`、线程 |

最终类结构：

| 类 | 作用 |
| --- | --- |
| `HspTankGame06 extends JFrame` | 窗口；控制台选择新游戏/继续；启动面板线程；注册键盘与窗口关闭监听 |
| `MyPanel extends JPanel implements KeyListener, Runnable` | 绘图区；初始化敌我坦克、图片、音乐；`paint` 绘制一切；键盘控制；`run` 中碰撞检测 + 重绘 |
| `Tank` | 父类：坐标、方向、速度、移动方法、`isLive` |
| `Hero extends Tank` | 我方坦克，`shotEnemyTank()` 发射子弹 |
| `EnemyTank extends Tank implements Runnable` | 敌人坦克：随机移动、防重叠、补发子弹 |
| `Shot implements Runnable` | 子弹线程 |
| `Bomb` | 爆炸效果（生命值驱动图片切换） |
| `Node` | 存盘恢复时暂存一个敌人坦克的 `x/y/direct` |
| `Recorder` | 静态工具类：击毁数、存盘 `keepRecord()`、读盘 `getNodesAndEnemyTankRec()` |
| `AePlayWave extends Thread` | 播放 wav 背景音乐 |

---

## 本章重点回顾

- [ ] 防重叠：`EnemyTank` 通过 `setEnemyTanks` 共享面板的敌人集合；`isTouchEnemyTank()` 按当前方向检查车头两个角是否落入其他坦克矩形（对方上下 40×60、左右 60×40），排除自己 `enemyTank != this`；移动条件改为“边界 && `!isTouchEnemyTank()`”。
- [ ] 击毁计数：`Recorder` 静态变量 `allEnemyTankNum`；`hitTank` 中用 `instanceof EnemyTank` 区分敌我；`showInfo` 画在右侧信息区，画完坦克要重新 `setColor`。
- [ ] 存盘格式：第 1 行击毁数，之后每行 `x y direct`；`keepRecord()` 用 `BufferedWriter(new FileWriter(...))` 写，`finally` 中 `close`。
- [ ] 窗口关闭监听：`addWindowListener(new WindowAdapter(){ windowClosing(...) { Recorder.keepRecord(); System.exit(0); } })`，理解适配器类 + 匿名内部类。
- [ ] 读盘：`BufferedReader.readLine()` + `split(" ")` + `Integer.parseInt` → `Node` → `Vector<Node>`；`MyPanel(String key)` 中 `switch` 选择新建或按 `nodes` 恢复敌人。
- [ ] OOP 思路：需要别的对象的数据时，“定义一个属性，通过 setXxx 传进来”（`Recorder.setEnemyTanks`、`EnemyTank.setEnemyTanks`）。
- [ ] 0.6：`new File(path).exists()` 判断文件不存在时强制 `key = "1"`；记录文件改为相对路径 `src\\myRecord.txt`（相对工作目录，注意跨平台分隔符）。
- [ ] `AePlayWave extends Thread`：播放音乐要放在独立线程中，`AudioSystem.getAudioInputStream` → `SourceDataLine` → 循环 `read/write` → `drain/close`。
