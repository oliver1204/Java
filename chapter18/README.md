# 第 18 章 坦克大战（2）—— 用多线程让游戏动起来 学习笔记

> 本章是第 17 章多线程知识在坦克大战中的综合应用，源码位于 `src/com/hspedu/` 下：
> - `tankgame3/`：坦克大战 0.3 —— 我方坦克按 J 发射子弹（子弹线程 + 面板重绘线程）
> - `tankgame4/`：坦克大战 0.4 —— 击中敌人、爆炸效果、敌人随机移动并发射子弹、敌人击中我方、边界限制、（多发子弹思路）
>
> 前置知识：第 16 章的绘图（`paint`/`repaint`/`Graphics`）、事件处理（`KeyListener`）、`drawTank` 方法；第 17 章的 `Runnable`、`Thread.sleep`、通知线程退出。

---

## 一、整体设计思想：一切会动的东西都是线程

| 对象 | 是否线程 | 线程做什么 | 引入版本 |
| --- | --- | --- | --- |
| `MyPanel`（绘图区） | 是（实现 `Runnable`） | 每隔 100ms 检测碰撞并 `repaint()` 刷新画面 | 0.3 |
| `Shot`（子弹） | 是（实现 `Runnable`） | 每隔 50ms 按方向移动坐标，越界或击中后退出 | 0.3 |
| `EnemyTank`（敌人坦克） | 是（实现 `Runnable`） | 随机移动、子弹消亡后补发子弹 | 0.4 |
| `Hero`（我方坦克） | 否 | 由键盘事件驱动移动 | — |
| `Bomb`（炸弹） | 否 | 仅保存数据，由 `paint` 驱动生命值递减 | 0.4 |

核心模式：**各线程只负责修改数据（坐标、存活状态）→ 面板线程定时 `repaint()` → `paint` 根据最新数据把所有对象重新画一遍**。数据与绘制分离，这是游戏/动画开发的基本思路。

```
 键盘事件(GUI线程) ──改 hero 坐标/发射子弹──┐
 Shot 线程 ×N     ──改子弹 x,y / isLive────┤
 EnemyTank 线程×3 ──改敌人坐标/方向/补子弹──┼──▶ 共享数据（hero、enemyTanks、bombs ...）
 MyPanel 线程     ──hitXxx() 检测碰撞──────┘          │
        │ 每 100ms repaint()                           ▼
        └──────────────────────────────────▶ paint(g) 按数据绘制全部对象
```

---

## 二、坦克大战 0.3（tankgame3）：我方发射子弹

### 2.1 新增需求

按下 **J** 键，我方坦克沿炮筒方向发射一颗子弹，子弹连续移动，飞出边界后消失。

### 2.2 实现思路

1. 子弹要“自己动”，与坦克的移动互不干扰 → 子弹是一个**线程**：新建 `Shot implements Runnable`，在 `run` 中循环“休眠 → 按方向改坐标 → 判断越界”。
2. 子弹的初始位置在**炮筒的末端**，与坦克方向有关；子弹方向 = 坦克当前方向。
3. `Hero` 持有一个 `Shot` 引用，`shotEnemyTank()` 方法根据坐标和方向创建 `Shot` 并**启动线程**。
4. 子弹坐标在别的线程中变化，但画面只有调用 `repaint()` 时才会重画 → 让 **`MyPanel` 也实现 `Runnable`**，在 `run` 中每隔 100ms 调用一次 `repaint()`，不停地重绘子弹。
5. `paint` 中判断子弹存在且存活时，把子弹画出来。

### 2.3 关键代码

**① 子弹类 Shot**

```java
public class Shot implements Runnable {
    int x;                 // 子弹 x 坐标
    int y;                 // 子弹 y 坐标
    int direct = 0;        // 子弹方向
    int speed = 2;         // 子弹的速度
    boolean isLive = true; // 子弹是否还存活

    public Shot(int x, int y, int direct) { ... }

    @Override
    public void run() {    // 射击
        while (true) {
            try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
            switch (direct) {               // 根据方向改变 x, y 坐标
                case 0: y -= speed; break;  // 上
                case 1: x += speed; break;  // 右
                case 2: y += speed; break;  // 下
                case 3: x -= speed; break;  // 左
            }
            // 当子弹移动到面板的边界时，就应该销毁（把启动的子弹线程销毁）
            if (!(x >= 0 && x <= 1000 && y >= 0 && y <= 750)) {
                isLive = false;
                break;                      // 退出循环 → run 结束 → 线程结束
            }
        }
    }
}
```

要点：
- “销毁子弹线程”就是**让 `run` 方法结束**（第 17 章“通知线程退出”的思想），同时把 `isLive` 置为 `false`，让 `paint` 不再画它。
- 速度由“每次移动的像素 `speed`”和“休眠间隔 50ms”共同决定：每秒约移动 `2 × 20 = 40` 像素。

**② Hero 发射子弹：根据方向确定子弹初始位置**

```java
public class Hero extends Tank {
    Shot shot = null;   // 表示一个射击（线程）

    public void shotEnemyTank() {
        switch (getDirect()) {   // 得到 Hero 对象方向
            case 0: shot = new Shot(getX() + 20, getY(), 0);      break; // 向上
            case 1: shot = new Shot(getX() + 60, getY() + 20, 1); break; // 向右
            case 2: shot = new Shot(getX() + 20, getY() + 60, 2); break; // 向下
            case 3: shot = new Shot(getX(), getY() + 20, 3);      break; // 向左
        }
        new Thread(shot).start();   // 启动 Shot 线程
    }
}
```

