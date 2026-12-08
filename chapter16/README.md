# 第 16 章 坦克大战（1）—— Java 绘图与事件处理 学习笔记

> 本章源码位于 `src/com/hspedu/` 下：
> - `draw/DrawCircle.java`：Java 绘图入门（画圆、各种 `Graphics` 方法）
> - `event_/BallMove.java`：事件处理机制入门（键盘控制小球移动）
> - `tankgame/`：坦克大战 0.1 —— 画出我方坦克
> - `tankgame2/`：坦克大战 0.2 —— 四个方向的坦克、键盘控制移动、画出敌人坦克
>
> 本章是后续坦克大战（第 18 章 `tankgame3/4`、第 20 章 `tankgame5/6`）的基础。

---

## 一、Java 绘图坐标体系

### 1.1 坐标系

```
(0,0) ──────────────────▶ x 轴（向右为正）
  │
  │      ● (x, y)
  │
  ▼
 y 轴（向下为正）
```

1. 坐标原点位于窗口/面板的**左上角**，以**像素**为单位。
2. `x` 坐标表示当前位置距离坐标原点的**水平距离**（向右增大）；`y` 坐标表示距离原点的**垂直距离**（向下增大），与数学坐标系 y 轴方向相反。
3. 绘制矩形、椭圆、图片等图形时，给出的 `(x, y)` 是**外接矩形的左上角**坐标；但 `drawString` 的 `(x, y)` 是**字符串的左下角**（基线起点）。

### 1.2 像素

像素是计算机屏幕上显示的最小单位，屏幕分辨率如 `1920×1080` 表示水平 1920 个像素、垂直 1080 个像素。像素是一个**密度单位**，与厘米这类长度单位不能直接换算。

---

## 二、Java 绘图基础：JFrame + JPanel + paint

### 2.1 绘图的基本结构

| 组件 | 比喻 | 作用 |
| --- | --- | --- |
| `JFrame` | 画框（窗口） | 顶层窗口，承载面板 |
| `JPanel` | 画板 | 在它上面绘图，通过重写 `paint` 方法实现 |
| `Graphics g` | 画笔 | 提供了很多绘图方法 |

**步骤**

1. 定义一个类（如 `MyPanel`）继承 `JPanel`，重写 `paint(Graphics g)` 方法，在里面画图；
2. 定义一个类继承 `JFrame` 作为窗口，在构造器中创建面板并 `add` 到窗口；
3. 设置窗口大小、关闭行为，并设置可见。

```java
public class DrawCircle extends JFrame {          // JFrame 对应窗口，可以理解成一个画框
    private MyPanel mp = null;                    // 定义一个面板

    public static void main(String[] args) {
        new DrawCircle();
        System.out.println("退出程序~");          // 会立即打印：main 结束了，但窗口（GUI 线程）还在
    }

    public DrawCircle() {
        mp = new MyPanel();                       // 初始化面板
        this.add(mp);                             // 把面板放入窗口（画框）
        this.setSize(400, 300);                   // 设置窗口大小
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // 点击窗口的 ×，程序完全退出
        this.setVisible(true);                    // 可以显示
    }
}

class MyPanel extends JPanel {                    // MyPanel 对象就是一个画板
    @Override
    public void paint(Graphics g) {               // 绘图方法，g 是画笔
        super.paint(g);                           // 调用父类方法完成初始化（不要省略）
        System.out.println("paint 方法被调用了~");
        g.drawOval(10, 10, 100, 100);             // 画一个圆
    }
}
```

**细节**

1. `super.paint(g)` 用于完成面板的初始化（清除背景等），**一般保留在第一行**。
2. 如果不写 `setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE)`，点击 × 只是把窗口隐藏，程序（JVM）并不会退出。
3. `setVisible(true)` 之后窗口才会显示，一般放在最后。
4. `main` 方法执行完立刻打印“退出程序~”，但程序没有结束 —— 因为 Swing 的事件分派线程（GUI 线程）仍在运行（结合第 17 章：进程要等所有用户线程结束才退出）。

### 2.2 绘图原理：paint 方法何时被调用

`Component` 类提供了两个和绘图相关的最重要的方法：

1. `paint(Graphics g)`：绘制组件的外观；
2. `repaint()`：刷新组件的外观。

当组件**第一次在屏幕显示**时，程序会自动调用 `paint()` 方法来绘制组件。在以下情况 `paint()` 会被调用：

1. 窗口最小化，再最大化（恢复显示）；
2. 窗口的大小发生变化；
3. 调用 `repaint()` 方法。