子弹初始坐标就是第 16 章 `drawTank` 中**炮筒的终点**：

| 方向 | 子弹初始坐标 |
| --- | --- |
| 上 0 | `(x+20, y)` |
| 右 1 | `(x+60, y+20)` |
| 下 2 | `(x+20, y+60)` |
| 左 3 | `(x, y+20)` |

**③ 键盘：按 J 发射**

```java
if (e.getKeyCode() == KeyEvent.VK_J) {
    hero.shotEnemyTank();
}
this.repaint();
```

**④ MyPanel 成为线程，定时重绘**

```java
// 为了让 Panel 不停地重绘子弹，需要将 MyPanel 实现 Runnable，当作一个线程使用
public class MyPanel extends JPanel implements KeyListener, Runnable {
    @Override
    public void paint(Graphics g) {
        ...
        // 画出 hero 射击的子弹
        if (hero.shot != null && hero.shot.isLive == true) {
            g.draw3DRect(hero.shot.x, hero.shot.y, 1, 1, false);
        }
        ...
    }

    @Override
    public void run() {   // 每隔 100 毫秒，重绘区域，刷新绘图区域，子弹就移动
        while (true) {
            try { Thread.sleep(100); } catch (InterruptedException e) { e.printStackTrace(); }
            this.repaint();
        }
    }
}

// HspTankGame03 构造器中启动面板线程
mp = new MyPanel();
Thread thread = new Thread(mp);   // 将 mp 放入 Thread 并启动
thread.start();
this.add(mp);
```

### 2.4 注意点

1. `hero.shot != null` 判断不能少：没按 J 之前 `shot` 为 `null`，直接访问 `shot.isLive` 会抛 `NullPointerException`。
2. `MyPanel` 已经继承了 `JPanel`，只能用**实现 `Runnable`** 的方式成为线程（单继承限制，正好呼应第 17 章）。
3. 面板刷新间隔（100ms）要和子弹移动间隔（50ms）配合，刷新太慢画面会卡顿。
4. 本版的问题：`Hero` 只有一个 `shot` 引用，**连续按 J 会新建子弹并覆盖引用**，旧子弹线程仍在跑但不再被绘制（0.4 版通过“子弹消亡后才能再发射”解决）。

示例代码：`tankgame3/`

---

## 三、坦克大战 0.4（tankgame4）：击中、爆炸、敌人动起来

### 3.1 新增需求总览

1. 敌人坦克出生时就带一颗子弹并发射；
2. 我方子弹击中敌人坦克，敌人坦克消失，并出现**爆炸效果**；
3. 敌人坦克**自由随机移动**；
4. 我方坦克和敌人坦克移动时都**不能超出边界**；
5. 我方坦克在子弹消亡后才能发射下一颗（源码中也给出了“最多 5 颗子弹”的多发方案）；
6. 敌人坦克的子弹消亡后，可以再发射子弹；
7. 敌人坦克击中我方坦克时，我方坦克消失并爆炸。

为支持“存活/消失”，`Tank` 父类新增属性：

```java
boolean isLive = true;   // 坦克是否存活（Hero、EnemyTank 都继承）
```

---

### 3.2 需求一：敌人坦克发射子弹

**实现思路**

1. 每个敌人坦克可以拥有多颗子弹 → 在 `EnemyTank` 中用 **`Vector<Shot> shots`** 保存（`Vector` 线程安全，多个线程会同时读写它）。
2. 在 `MyPanel` 构造器中创建敌人坦克时，同时创建一颗子弹，加入该坦克的 `shots`，并启动子弹线程。
3. `paint` 中遍历每个敌人坦克的 `shots` 绘制；**子弹已失效就从 Vector 中移除**。

```java
// MyPanel 构造器
for (int i = 0; i < enemyTankSize; i++) {
    EnemyTank enemyTank = new EnemyTank((100 * (i + 1)), 0);
    enemyTank.setDirect(2);
    new Thread(enemyTank).start();                    // 启动敌人坦克线程，让它动起来
    Shot shot = new Shot(enemyTank.getX() + 20, enemyTank.getY() + 60, enemyTank.getDirect());
    enemyTank.shots.add(shot);                        // 加入 enemyTank 的 Vector 成员
    new Thread(shot).start();                         // 启动 shot 对象
    enemyTanks.add(enemyTank);
}

// paint：画出敌人坦克及其所有子弹
for (int i = 0; i < enemyTanks.size(); i++) {
    EnemyTank enemyTank = enemyTanks.get(i);
    if (enemyTank.isLive) {                           // 当敌人坦克存活时才画
        drawTank(enemyTank.getX(), enemyTank.getY(), g, enemyTank.getDirect(), 0);
        for (int j = 0; j < enemyTank.shots.size(); j++) {
            Shot shot = enemyTank.shots.get(j);
            if (shot.isLive) {
                g.draw3DRect(shot.x, shot.y, 1, 1, false);
            } else {
                enemyTank.shots.remove(shot);         // 从 Vector 移除
            }
        }
    }
}
```

---

### 3.3 需求二：我方子弹击中敌人坦克（命中检测）

**实现思路**

1. 判断方式：子弹是一个点 `(s.x, s.y)`，坦克是一个矩形区域，**子弹坐标落在坦克矩形内即为击中**。
2. 坦克矩形区域与方向有关（第 16 章结论）：

   | 坦克方向 | x 范围 | y 范围 |
   | --- | --- | --- |
   | 上 0 / 下 2 | `(x, x+40)` | `(y, y+60)` |
   | 右 1 / 左 3 | `(x, x+60)` | `(y, y+40)` |