**细节**

1. `paint` 由系统自动调用，**不要自己直接调用 `paint`**，需要刷新时调用 `repaint()`。
2. `repaint()` 不会立刻同步执行 `paint`，而是向系统“申请”一次重绘，稍后由 GUI 线程调用 `paint`；连续多次 `repaint` 可能被合并成一次。
3. 运行 `DrawCircle` 并拖动窗口大小，会看到控制台多次输出“paint 方法被调用了~”，可以直观验证调用时机。
4. 动画/游戏的本质：**修改数据（坐标）→ `repaint()` → `paint` 按新数据重画**。

示例代码：`draw/DrawCircle.java`

### 2.3 Graphics 常用方法

| 方法 | 作用 | 参数含义 |
| --- | --- | --- |
| `drawLine(int x1, int y1, int x2, int y2)` | 画直线 | 起点 `(x1,y1)`，终点 `(x2,y2)` |
| `drawRect(int x, int y, int width, int height)` | 画矩形边框 | 左上角 + 宽高 |
| `drawOval(int x, int y, int width, int height)` | 画椭圆边框 | 外接矩形左上角 + 宽高；宽高相等即为圆 |
| `fillRect(int x, int y, int width, int height)` | 填充矩形 | 同上 |
| `fillOval(int x, int y, int width, int height)` | 填充椭圆 | 同上 |
| `fill3DRect(int x, int y, int w, int h, boolean raised)` | 填充 3D 效果矩形 | `raised` 为凸起/凹下，坦克轮子就是用它画的 |
| `draw3DRect(...)` | 画 3D 矩形边框 | 子弹用 `draw3DRect(x, y, 1, 1, false)` 画 |
| `drawImage(Image img, int x, int y, int w, int h, ImageObserver o)` | 画图片 | 左上角 + 显示宽高，最后一个参数一般传 `this` |
| `drawString(String str, int x, int y)` | 写字 | **`(x, y)` 是字符串左下角** |
| `setColor(Color c)` | 设置画笔颜色 | 如 `Color.red`、`Color.blue`、`Color.cyan`、`Color.yellow` |
| `setFont(Font font)` | 设置画笔字体 | `new Font("隶书", Font.BOLD, 50)`：字体名、样式、字号 |

```java
// 填充蓝色矩形
g.setColor(Color.blue);
g.fillRect(10, 10, 100, 100);

// 填充红色圆
g.setColor(Color.red);
g.fillOval(10, 10, 100, 100);

// 写字："北京你好" 的左下角在 (100, 100)
g.setColor(Color.red);
g.setFont(new Font("隶书", Font.BOLD, 50));
g.drawString("北京你好", 100, 100);
```

**注意**

1. `setColor`、`setFont` 设置后对**之后的所有绘制**生效，直到再次设置；所以画不同颜色的东西前要重新 `setColor`（第 20 章 `showInfo` 中画完坦克后需要“重新设置成黑色”就是这个原因）。
2. 画笔默认颜色是黑色。
3. `drawString` 的 y 是基线位置，如果 y 设为 0，文字会画到可视区外面看不到。

### 2.4 画图片

```java
// 1. 获取图片资源，"/bg.png" 表示从类路径根目录（项目 src 根目录下的资源会被编译到这里）获取
Image image = Toolkit.getDefaultToolkit().getImage(Panel.class.getResource("/bg.png"));
// 2. 画图片：左上角 (10,10)，显示大小 175×221
g.drawImage(image, 10, 10, 175, 221, this);
```

**细节**

1. 路径以 `/` 开头表示从**类路径根目录**查找，图片需放在 `src` 根目录下（编译后会复制到 `out` 输出目录）。
2. 如果找不到资源，`getResource` 返回 `null`，图片画不出来。
3. 最后一个参数 `ImageObserver` 传 `this`（`JPanel` 实现了该接口），图片异步加载完成后会通知面板重绘。
4. 这种方式在第 18 章坦克大战中用于画**爆炸效果**（`bomb_1.gif` ~ `bomb_3.gif`）。

---

## 三、Java 事件处理机制

### 3.1 入门案例：键盘控制小球移动

```java
public class BallMove extends JFrame {
    MyPanel mp = null;
    public BallMove() {
        mp = new MyPanel();
        this.add(mp);
        this.setSize(400, 300);
        // 窗口 JFrame 对象可以监听键盘事件，即可以监听到面板发生的键盘事件
        this.addKeyListener(mp);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setVisible(true);
    }
}

// KeyListener 是监听器，可以监听键盘事件
class MyPanel extends JPanel implements KeyListener {
    int x = 10;   // 为了让小球可以移动，把它左上角的坐标 (x,y) 设置成变量
    int y = 10;

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        g.fillOval(x, y, 20, 20);   // 默认黑色
    }

    @Override
    public void keyTyped(KeyEvent e) { }      // 有字符输出时触发

    @Override
    public void keyPressed(KeyEvent e) {      // 某个键按下时触发
        // 在 Java 中，会给每一个键分配一个值（int）
        if (e.getKeyCode() == KeyEvent.VK_DOWN) {        // 向下箭头
            y++;
        } else if (e.getKeyCode() == KeyEvent.VK_UP) {
            y--;
        } else if (e.getKeyCode() == KeyEvent.VK_LEFT) {
            x--;
        } else if (e.getKeyCode() == KeyEvent.VK_RIGHT) {
            x++;
        }
        this.repaint();   // 让面板重绘，否则坐标变了画面不变
    }

    @Override
    public void keyReleased(KeyEvent e) { }   // 某个键释放（松开）时触发
}
```

### 3.2 事件处理机制：委派事件模型

Java 事件处理采取的是 **“委派事件模型”**：当事件发生时，产生事件的对象（事件源）会把此“信息”传递给“事件的监听者”处理。这里所说的“信息”实际上就是 `java.awt.event` 包中某个类所创建的对象，称为“事件对象”。

```
  事件源（如 JFrame/按钮）
        │  用户操作（按键、点击……）
        ▼
  产生事件对象（KeyEvent / MouseEvent ……）
        │  传递给已注册的监听器
        ▼
  事件监听器（实现 KeyListener 的 MyPanel）
        │  调用对应方法：keyPressed(KeyEvent e)
        ▼
  在方法中处理：修改 x / y → repaint()
```

### 3.3 三个核心概念

| 概念 | 说明 | 本例中 |
| --- | --- | --- |
| 事件源 | 一个产生事件的对象，比如按钮、窗口等 | `BallMove`（`JFrame`） |
| 事件 | 承载事件源状态改变时的对象。比如键盘事件、鼠标事件、窗口事件等，会生成一个事件对象，该对象保存着当前事件的很多信息，比如 `KeyEvent` 对象含有被按下键的 Code 值 | `KeyEvent e`，`e.getKeyCode()` |
| 事件监听器接口 | 当事件源产生一个事件，可以传送给事件监听者处理；事件监听者实际上就是一个类，该类实现了某个事件监听器接口 | `MyPanel implements KeyListener` |

**常见事件类型**（`java.awt.event` 包）：`ActionEvent`、`KeyEvent`、`MouseEvent`、`WindowEvent`、`FocusEvent`、`TextEvent`、`AdjustmentEvent`、`ComponentEvent`、`ContainerEvent`、`ItemEvent` 等。

**常见监听器接口**：`KeyListener`（键盘）、`MouseListener`（鼠标）、`WindowListener`（窗口）、`ActionListener`（动作）等，源码中 `import` 了 `MouseListener`、`WindowListener` 作为示意。

### 3.4 KeyListener 的三个方法

| 方法 | 触发时机 |
| --- | --- |
| `keyTyped(KeyEvent e)` | 有字符输出（键入一个字符）时 |
| `keyPressed(KeyEvent e)` | 某个键**按下**时（按住不放会重复触发） |
| `keyReleased(KeyEvent e)` | 某个键**释放（松开）**时 |

**使用细节**

1. 实现接口就**必须实现全部 3 个方法**，不需要的方法留空即可。
2. 一个类可以实现多种监听器接口，例如 `MyPanel extends JPanel implements KeyListener, Runnable`（第 18 章）。
3. **必须注册监听器**：`this.addKeyListener(mp)` —— 让 `JFrame` 监听键盘事件并交给 `mp` 处理；不注册则按键没有任何反应。
4. 每个键对应一个 `int` 键码，用常量比较：`KeyEvent.VK_UP/VK_DOWN/VK_LEFT/VK_RIGHT`（方向键）、`KeyEvent.VK_W/VK_A/VK_S/VK_D/VK_J` 等。可以先 `System.out.println(e.getKeyCode())` 查看键码。
5. 修改坐标后必须调用 `repaint()` 才能看到效果。

示例代码：`event_/BallMove.java`

---

## 四、坦克大战 0.1（tankgame）：画出我方坦克

### 新增需求