3. 击中后：子弹 `isLive = false`（子弹线程会因此退出）、坦克 `isLive = false`、从 `enemyTanks` 中移除、创建一个 `Bomb` 加入 `bombs` 集合。
4. **什么时候判断？** 子弹和坦克随时在动，需要不停地判断 → 放在 `MyPanel` 的 `run` 方法中，每次重绘前检测一次。
5. 由于我方子弹可能击中任何一个敌人，需要**遍历所有敌人坦克**逐一判断。

```java
// 编写方法，判断子弹 s 是否击中坦克（参数类型用父类 Tank，敌我通用）
public void hitTank(Shot s, Tank enemyTank) {
    switch (enemyTank.getDirect()) {
        case 0: // 坦克向上
        case 2: // 坦克向下
            if (s.x > enemyTank.getX() && s.x < enemyTank.getX() + 40
                    && s.y > enemyTank.getY() && s.y < enemyTank.getY() + 60) {
                s.isLive = false;
                enemyTank.isLive = false;
                enemyTanks.remove(enemyTank);          // 将 enemyTank 从 Vector 拿掉
                Bomb bomb = new Bomb(enemyTank.getX(), enemyTank.getY());
                bombs.add(bomb);                       // 创建 Bomb 对象，加入 bombs 集合
            }
            break;
        case 1: // 坦克向右
        case 3: // 坦克向左
            if (s.x > enemyTank.getX() && s.x < enemyTank.getX() + 60
                    && s.y > enemyTank.getY() && s.y < enemyTank.getY() + 40) {
                s.isLive = false;
                enemyTank.isLive = false;
                Bomb bomb = new Bomb(enemyTank.getX(), enemyTank.getY());
                bombs.add(bomb);
            }
            break;
    }
}

// 我方子弹 vs 所有敌人坦克
public void hitEnemyTank() {
    if (hero.shot != null && hero.shot.isLive) {      // 当我的子弹还存活
        for (int i = 0; i < enemyTanks.size(); i++) {
            EnemyTank enemyTank = enemyTanks.get(i);
            hitTank(hero.shot, enemyTank);
        }
    }
}

// MyPanel.run
while (true) {
    Thread.sleep(100);
    hitEnemyTank();   // 判断我们的子弹是否击中了敌人坦克
    hitHero();        // 判断敌人坦克是否击中我们
    this.repaint();
}
```

**子弹击中后线程如何结束**：`Shot.run` 的退出条件改为同时判断 `isLive`：

```java
// 当子弹碰到敌人坦克时，也应该结束线程
if (!(x >= 0 && x <= 1000 && y >= 0 && y <= 750 && isLive)) {
    isLive = false;
    break;
}
```

命中检测线程把 `isLive` 改成 `false`，子弹线程下一次循环检测到后退出 —— 又一个“通知线程退出”的应用。

**注意点**

1. `switch` 中 `case 0` 与 `case 2`、`case 1` 与 `case 3` 共用同一段逻辑（利用 case 穿透）。
2. `hitTank` 的第二个参数写成父类 `Tank`，这样既能判断“我方子弹打敌人”，也能判断“敌人子弹打我方”（多态）。源码注释：“后面我们将 enemyTank 改成 tank 名称”。
3. 源码中 `case 1/3` 分支**少了** `enemyTanks.remove(enemyTank)`，第 20 章 `tankgame5` 中补上了。再结合 3.5 节注意点 3（`EnemyTank` 重复定义 `isLive`），在 0.4 版中击中一个**朝左/右**的敌人时，会出现爆炸，但该坦克仍留在集合里，`paint` 读到的子类 `isLive` 仍为 `true`，所以坦克依然会被画出来。
4. 对 `Hero` 调用 `enemyTanks.remove(hero)` 不会出错（Vector 中没有它，`remove` 返回 `false`）。

---

### 3.4 需求三：爆炸效果（Bomb）

**实现思路**

1. 爆炸效果 = 在坦克位置**依次显示 3 张图片**（`bomb_1.gif` 大 → `bomb_3.gif` 小），形成动画。
2. 新建 `Bomb` 类，保存坐标和**生命值 `life`**：每次 `paint` 时根据 `life` 选择画哪张图，并让 `life` 减 1；`life` 为 0 时从集合中删除。
3. 击中时创建 `Bomb` 加入 `Vector<Bomb> bombs`；`paint` 中遍历 `bombs` 绘制。
4. 三张图片在 `MyPanel` 构造器中**只加载一次**，不要在 `paint` 中反复加载。

```java
public class Bomb {
    int x, y;              // 炸弹的坐标
    int life = 9;          // 炸弹的生命周期
    boolean isLive = true; // 是否还存活

    public void lifeDown() {   // 配合出现图片的爆炸效果
        if (life > 0) {
            life--;
        } else {
            isLive = false;
        }
    }
}

// MyPanel 构造器：初始化图片对象
image1 = Toolkit.getDefaultToolkit().getImage(Panel.class.getResource("/bomb_1.gif"));
image2 = Toolkit.getDefaultToolkit().getImage(Panel.class.getResource("/bomb_2.gif"));
image3 = Toolkit.getDefaultToolkit().getImage(Panel.class.getResource("/bomb_3.gif"));

// paint：如果 bombs 集合中有对象，就画出
for (int i = 0; i < bombs.size(); i++) {
    Bomb bomb = bombs.get(i);
    if (bomb.life > 6) {                                    // 9,8,7
        g.drawImage(image1, bomb.x, bomb.y, 60, 60, this);
    } else if (bomb.life > 3) {                             // 6,5,4
        g.drawImage(image2, bomb.x, bomb.y, 60, 60, this);
    } else {                                                // 3,2,1
        g.drawImage(image3, bomb.x, bomb.y, 60, 60, this);
    }
    bomb.lifeDown();                                        // 让这个炸弹的生命值减少
    if (bomb.life == 0) {
        bombs.remove(bomb);                                 // life 为 0 就从集合中删除
    }
}
```