在 1000×750 的黑色游戏区域中画出一辆我方坦克（方向向上）。

### 实现思路（面向对象封装）

| 类 | 职责 |
| --- | --- |
| `Tank` | 坦克父类，封装坐标 `x`、`y`（私有 + getter/setter） |
| `Hero extends Tank` | 我方坦克 |
| `MyPanel extends JPanel` | 游戏绘图区域，持有 `Hero`，在 `paint` 中绘制 |
| `HspTankGame01 extends JFrame` | 游戏窗口，`main` 入口 |

### 关键代码

```java
// MyPanel
Hero hero = null;
public MyPanel() {
    hero = new Hero(100, 100);              // 初始化自己的坦克
}

@Override
public void paint(Graphics g) {
    super.paint(g);
    g.fillRect(0, 0, 1000, 750);            // 填充矩形作为背景，默认黑色
    drawTank(hero.getX(), hero.getY(), g, 0, 0);   // 画坦克-封装方法
}

/**
 * @param x      坦克的左上角 x 坐标
 * @param y      坦克的左上角 y 坐标
 * @param g      画笔
 * @param direct 坦克方向（上下左右）
 * @param type   坦克类型
 */
public void drawTank(int x, int y, Graphics g, int direct, int type) {
    switch (type) {                       // 根据坦克类型设置颜色
        case 0: g.setColor(Color.cyan);   break;   // 我们的坦克
        case 1: g.setColor(Color.yellow); break;   // 敌人的坦克
    }
    switch (direct) {                     // 根据方向绘制
        case 0: // 向上
            g.fill3DRect(x, y, 10, 60, false);           // 左边轮子
            g.fill3DRect(x + 30, y, 10, 60, false);      // 右边轮子
            g.fill3DRect(x + 10, y + 10, 20, 40, false); // 盖子（车身）
            g.fillOval(x + 10, y + 20, 20, 20);          // 圆形盖子
            g.drawLine(x + 20, y + 30, x + 20, y);       // 炮筒
            break;
        default:
            System.out.println("暂时没有处理");
    }
}
```

### 坦克的几何结构（方向向上时）

```
x      x+10    x+30  x+40
┌──┐ ┌──────┐ ┌──┐   y
│轮│ │  ┃   │ │轮│   ← 炮筒从 (x+20, y+30) 画到 (x+20, y)
│子│ │ (●)  │ │子│   ← 圆盖 fillOval(x+10, y+20, 20, 20)
│  │ │      │ │  │   ← 车身 (x+10, y+10) 20×40
└──┘ └──────┘ └──┘   y+60
```

整个坦克占据一个 **宽 40、高 60** 的矩形（左上角为 `(x, y)`）；这个尺寸后面做**命中检测**和**碰撞检测**时会反复用到。

### 注意点

1. 把画坦克封装成 `drawTank` 方法，用参数区分方向和类型，敌我坦克都可复用。
2. 坦克的所有部件都**以左上角 `(x, y)` 为基准**计算偏移，坦克移动时只需修改 `x, y`。

示例代码：`tankgame/`

---

## 五、坦克大战 0.2（tankgame2）：四个方向 + 键盘控制 + 敌人坦克

### 新增需求

1. 坦克可以朝上、右、下、左四个方向绘制；
2. 用 **W / D / S / A** 键控制我方坦克转向并移动；
3. 画出 3 辆敌人坦克（不同颜色）。

### 实现思路

1. **`Tank` 增加属性**：`direct`（方向，`0 上 1 右 2 下 3 左`）、`speed`（速度，默认 1），以及 `moveUp/moveRight/moveDown/moveLeft` 四个移动方法（把移动逻辑封装进坦克，而不是在面板里直接改坐标）。
2. **`drawTank` 补全四个方向**：上/下方向占 40×60，左/右方向占 60×40。
3. **键盘控制**：`MyPanel` 实现 `KeyListener`，在 `keyPressed` 中判断按键 → 先改方向，再移动 → `repaint()`；窗口中 `this.addKeyListener(mp)` 注册监听。
4. **敌人坦克**：新增 `EnemyTank extends Tank`；因为敌人有多个，用集合 **`Vector<EnemyTank>`** 保存，在构造器中循环创建，`paint` 中遍历绘制。选用 `Vector` 是因为它是**线程安全**的，后续版本敌人坦克会各自成为线程。

### 关键代码