**注意点**

1. 面板每 100ms 重绘一次，`life = 9` → 爆炸动画持续约 0.9 秒，每张图显示 3 帧。
2. 图片路径 `/bomb_1.gif` 表示类路径根目录，图片要放在 `src` 根目录下。
3. `Toolkit.getImage` 是**异步加载**图片的，第一次 `drawImage` 时图片可能还没加载完成，因此第一次爆炸有可能显示不出来。
4. 爆炸是“伪动画”：`Bomb` 本身不是线程，它的“时间流逝”靠面板线程的定时重绘驱动。

---

### 3.5 需求四：敌人坦克随机移动 + 边界限制

**实现思路**

1. 敌人坦克要自己动 → `EnemyTank implements Runnable`，在 `MyPanel` 构造器中为每个敌人 `new Thread(enemyTank).start()`。
2. 移动策略：沿当前方向**走 30 步**（每步休眠 50ms），然后**随机改变方向** `(int)(Math.random() * 4)` 得到 0~3。
3. 每走一步前判断边界，到边界就不再前进。
4. 坦克被击中（`isLive == false`）时退出循环，结束线程。要特别注意：**“写并发程序，一定要考虑清楚，该线程什么时候结束”**。

```java
public class EnemyTank extends Tank implements Runnable {
    Vector<Shot> shots = new Vector<>();   // 在敌人坦克类，使用 Vector 保存多个 Shot
    boolean isLive = true;

    @Override
    public void run() {
        while (true) {
            // 需求六：如果 shots size() < 1，创建一颗子弹放入 shots 并启动（见 3.7）
            ...
            // 根据坦克的方向来继续移动
            switch (getDirect()) {
                case 0:  // 向上，保持一个方向走 30 步
                    for (int i = 0; i < 30; i++) {
                        if (getY() > 0) {          // 边界判断
                            moveUp();
                        }
                        try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
                    }
                    break;
                case 1:  // 向右
                    for (int i = 0; i < 30; i++) {
                        if (getX() + 60 < 1000) moveRight();
                        try { Thread.sleep(50); } catch (InterruptedException e) { e.printStackTrace(); }
                    }
                    break;
                case 2:  // 向下
                    ... if (getY() + 60 < 750) moveDown(); ...
                    break;
                case 3:  // 向左
                    ... if (getX() > 0) moveLeft(); ...
                    break;
            }
            setDirect((int) (Math.random() * 4));   // 然后随机地改变坦克方向 0-3
            if (!isLive) {
                break;                              // 退出线程
            }
        }
    }
}
```

**边界条件推导**（游戏区域 1000×750）：

| 移动方向 | 允许继续移动的条件 | 理由 |
| --- | --- | --- |
| 上 | `getY() > 0` | 坦克顶边不能小于 0 |
| 右 | `getX() + 60 < 1000` | 向右时坦克宽 60，右边沿不能超过 1000 |
| 下 | `getY() + 60 < 750` | 向下时坦克高 60，下边沿不能超过 750 |
| 左 | `getX() > 0` | 左边沿不能小于 0 |

**我方坦克的边界限制**：同样的条件写在 `keyPressed` 中：

```java
if (e.getKeyCode() == KeyEvent.VK_W) {
    hero.setDirect(0);
    if (hero.getY() > 0) {
        hero.moveUp();
    }
} else if (e.getKeyCode() == KeyEvent.VK_D) {
    hero.setDirect(1);
    if (hero.getX() + 60 < 1000) {
        hero.moveRight();
    }
} else if (e.getKeyCode() == KeyEvent.VK_S) {
    hero.setDirect(2);
    if (hero.getY() + 60 < 750) {
        hero.moveDown();
    }
} else if (e.getKeyCode() == KeyEvent.VK_A) {
    hero.setDirect(3);
    if (hero.getX() > 0) {
        hero.moveLeft();
    }
}
```

**注意点**

1. 每走一步就 `sleep(50)`，否则 30 步瞬间走完，看起来像“瞬移”。
2. 边界判断放在 `for` 循环内部、每步之前；即使到了边界，循环仍会继续 `sleep`，只是不移动。
3. `EnemyTank` 中又声明了一个 `boolean isLive`，会**隐藏**父类 `Tank` 的同名属性。`hitTank(Shot s, Tank enemyTank)` 中通过 `Tank` 类型引用修改的是**父类的** `isLive`（属性没有多态，看编译类型），而 `EnemyTank.run()`、`paint` 中读的是**子类的** `isLive`。所以被击中后，坦克能“消失”实际上靠的是 `enemyTanks.remove` 把它移出了集合（不再遍历绘制），而该坦克的线程并不会因 `isLive` 退出（第 20 章源码中依然如此）。把子类中重复的 `isLive` 删掉即可修正。
4. 本版敌人坦克之间可以重叠，第 20 章 `tankgame5` 中加入防重叠判断。

---

### 3.6 需求五：我方子弹消亡后才能再发射 / 多发子弹

**单颗子弹（源码采用）**：只有当前子弹为空或已消亡，才允许发射新子弹：

```java
if (e.getKeyCode() == KeyEvent.VK_J) {
    // 判断 hero 的子弹是否销毁，发射一颗子弹
    if (hero.shot == null || !hero.shot.isLive) {
        hero.shotEnemyTank();
    }
}
```

**多颗子弹（源码中以注释给出的思路）**：

1. `Hero` 中增加 `Vector<Shot> shots`，每次发射把新子弹 `add` 进去；
2. 控制面板上最多只有 5 颗：`if (shots.size() == 5) return;`；
3. `paint` 中遍历 `hero.shots`：存活则画，失效则 `remove`；
4. 判断击中时，**双重循环**：遍历我方所有子弹 × 遍历所有敌人坦克。

```java
// Hero
Vector<Shot> shots = new Vector<>();
public void shotEnemyTank() {
    if (shots.size() == 5) return;     // 最多 5 颗
    switch (getDirect()) { ... }       // 创建 shot
    shots.add(shot);                   // 放入 shots
    new Thread(shot).start();
}

// MyPanel.hitEnemyTank（多颗子弹版）
for (int j = 0; j < hero.shots.size(); j++) {
    Shot shot = hero.shots.get(j);
    if (shot != null && shot.isLive) {
        for (int i = 0; i < enemyTanks.size(); i++) {
            hitTank(shot, enemyTanks.get(i));
        }
    }
}
```

注意：源码注释里的多发版本写成了 `hero.shot.isLive` 和 `hitTank(hero.shot, enemyTank)`，应改为循环变量 `shot`，否则判断的永远是最后一颗子弹。

---

### 3.7 需求六：敌人子弹消亡后再发射

**实现思路**：在 `EnemyTank.run()` 循环开头判断：坦克存活且 `shots` 为空（上一颗子弹消亡后已在 `paint` 中被 `remove`）时，按当前方向创建新子弹并启动。

```java
if (isLive && shots.size() < 1) {
    Shot s = null;
    switch (getDirect()) {        // 判断坦克的方向，创建对应的子弹
        case 0: s = new Shot(getX() + 20, getY(), 0);      break;
        case 1: s = new Shot(getX() + 60, getY() + 20, 1); break;
        case 2: s = new Shot(getX() + 20, getY() + 60, 2); break;
        case 3: s = new Shot(getX(), getY() + 20, 3);      break;
    }
    shots.add(s);
    new Thread(s).start();
}
```

注意：
1. 改成 `shots.size() < 5` 之类的条件即可让敌人同时拥有多颗子弹。
2. 该判断每“走完 30 步”才执行一次，所以子弹消失后敌人不会立刻补发，存在约 1.5 秒（30 × 50ms）的间隔。

---

### 3.8 需求七：敌人子弹击中我方坦克

**实现思路**：遍历所有敌人坦克 → 遍历每个敌人的所有子弹 → 我方存活且子弹存活时调用 `hitTank(shot, hero)`（复用同一个命中方法）。`paint` 中只在 `hero.isLive` 时绘制我方坦克。

```java
public void hitHero() {
    for (int i = 0; i < enemyTanks.size(); i++) {            // 遍历所有的敌人坦克
        EnemyTank enemyTank = enemyTanks.get(i);
        for (int j = 0; j < enemyTank.shots.size(); j++) {   // 遍历 enemyTank 的所有子弹
            Shot shot = enemyTank.shots.get(j);
            if (hero.isLive && shot.isLive) {
                hitTank(shot, hero);                          // 判断 shot 是否击中我的坦克
            }
        }
    }
}

// paint
if (hero != null && hero.isLive) {
    drawTank(hero.getX(), hero.getY(), g, hero.getDirect(), 1);
}
```

**注意点**

1. `hitTank` 对 `Hero` 同样会把 `isLive` 置 `false` 并产生 `Bomb`，所以我方被击中也有爆炸效果。
2. 源码中我方坦克死亡后，`keyPressed` 并没有判断 `hero.isLive`，按键仍能移动/发射（坦克不可见），这是可以继续完善的地方（如游戏结束提示）。
3. 本版窗口大小设为 `1200×950`，但游戏区域（黑色背景、边界判断）仍是 `1000×750`。

示例代码：`tankgame4/`

---

## 四、多线程相关的易错点总结

1. **线程何时结束要想清楚**：子弹线程靠“越界或 `isLive == false`”结束；敌人坦克线程靠 `isLive == false` 结束；面板线程是死循环，随程序退出。
2. **为什么用 `Vector` 而不是 `ArrayList`**：敌人坦克集合、子弹集合、炸弹集合会被面板线程、GUI 线程、坦克线程同时访问，`Vector` 的方法是 `synchronized` 修饰的，单次操作线程安全。
3. 即使是 `Vector`，“`size()` + `get(i)`”的组合也不是原子的，遍历时另一个线程删除元素，理论上仍可能出现越界异常；在 `for` 循环中边遍历边 `remove` 还会跳过下一个元素。学习阶段可以接受，实际项目要用同步块或并发集合。
4. `paint` 中不要做耗时操作（如加载图片），图片应提前在构造器中加载。
5. 所有 `Thread.sleep` 都要 try-catch `InterruptedException`（`run` 方法不能 `throws` 受检异常）。