```java
// Tank：方向 + 速度 + 移动方法
private int direct = 0;   // 坦克方向 0 上 1 右 2 下 3 左
private int speed = 1;
public void moveUp()    { y -= speed; }
public void moveRight() { x += speed; }
public void moveDown()  { y += speed; }
public void moveLeft()  { x -= speed; }
```

```java
// drawTank 四个方向
switch (direct) {
    case 0: // 向上（40×60）
        g.fill3DRect(x, y, 10, 60, false);
        g.fill3DRect(x + 30, y, 10, 60, false);
        g.fill3DRect(x + 10, y + 10, 20, 40, false);
        g.fillOval(x + 10, y + 20, 20, 20);
        g.drawLine(x + 20, y + 30, x + 20, y);            // 炮口在上
        break;
    case 1: // 向右（60×40）
        g.fill3DRect(x, y, 60, 10, false);                // 上边轮子
        g.fill3DRect(x, y + 30, 60, 10, false);           // 下边轮子
        g.fill3DRect(x + 10, y + 10, 40, 20, false);
        g.fillOval(x + 20, y + 10, 20, 20);
        g.drawLine(x + 30, y + 20, x + 60, y + 20);       // 炮口在右
        break;
    case 2: // 向下：车身同向上，炮筒画到 (x+20, y+60)
        ...
        g.drawLine(x + 20, y + 30, x + 20, y + 60);
        break;
    case 3: // 向左：车身同向右，炮筒画到 (x, y+20)
        ...
        g.drawLine(x + 30, y + 20, x, y + 20);
        break;
}
```

| 方向 | `direct` | 占据矩形 | 炮筒终点（子弹出发点） |
| --- | --- | --- | --- |
| 上 | 0 | 40×60 | `(x+20, y)` |
| 右 | 1 | 60×40 | `(x+60, y+20)` |
| 下 | 2 | 40×60 | `(x+20, y+60)` |
| 左 | 3 | 60×40 | `(x, y+20)` |

（炮筒终点在第 18 章用作子弹的初始坐标。）

```java
// 键盘控制：处理 W D S A 键按下的情况
@Override
public void keyPressed(KeyEvent e) {
    if (e.getKeyCode() == KeyEvent.VK_W) {          // 按下 W 键
        hero.setDirect(0);                          // 改变坦克的方向
        hero.moveUp();                              // 修改坦克坐标 y -= speed
    } else if (e.getKeyCode() == KeyEvent.VK_D) {   // 向右
        hero.setDirect(1);
        hero.moveRight();
    } else if (e.getKeyCode() == KeyEvent.VK_S) {   // 向下
        hero.setDirect(2);
        hero.moveDown();
    } else if (e.getKeyCode() == KeyEvent.VK_A) {   // 向左
        hero.setDirect(3);
        hero.moveLeft();
    }
    this.repaint();                                 // 让面板重绘
}
```

```java
// 敌人坦克：Vector 保存
Vector<EnemyTank> enemyTanks = new Vector<>();
int enemyTankSize = 3;

public MyPanel() {
    hero = new Hero(100, 100);
    for (int i = 0; i < enemyTankSize; i++) {
        EnemyTank enemyTank = new EnemyTank((100 * (i + 1)), 0);  // x = 100, 200, 300；y = 0
        enemyTank.setDirect(2);                                   // 方向朝下
        enemyTanks.add(enemyTank);
    }
}

// paint 中
drawTank(hero.getX(), hero.getY(), g, hero.getDirect(), 1);       // 我方：type 1 黄色
for (int i = 0; i < enemyTanks.size(); i++) {                    // 遍历 Vector 画敌人
    EnemyTank enemyTank = enemyTanks.get(i);
    drawTank(enemyTank.getX(), enemyTank.getY(), g, enemyTank.getDirect(), 0); // 敌人：type 0 青色
}
```

```java
// HspTankGame02 窗口
this.addKeyListener(mp);   // 让 JFrame 监听 mp 的键盘事件
```

### 注意点

1. 在 `tankgame2` 中 `type` 的含义与 0.1 版相反：**0 = 敌人（cyan）、1 = 我的（yellow）**，后续版本沿用这个约定。
2. 按键时要**先 `setDirect` 再移动**，否则坦克会朝旧方向移动一步后才转向。
3. 本版还**没有边界限制**，坦克可以开出窗口（第 18 章 `tankgame4` 加入）。
4. `speed` 默认 1，按一次键只移动 1 像素，可通过 `setSpeed` 调快。
5. 本版画面只在按键时 `repaint`，还没有自动刷新的线程（第 18 章加入面板线程）。

示例代码：`tankgame2/`

---

## 面试重点