---

## 面试重点

> 本章是多线程在项目中的落地，面试中如果写了“坦克大战”这类项目，面试官往往会顺着项目追问**线程模型设计、共享集合的并发安全、线程退出、碰撞检测**等问题。第 17 章的基础题（线程状态、`synchronized`、`volatile` 等）见第 17 章“面试重点”，这里只整理和本项目直接相关的题目。标注：【高频】常问；【中频】追问或了解。

### 一、游戏的线程模型设计

### Q1：项目中每颗子弹、每个敌人都是一个线程，这样设计有什么问题？怎么改进？【高频】

问题：

1. **线程是昂贵资源**：每个平台线程对应一个操作系统线程，默认要分配线程栈（64 位 HotSpot 通常为 1MB 虚拟内存），创建/销毁和上下文切换都有开销。子弹数量一多（比如连发、敌人很多），线程数会暴涨。
2. **线程安全问题严重**：EDT（键盘事件）、面板线程、N 个子弹线程、敌人线程同时读写 `enemyTanks`、`bombs`、坐标等共享数据，要么加锁带来复杂度，要么出现并发 bug（见 Q3、Q4）。
3. **时序不可控**：各线程 `sleep` 的节奏互相独立，子弹移动、碰撞检测、绘制不在同一“帧”里完成，可能出现子弹已经穿过坦克才被检测到、画面显示的是“半更新”状态等问题。
4. **线程生命周期难管理**：每个线程何时结束都要单独考虑，一不小心就出现线程泄漏（见 Q6）。

改进方案：

| 方案 | 说明 |
| --- | --- |
| **单线程游戏主循环（推荐）** | 只用一个游戏线程，每一帧按顺序做：处理输入 → 更新所有对象（遍历子弹、坦克移动）→ 碰撞检测 → `repaint()`。子弹、坦克退化为普通对象，提供 `update()` 方法，**没有了并发问题**，这也是主流游戏引擎的做法 |
| 定时器 | `javax.swing.Timer`：回调在 EDT 上执行，更新数据和绘制在同一线程，天然无并发问题（回调必须很快）；或 `ScheduledExecutorService.scheduleAtFixedRate` 驱动逻辑帧 |
| 线程池 | 若确实需要并发任务，用固定大小的线程池执行，避免无限制创建线程 |
| 虚拟线程（JDK 21+） | 创建成本很低，可以“每个任务一个线程”，但**共享数据的线程安全问题依然存在** |

课程中“一切会动的东西都是线程”（详见上文第一节）是为了练习多线程，作为学习项目没问题，面试时能说出它的问题和改进方向是加分项。

### Q2：用 `Thread.sleep()` 控制帧率有什么缺点？更好的做法是什么？【中频】

- 缺点：
  1. **没有扣除每帧的耗时**：`sleep(100)` 加上碰撞检测和绘制的时间，实际帧间隔 > 100ms，且随负载波动；
  2. **`sleep` 精度依赖操作系统**的定时器和调度，只能保证“至少”睡这么久，醒来后还要等待 CPU 调度；
  3. 游戏逻辑速度与帧率绑定：机器慢、掉帧时，坦克和子弹也跟着变慢。
- 更好的做法：
  - 用 `System.nanoTime()` 计算每帧实际耗时，`sleep(目标间隔 - 已耗时)`；
  - 基于**时间增量（delta time）**更新位置：`x += speed * deltaSeconds`，速度与帧率无关；
  - **固定时间步长**：逻辑更新以固定频率执行，渲染尽可能快，落后时多执行几次逻辑更新追赶；
  - 使用 `scheduleAtFixedRate`（按固定频率调度）而不是 `scheduleWithFixedDelay`（上次结束后再延迟）。
- 追问 `java.util.Timer` vs `ScheduledThreadPoolExecutor`：`Timer` 只有**一个**后台线程，某个任务抛出未捕获异常会导致整个 `Timer` 终止、后续任务都不再执行，且基于系统绝对时间；推荐使用 `ScheduledThreadPoolExecutor`。

### 二、共享集合的并发问题

### Q3：项目中用 `Vector` 存储敌人坦克和子弹，`Vector` 就一定线程安全吗？【高频】

- `Vector` 的方法都用 `synchronized` 修饰，能保证**单个方法调用**是线程安全的。
- 但**复合操作不是原子的**，仍然线程不安全，例如：
  - `for (int i = 0; i < v.size(); i++) v.get(i)`：`size()` 后另一个线程删除了元素，`get(i)` 可能抛 `ArrayIndexOutOfBoundsException`；
  - “先检查后执行”：`if (!v.contains(x)) v.add(x)`；
  - 用迭代器 / 增强 for 遍历时，另一个线程修改了集合 → `ConcurrentModificationException`（`Vector` 的 `iterator()` 也是 fail-fast 的；只有老的 `elements()` 返回的 `Enumeration` 不是 fail-fast）。
- 解决：复合操作外层再加锁 `synchronized (v) { ... }`（锁对象必须是 `v` 本身，与 `Vector` 内部方法用同一把锁）；或使用并发集合；或从设计上避免多线程共享（Q1 的单线程主循环）。
- `Vector` 性能较差（所有操作串行），已基本不推荐使用；`Collections.synchronizedList(list)` 同理，**遍历时也必须手动在该 list 上同步**。
- 详见上文第四节第 2、3 条。

### Q4：遍历集合时删除元素为什么会抛 `ConcurrentModificationException`？怎样正确删除？【高频】

- 原理（fail-fast 机制）：`ArrayList`/`Vector` 内部维护修改次数 `modCount`，创建迭代器时记录 `expectedModCount = modCount`；每次 `next()` 时检查两者是否相等，不相等说明遍历期间集合被**迭代器之外**的方式修改过，立即抛出 `ConcurrentModificationException`。
- **单线程也会触发**：在增强 for 中调用 `list.remove(obj)`。（特例：删除的恰好是倒数第二个元素时，`hasNext()` 返回 `false` 循环直接结束，不会抛异常，但这只是巧合。）
- fail-fast 只是“尽力检测”，不能作为并发正确性的保证。
- 正确删除方式：

  ```java
  // 1. 迭代器自己的 remove（会同步 expectedModCount）
  Iterator<Bomb> it = bombs.iterator();
  while (it.hasNext()) {
      if (it.next().life == 0) it.remove();
  }
  // 2. JDK 8 起：removeIf
  bombs.removeIf(b -> b.life == 0);
  // 3. 普通 for 循环倒序遍历删除（正序删除会跳过下一个元素，见上文第四节第 3 条）
  for (int i = bombs.size() - 1; i >= 0; i--) {
      if (bombs.get(i).life == 0) bombs.remove(i);
  }
  ```

- 多线程环境下以上做法仍需加锁，或换用并发集合（Q5）。

### Q5：`CopyOnWriteArrayList` 的原理是什么？适合用在这个项目中吗？【高频】

- 原理：**写时复制**。读操作不加锁，直接读当前数组；写操作（`add/remove/set`）加锁（JDK 8 用 `ReentrantLock`，JDK 9 起改为 `synchronized`），**复制一份新数组**，在新数组上修改，再把 `volatile` 修饰的数组引用指向新数组。
- 迭代器遍历的是创建迭代器那一刻的**快照**，所以遍历时其他线程增删**不会抛 `ConcurrentModificationException`**，但也看不到最新修改（**弱一致性**）；迭代器不支持 `remove()`（抛 `UnsupportedOperationException`）。
- 优缺点：读性能高、无锁遍历；但每次写都复制整个数组，**写多时内存和 CPU 开销大**，也不适合要求实时一致的场景。
- 适用场景：**读多写少**，如监听器列表、配置、黑白名单。
- 对本项目：绘制和碰撞检测（读）每 100ms 遍历一次，子弹、炸弹的增删（写）也比较频繁，但集合元素很少，用 `CopyOnWriteArrayList` 替换 `Vector` 可以解决遍历时并发修改的问题，是可接受的折中；更根本的方案仍是 Q1 的单线程主循环。
- 其他并发容器：`ConcurrentHashMap`（JDK 8 起 CAS + `synchronized` 锁桶头节点）、`ConcurrentLinkedQueue`（无锁队列）、`BlockingQueue`（生产者-消费者）。

### 三、线程的结束与异常

### Q6：项目中的线程是如何结束的？线程不结束会有什么后果？【中频】

- 线程结束 = `run()` 方法执行完毕（正常返回或抛出未捕获异常）。项目中通过**标志位**通知线程退出：子弹越界或 `isLive == false` 时 `break`；敌人坦克 `isLive == false` 时退出循环（详见上文第三节 3.3、3.5）。
- 线程结束后，操作系统线程资源被释放，`Thread` 对象若没有被引用就会被 GC 回收；结束的线程**不能再次 `start()`**。
- 不结束的后果：
  - **线程泄漏**：例如 0.3 版连续按 J 时旧子弹的引用被覆盖，但旧线程仍在跑直到越界（上文第二节 2.4 第 4 条）；`EnemyTank` 中重复定义 `isLive` 导致被击中的坦克线程永远不退出（Q9）。线程越积越多，占用内存和 CPU。
  - **非守护线程会阻止 JVM 退出**：面板线程是 `while (true)` 死循环，项目能退出是因为关闭窗口时 `EXIT_ON_CLOSE` / `System.exit(0)` 强制终止了 JVM。若不想依赖 `System.exit`，可把这类后台线程设为守护线程。
- 标志位应加 `volatile`：`isLive` 被面板线程修改、被子弹线程读取，属于跨线程通信，严格来说需要 `volatile` 保证可见性（项目中循环里有 `sleep`，实践中通常能读到新值，但 JMM 并不保证）。

### Q7：子线程的 `run()` 中抛出异常会怎样？为什么 `run()` 里的 `sleep` 必须 try-catch？【中频】

- `Runnable.run()` 的签名没有 `throws` 子句，重写方法**不能抛出比父类更多的受检异常**，所以 `Thread.sleep()` 抛出的受检异常 `InterruptedException` 只能在 `run()` 内部 try-catch（上文第四节第 5 条）。需要抛受检异常时可以改用 `Callable`。
- `run()` 中抛出**未捕获的运行时异常**（如 `NullPointerException`）：**只有该线程终止**，其他线程（包括 `main`）不受影响，默认把堆栈打印到 `System.err`。所以游戏中某颗子弹线程出异常，表现为子弹“定住”或消失，而游戏照常运行，问题容易被忽略。
- 主线程无法用 try-catch 捕获子线程的异常，可以通过 `t.setUncaughtExceptionHandler(...)` 或 `Thread.setDefaultUncaughtExceptionHandler(...)` 统一处理（记录日志）。
- 线程池中：`execute` 提交的任务抛异常，工作线程终止并由线程池补充新线程，异常会交给 `UncaughtExceptionHandler`；`submit` 提交的任务异常被封装进 `Future`，**不调用 `get()` 就看不到**。