> Java GUI（AWT/Swing）在后端面试中不算主流考点，但本章涉及的**绘制机制、事件分派线程（EDT）、委派事件模型与观察者模式、适配器模式**是常被追问的通用知识，也是讲解坦克大战项目时的必备话术。标注：【高频】常问；【中频】追问或了解。

### 一、AWT / Swing 与绘图机制

### Q1：AWT 和 Swing 有什么区别？【中频】

| 对比项 | AWT（`java.awt`） | Swing（`javax.swing`） |
| --- | --- | --- |
| 组件类型 | **重量级**组件：每个组件对应一个操作系统原生控件（peer） | **轻量级**组件（`JComponent` 子类）：由 Java 自己绘制，只有顶层容器 `JFrame/JDialog/JWindow` 是重量级的 |
| 外观 | 依赖操作系统，不同平台显示不一致 | 可插拔外观（Look and Feel），跨平台一致 |
| 组件丰富度 | 少（只有各平台都有的控件） | 多（`JTable`、`JTree` 等） |
| 命名 | `Frame`、`Panel`、`Button` | 加前缀 J：`JFrame`、`JPanel`、`JButton` |
| 关系 | 基础 | **建立在 AWT 之上**：`JComponent extends java.awt.Container`，事件模型、`Graphics`、布局管理器都沿用 AWT |

本章用的是 Swing 的 `JFrame` + `JPanel`，但 `Graphics`、`KeyListener`、`KeyEvent` 都来自 AWT 包。补充：Swing 目前处于维护状态，新的桌面项目更多选择 JavaFX（JDK 11 起已从 JDK 中拆出，独立为 OpenJFX）。

### Q2：`paint()`、`repaint()`、`update()` 三者是什么关系？【高频】

- `paint(Graphics g)`：真正执行绘制的方法，由系统在需要时回调（调用时机详见上文第二节 2.2）。
- `repaint()`：**请求**重绘，把重绘请求放入队列后立即返回，不会同步调用 `paint`。
- `update(Graphics g)`：AWT 中 `repaint()` 触发的中间环节。
- 调用链：
  - **AWT**：`repaint()` → 事件队列中产生 `PaintEvent` → 事件分派线程调用 `update(g)` → `paint(g)`。重量级容器（如 `Frame`/`Panel`）的 `update()` 会**先用背景色清空区域再调用 `paint()`**，这是 AWT 动画闪烁的主要原因（见 Q9）。
  - **Swing**：`repaint()` → 请求交给 `RepaintManager` 合并 → 在 EDT 上调用 `paint(g)`；`JComponent` 重写了 `update()`，只是直接调用 `paint()`，不再清背景。
- `JComponent.paint(g)` 内部依次调用 `paintComponent(g)`（画自身）→ `paintBorder(g)`（画边框）→ `paintChildren(g)`（画子组件）。

### Q3：为什么不直接调用 `paint()`，而是调用 `repaint()`？【中频】

1. **线程问题**：绘制必须在 GUI 线程（EDT）上进行；`repaint()` 可以在任何线程调用（Swing 文档说明它是线程安全的），真正的绘制由系统安排到 EDT 执行。坦克大战中面板线程每 100ms 调 `repaint()` 正是利用了这一点。
2. **Graphics 对象由系统提供**：`paint` 需要一个正确设置了裁剪区域、坐标原点的 `Graphics`，自己 `getGraphics()` 画上去的内容在下次系统重绘时就会被覆盖掉。
3. **合并请求提升性能**：短时间内多次 `repaint()` 会被合并成一次绘制，避免无意义的重复绘制。
4. **配合双缓冲**：Swing 的 `RepaintManager` 负责离屏缓冲，绕过它直接画会失去双缓冲效果。

### Q4：自定义绘制应该重写 `paint()` 还是 `paintComponent()`？为什么第一行要调用 `super`？【中频】

- 在 Swing 中，官方推荐重写 **`paintComponent(Graphics g)`**，因为 `JComponent.paint()` 还负责画边框和子组件；重写 `paint()` 时若不调用 `super.paint(g)`，边框和子组件就不会被画出来。课程中重写 `JPanel.paint()` 并调用 `super.paint(g)` 也能正常工作，因为面板中没有子组件。
- 第一行调用 `super.paint(g)` / `super.paintComponent(g)` 的作用是**先清空背景**（不透明组件会用背景色填充整个区域），否则上一帧的图形会残留，坦克移动时会留下“拖影”。

### Q5：什么是事件分派线程（EDT）？Swing 是线程安全的吗？【高频】

- Swing 采用**单线程模型**：所有的事件回调（如 `keyPressed`、`actionPerformed`）和绘制（`paint`）都在同一个线程 **EDT（Event Dispatch Thread）** 上执行，事件按队列顺序逐个处理。
- **Swing 组件绝大多数不是线程安全的**，规定对组件的创建和修改应在 EDT 上进行。
- 规范写法：GUI 的创建也放到 EDT 中执行：

  ```java
  public static void main(String[] args) {
      SwingUtilities.invokeLater(() -> new HspTankGame02()); // 异步提交到 EDT，立即返回
  }
  ```

  - `SwingUtilities.invokeLater(r)`：把任务放到事件队列末尾，**异步**执行；
  - `SwingUtilities.invokeAndWait(r)`：**同步**等待 EDT 执行完（不能在 EDT 内调用，否则抛 `Error`）。
- **不要在 EDT 上做耗时操作**（如 `sleep`、网络、大文件 I/O），否则事件无法处理、界面“卡死”。耗时任务应放到后台线程，可用 `SwingWorker`（`doInBackground()` 在后台线程执行，`done()`/`process()` 回到 EDT 更新界面）。
- 结合项目：键盘回调在 EDT 中修改坦克坐标，第 18 章的子弹线程、面板线程在其他线程中修改数据，**多线程同时读写共享数据**本身存在线程安全隐患（详见第 18 章面试重点）。

### 二、事件处理与设计模式

### Q6：说说 Java 的事件处理机制（委派事件模型）。【高频】

- 三要素：**事件源**（产生事件的组件）、**事件对象**（`KeyEvent` 等，封装事件信息）、**事件监听器**（实现 `XxxListener` 接口的对象）。
- 流程：监听器先通过 `addXxxListener()` **注册**到事件源 → 用户操作产生事件 → 操作系统事件被封装成事件对象放入**事件队列（`EventQueue`）** → EDT 取出事件，分派给事件源上注册的所有监听器，调用对应方法（如 `keyPressed`）。
- “委派”的含义：事件源自己不处理事件，而是**委托**给监听器处理，实现了事件产生与事件处理的**解耦**；一个事件源可注册多个监听器，一个监听器也可监听多个事件源。
- 三要素对照表详见上文第三节 3.2、3.3。

### Q7：监听器机制体现了什么设计模式？【中频】

**观察者模式（Observer）**，也叫发布-订阅模式：

| 观察者模式角色 | Java 事件模型中的对应 |
| --- | --- |
| 被观察者 / 主题（Subject） | 事件源（`JFrame`、`JButton`） |
| 观察者（Observer） | 监听器（`KeyListener` 实现类，如 `MyPanel`） |
| 注册 / 移除观察者 | `addKeyListener()` / `removeKeyListener()` |
| 通知观察者 | 事件发生时回调 `keyPressed(e)`，事件对象 `e` 携带数据（推模型） |

- 优点：主题与观察者松耦合，可动态增删观察者。
- 同类应用：Spring 的 `ApplicationEvent` + `ApplicationListener`、JavaBeans 的 `PropertyChangeListener`。补充：JDK 自带的 `java.util.Observer`/`Observable` 已在 **JDK 9 被标记废弃**。

### Q8：`KeyAdapter`、`WindowAdapter` 这类适配器类有什么作用？【中频】

- 问题：实现监听器接口必须实现**全部**抽象方法，如 `KeyListener` 有 3 个、`WindowListener` 有 7 个，大多数方法只能留空（上文第三节 3.4 中 `keyTyped`、`keyReleased` 就是空实现）。
- 适配器类是实现了对应接口、所有方法都为**空实现的抽象类**，使用时继承它，只重写关心的方法即可，通常配合**匿名内部类**：

  ```java
  frame.addWindowListener(new WindowAdapter() {
      @Override
      public void windowClosing(WindowEvent e) { /* 只重写需要的方法 */ }
  });
  ```

- 这是“**缺省适配器模式**”（接口适配器）的应用。
- 局限：适配器是类，Java 单继承，`MyPanel` 已经继承了 `JPanel`，就不能再继承 `KeyAdapter`，所以课程中只能 `implements KeyListener`（也可以用内部类继承适配器）。
- 补充：JDK 8 起接口可以有 `default` 方法，新设计的接口可以直接提供默认空实现，但 AWT 的这些老接口为了兼容没有改动。第 20 章窗口关闭存盘就用到了 `WindowAdapter`。