### 四、碰撞检测与 OOP 细节

### Q8：项目中的碰撞（命中）检测是怎么实现的？还有哪些常见方法？【中频】

- 项目做法：**点与矩形**的包含判断——子弹看作一个点，坦克根据方向看作 40×60 或 60×40 的矩形，点落在矩形内即命中（详见上文第三节 3.3）。
- 更通用的是 **AABB（轴对齐包围盒）矩形相交检测**：两个与坐标轴平行的矩形，当且仅当在 x 轴和 y 轴上的投影**都重叠**时相交：

  ```java
  boolean intersects(int x1, int y1, int w1, int h1, int x2, int y2, int w2, int h2) {
      return x1 < x2 + w2 && x1 + w1 > x2
          && y1 < y2 + h2 && y1 + h1 > y2;
  }
  ```

  JDK 已提供现成实现：`java.awt.Rectangle` 的 `intersects(Rectangle r)`（矩形相交）、`contains(int x, int y)`（点在矩形内），可以给 `Tank` 增加 `getBounds()` 方法返回 `Rectangle`，代码比手写 `switch` 简洁。
- 其他方法：圆形检测（圆心距离 < 半径之和，比较平方避免开方）、像素级检测（精确但开销大）、分离轴定理 SAT（旋转多边形）。
- 常见问题与优化：
  - **隧穿（tunneling）**：子弹单帧移动距离大于目标厚度时，可能一帧在前、一帧在后而从未“重叠”，可用射线/线段检测或减小步长解决；
  - **性能**：两两检测是 O(n²)，对象多时先做“粗检测”（网格划分、四叉树）筛选候选对象，再做精确检测。

### Q9：项目中子类 `EnemyTank` 又声明了一个 `isLive`，导致了什么 bug？原理是什么？【高频】

- 现象：被击中的敌人坦克，在 `hitTank(Shot s, Tank enemyTank)` 中执行 `enemyTank.isLive = false`，但敌人坦克的线程并没有退出，0.4 版中击中朝左/右的敌人时坦克甚至仍被画出来（详见上文第三节 3.3 注意点 3、3.5 注意点 3）。
- 原理：**属性没有多态，方法才有多态**。
  - 子类声明与父类同名的属性，会**隐藏（hide）**父类属性，两者是对象中**两个独立的字段**；
  - **访问属性看编译类型（引用类型）**：`Tank` 类型的引用访问的是 `Tank.isLive`，`EnemyTank` 类型引用（或子类内部直接写 `isLive`）访问的是 `EnemyTank.isLive`；
  - **调用实例方法看运行类型**（动态绑定）。
- 修正：删除子类中重复的属性，统一使用父类继承下来的 `isLive`；更好的做法是把属性设为 `private`，通过 `isLive()`/`setLive()` 方法访问，方法可以被重写、有多态，就不会出现这种问题。
- 相关面试题：“重写（override）和隐藏（hide）的区别”——实例方法是重写；静态方法和属性只能被隐藏，不参与多态。

```java
class Tank { boolean isLive = true; }
class EnemyTank extends Tank { boolean isLive = true; }   // 隐藏父类属性

Tank t = new EnemyTank();
t.isLive = false;                          // 改的是 Tank.isLive
System.out.println(((EnemyTank) t).isLive); // true，子类字段没变
```

---

## 本章重点回顾

- [ ] 设计思想：会动的对象（子弹、敌人坦克、面板刷新）都做成线程；线程改数据，面板线程定时 `repaint()`，`paint` 按数据绘制。
- [ ] `Shot implements Runnable`：`sleep(50)` → 按方向改坐标 → 越界或 `!isLive` 时置 `isLive=false` 并 `break` 结束线程。
- [ ] 子弹初始位置 = 炮筒终点：上 `(x+20,y)`、右 `(x+60,y+20)`、下 `(x+20,y+60)`、左 `(x,y+20)`。
- [ ] `MyPanel` 继承 `JPanel` 后只能实现 `Runnable` 成为线程；`run` 中每 100ms 执行 `hitEnemyTank()`、`hitHero()`、`repaint()`。
- [ ] 命中检测：子弹点落在坦克矩形内；上下方向 40×60、左右方向 60×40；`hitTank(Shot, Tank)` 用父类参数敌我复用。
- [ ] 爆炸效果：`Bomb` 的 `life` 从 9 递减，按 `>6 / >3 / 其他` 切换三张图片，`life==0` 时移出集合；图片在构造器中一次性加载。
- [ ] 敌人坦克线程：沿一个方向走 30 步（每步 sleep 50ms、带边界判断）→ 随机换方向 → `!isLive` 时退出。
- [ ] 边界条件：上 `y>0`、右 `x+60<1000`、下 `y+60<750`、左 `x>0`；我方在 `keyPressed` 中做同样判断。
- [ ] 我方子弹消亡后才能再发射：`hero.shot == null || !hero.shot.isLive`；多发子弹用 `Vector<Shot>` + 数量上限 + 双重循环检测。
- [ ] 敌人子弹消亡后补发：`isLive && shots.size() < 1` 时新建子弹并启动。
- [ ] `hitHero()`：双重循环遍历敌人及其子弹，复用 `hitTank(shot, hero)`。
- [ ] 注意子类重复定义 `isLive` 会隐藏父类属性（属性无多态）。