### Q9：游戏/动画画面闪烁的原因是什么？如何用双缓冲解决？【中频】

- 原因：每帧绘制时先**清空背景**再逐个绘制图形，屏幕上会短暂显示“空白背景”或“画了一半”的画面，刷新频繁时就表现为闪烁（AWT 中 `update()` 清背景是典型原因）。
- **双缓冲**：先在一块**内存中的离屏图像**上画完整的一帧，再把这张图像一次性画到屏幕上，屏幕上永远只出现完整的画面。
- Swing 的 `JComponent` **默认开启双缓冲**（`JPanel` 的无参构造器即 `doubleBuffered = true`，由 `RepaintManager` 管理缓冲区），所以课程中用 `JPanel` 基本不会闪烁；若使用 AWT 的 `Frame`/`Canvas` 绘图，需要手动实现：

  ```java
  private Image offScreen;
  @Override
  public void update(Graphics g) {                 // AWT 中重写 update，避免清背景
      if (offScreen == null) offScreen = createImage(getWidth(), getHeight());
      Graphics og = offScreen.getGraphics();
      og.setColor(getBackground());
      og.fillRect(0, 0, getWidth(), getHeight());  // 在离屏图像上清背景
      paint(og);                                   // 在离屏图像上画一帧
      og.dispose();
      g.drawImage(offScreen, 0, 0, null);          // 一次性贴到屏幕
  }
  ```

- 进阶：AWT 还提供 `BufferStrategy`（`createBufferStrategy(2)`）做页面翻转式的多缓冲，常用于主动渲染的游戏循环。

### Q10：按键没有反应可能是什么原因？`keyPressed` 和 `keyTyped` 有什么区别？【中频】

- 按键无反应的常见原因：
  1. 没有调用 `addXxxListener()` 注册监听器；
  2. **焦点问题**：键盘事件只会发给**拥有键盘焦点**的组件。课程中把监听器注册在 `JFrame` 上（`this.addKeyListener(mp)`），窗口获得焦点即可收到事件；若注册在 `JPanel` 上，需要 `setFocusable(true)` 并 `requestFocusInWindow()`；
  3. 修改了数据但没有调用 `repaint()`，画面不变。
- Swing 更推荐使用 **Key Bindings**（`getInputMap().put(KeyStroke, name)` + `getActionMap().put(name, action)`），可以指定在组件获得焦点、祖先获得焦点或窗口获得焦点时生效，避免焦点问题。
- `keyPressed`/`keyReleased` 是“按键”级别的低层事件，所有键（包括方向键、Shift）都会触发，用 `getKeyCode()` 判断；`keyTyped` 是“字符输入”级别的事件，只有能产生字符的键才触发，应使用 `getKeyChar()`，此时 `getKeyCode()` 返回 `VK_UNDEFINED`。所以游戏中控制方向必须用 `keyPressed`。

---

## 本章重点回顾

- [ ] Java 绘图坐标系：原点在左上角，x 向右、y 向下，单位像素；图形的 `(x,y)` 是左上角，`drawString` 的 `(x,y)` 是左下角。
- [ ] 绘图三件套：`JFrame`（画框）+ `JPanel`（画板，重写 `paint`）+ `Graphics`（画笔）；`paint` 第一行 `super.paint(g)`。
- [ ] `paint` 被调用的时机：首次显示、最小化后恢复、窗口大小改变、调用 `repaint()`。
- [ ] 掌握 `Graphics` 常用方法：`drawLine/drawRect/drawOval/fillRect/fillOval/fill3DRect/drawImage/drawString/setColor/setFont`。
- [ ] 画图片：`Toolkit.getDefaultToolkit().getImage(Panel.class.getResource("/xx.png"))` + `drawImage`。
- [ ] 事件处理采用委派事件模型：事件源 → 事件对象 → 事件监听器。
- [ ] `KeyListener` 的 3 个方法（`keyTyped/keyPressed/keyReleased`），用 `e.getKeyCode()` 与 `KeyEvent.VK_XXX` 比较；必须 `addKeyListener` 注册；改完数据要 `repaint()`。
- [ ] 坦克大战 0.1：`Tank`/`Hero` 封装坐标，`drawTank(x, y, g, direct, type)` 封装绘制；坦克占 40×60。
- [ ] 坦克大战 0.2：`direct`/`speed` 与四个移动方法；四方向绘制（上下 40×60，左右 60×40）；WDSA 控制；`Vector<EnemyTank>` 保存多个敌人并遍历绘制。
