# 第 28 章 马踏棋盘算法（骑士周游问题）

> 本章是课程的算法拓展，综合运用了前面学过的**二维数组、集合 `ArrayList`、递归、匿名内部类 `Comparator`**。
> 核心思想：**回溯（深度优先搜索）+ 贪心优化**。

## 目录

1. [问题描述](#1-问题描述)
2. [回溯算法思路](#2-回溯算法思路)
3. [数据结构设计](#3-数据结构设计)
4. [next 方法：计算 8 个方向](#4-next-方法计算-8-个方向)
5. [traversalChessBoard：回溯遍历](#5-traversalchessboard回溯遍历)
6. [贪心优化](#6-贪心优化)
7. [完整代码与运行结果](#7-完整代码与运行结果)
8. [易错点与思考题](#8-易错点与思考题)
9. [本章重点回顾](#本章重点回顾)

---

## 1. 问题描述

1. 马踏棋盘问题（骑士周游问题）：将马随机放在国际象棋 8×8 棋盘的某个方格中，马按走棋规则（**马走日字**）进行移动。
2. 要求**每个方格只进入一次**，走遍棋盘上全部方格。
3. 本章代码使用 **6×6** 的棋盘（`X = 6, Y = 6`），初始位置为第 2 行第 2 列。结果用二维数组输出：每个格子的数字表示马是**第几步**走到这里的（1～36）。

---

## 2. 回溯算法思路

马踏棋盘本质上是图的**深度优先搜索（DFS）**，走不通就**回溯**。

1. 创建棋盘 `chessBoard`，是一个二维数组。
2. 将当前位置设置为已经访问，然后根据当前位置，计算马儿还能走哪些位置，放入一个集合 `ArrayList` 中，**最多有 8 个位置**，每走一步，就使用 `step + 1`。
3. 遍历 `ArrayList` 中存放的所有位置，看看哪个可以走通：如果走通，就继续（递归）；走不通，就回溯。
4. 判断马儿是否完成了任务：使用 `step` 和应该走的步数比较，如果没有达到数量，则表示没有完成任务，**将整个棋盘相应位置置 0**（撤销本步）。
5. 注意：马儿走的策略不同，得到的结果也会不一样（同一个起点可能有多种走法）。

```text
                   走第 step 步：标记 (row, col)
                              │
                 计算下一步所有可走位置 ps（≤ 8 个）
                              │
             ┌────── 逐个取出 p，若未访问 ──────┐
             │                                 │
     递归走第 step+1 步  ...  （子树全部走完后返回）
             │
   ps 全部尝试完毕：
     step < X*Y 且 未完成  →  撤销：chessBoard[row][col]=0，visited=false（回溯）
     否则                  →  finished = true（成功，保留结果）
```

---

## 3. 数据结构设计

```java
private static int X = 6;                                    // 棋盘的列数（col）
private static int Y = 6;                                    // 棋盘的行数（row）
private static int[][] chessBoard = new int[Y][X];           // 棋盘，记录每个位置是第几步
private static boolean[] visited = new boolean[X * Y];       // 记录某个位置是否走过
private static boolean finished = false;                     // 记录马儿是否遍历完棋盘
```

| 变量 | 作用 | 细节 |
| --- | --- | --- |
| `chessBoard[row][col]` | 存放步数 | 0 表示还没走过（或被回溯撤销），1～36 表示第几步到达 |
| `visited[row * X + col]` | 是否访问过 | 用**一维数组**表示二维棋盘：第 `row` 行第 `col` 列的编号为 `row * X + col` |
| `finished` | 是否已经成功 | 成功之后，回溯过程中不再清除棋盘上的记录 |
| `java.awt.Point` | 表示一个位置 | **`x` 表示列（col），`y` 表示行（row）** |

坐标换算（最容易搞混）：

| 概念 | 行 | 列 |
| --- | --- | --- |
| 二维数组下标 | `chessBoard[row][...]` | `chessBoard[...][col]` |
| `Point` | `p.y` | `p.x` |
| 调用 `next` | `new Point(col, row)` | ← 注意先列后行 |
| 递归调用 | `traversalChessBoard(chessBoard, p.y, p.x, step + 1)` | 先行后列 |

`main` 中用户给出的位置是从 1 开始的“第 2 行第 2 列”，调用时要 `row - 1`、`col - 1` 转成数组下标：

```java
int row = 2;
int col = 2;
traversalChessBoard(chessBoard, row - 1, col - 1, 1);   // 从下标 (1,1) 开始，第 1 步
```

---

## 4. next 方法：计算 8 个方向

马走“日”字，从当前位置 `(x, y)` 出发最多有 8 个可走位置。课程中按下图给 8 个位置编号（以当前点为中心）：

```text
            列 x-2   x-1    x    x+1   x+2
   行 y-2           [6]         [7]
   行 y-1    [5]                       [0]
   行 y                   马
   行 y+1    [4]                       [1]
   行 y+2           [3]         [2]
```

| 编号 | x（列） | y（行） | 判断条件 |
| --- | --- | --- | --- |
| 5 | `x - 2` | `y - 1` | `x-2 >= 0 && y-1 >= 0` |
| 6 | `x - 1` | `y - 2` | `x-1 >= 0 && y-2 >= 0` |
| 7 | `x + 1` | `y - 2` | `x+1 < X && y-2 >= 0` |
| 0 | `x + 2` | `y - 1` | `x+2 < X && y-1 >= 0` |
| 1 | `x + 2` | `y + 1` | `x+2 < X && y+1 < Y` |
| 2 | `x + 1` | `y + 2` | `x+1 < X && y+2 < Y` |
| 3 | `x - 1` | `y + 2` | `x-1 >= 0 && y+2 < Y` |
| 4 | `x - 2` | `y + 1` | `x-2 >= 0 && y+1 < Y` |

```java
// 获取当前位置可以走的下一步的所有位置（Point 表示 x, y）
public static ArrayList<Point> next(Point curPoint) {
    ArrayList<Point> ps = new ArrayList<>();
    Point p1 = new Point();   // 临时点，反复复用

    // 判断是否可以走 5 位置
    if ((p1.x = curPoint.x - 2) >= 0 && (p1.y = curPoint.y - 1) >= 0) {
        ps.add(new Point(p1));   // 这里一定要 new Point
    }
    // 判断是否可以走 6 位置
    if ((p1.x = curPoint.x - 1) >= 0 && (p1.y = curPoint.y - 2) >= 0) {
        ps.add(new Point(p1));
    }
    // ... 7、0、1、2、3、4 位置同理
    return ps;
}
```

细节：

1. **`(p1.x = curPoint.x - 2) >= 0` 是“先赋值、再比较”**：赋值表达式的值就是被赋的值，一行代码既算出新坐标又做了越界判断。
2. `&&` 短路：如果第一个条件不成立，第二个赋值不会执行，但此时该点也不会被加入集合，所以不影响结果。
3. **`ps.add(new Point(p1))` 一定要 new**：`p1` 是被反复修改的同一个对象，如果直接 `ps.add(p1)`，集合里存的全是同一个引用，最后所有元素都变成最后一次赋的值。`new Point(p1)` 是拷贝构造，保存当时的坐标。
4. `next` 只做**越界判断**，不判断是否访问过；是否访问过由调用方 `traversalChessBoard` 判断。

---

## 5. traversalChessBoard：回溯遍历

```java
// 遍历棋盘，如果遍历成功，就把 finished 设置为 true，并将马儿走的每一步 step 记录到 chessBoard
public static void traversalChessBoard(int[][] chessBoard, int row, int col, int step) {
    // 1. 先把 step 记录到 chessBoard
    chessBoard[row][col] = step;
    // 2. 把这个位置设置为已经访问
    visited[row * X + col] = true;
    // 3. 获取当前位置可以走的下一个位置有哪些
    ArrayList<Point> ps = next(new Point(col, row));   // col - X , row - Y
    sort(ps);                                          // 贪心优化：排序
    // 4. 遍历
    while (!ps.isEmpty()) {
        Point p = ps.remove(0);                        // 取出第一个位置
        if (!visited[p.y * X + p.x]) {                 // 没有走过才递归
            traversalChessBoard(chessBoard, p.y, p.x, step + 1);
        }
    }
    // 5. 退出 while，看看是否遍历成功；如果没有成功，就重置相应的值，进行回溯
    if (step < X * Y && !finished) {
        chessBoard[row][col] = 0;
        visited[row * X + col] = false;
    } else {
        finished = true;
    }
}
```

### 执行流程

1. **进入**：把当前格标为第 `step` 步、标记已访问。
2. **展开**：用 `next` 得到最多 8 个候选位置。
3. **尝试**：依次取出候选位置，未访问的就递归走下一步。递归返回有两种情况：
   - 那条路最终走通了（`finished == true`）；
   - 那条路走不通，子调用已经把它自己的格子撤销了，于是继续尝试下一个候选位置。
4. **收尾判断**（回溯条件）：
   - `step < X * Y && !finished`：步数没走满 36 步，而且还没有成功 → 说明从当前格出发的所有路都走不通，**撤销当前格**（置 0、`visited` 置 false），返回上一层，让上一层换别的路。
   - 否则：要么 `step == X * Y`（这一步正好是第 36 步，走满了），要么已经 `finished` → 设置 `finished = true`，**保留棋盘记录**。

### 为什么需要 `finished`

成功只发生在最深一层（`step == 36`）。之后递归一层层返回时，上层的 `step` 都小于 36，如果只判断 `step < X * Y`，就会把已经成功的路径全部撤销。`finished` 标志告诉上层“已经成功了，不要撤销”。

成功后，上层的 `while` 循环仍会继续取剩余的候选点，但此时所有格子都已访问，`visited` 判断都为 true，不会再递归，很快就会结束。

### 为什么要“撤销”

回溯的核心就是**“做选择 → 递归 → 撤销选择”**。一个格子在这条路径上走不通，换一条路径时它可能是可以走的，所以必须把 `chessBoard` 和 `visited` 都恢复原状。

---

## 6. 贪心优化

### 问题

纯回溯时，候选位置按固定的 5、6、7、0、1、2、3、4 顺序尝试，会走进大量死胡同，回溯次数非常多，棋盘越大越明显。

### 思路

1. 获取当前位置可以走的下一步的所有位置的集合 `ps`；
2. 计算 `ps` 中每个位置**它自己的下一步可以走的位置数**；
3. 对 `ps` 按这个数目进行**非递减排序**（从小到大），**优先走“出路少”的位置**。

原理：出路少的格子如果现在不走，以后更容易变成“孤岛”（周围格子都被走过而无法到达），导致回溯。先把难走的格子走掉，剩下的都是出路多的格子，更容易走通。这条启发式规则在算法中被称为 **Warnsdorff 规则**。

```java
// 对 ps 的各个位置，按其下一步可走位置的数目从小到大排序
public static void sort(ArrayList<Point> ps) {
    ps.sort(new Comparator<Point>() {   // 匿名内部类
        @Override
        public int compare(Point o1, Point o2) {
            return next(o1).size() - next(o2).size();
        }
    });
}
```

`compare` 的“原生态”写法（课程中先写的版本）：

```java
int count1 = next(o1).size();   // o1 的下一步所有位置个数
int count2 = next(o2).size();   // o2 的下一步所有位置个数
if (count1 < count2) return -1;
else if (count1 == count2) return 0;
else return 1;
```

简化后就是 `return count1 - count2;`：返回负数表示 o1 排在前面，即**升序**。

### 效果

| 版本 | 6×6 棋盘，从第 2 行第 2 列出发，本机实测耗时 |
| --- | --- |
| 纯回溯（注释掉 `sort(ps)`） | 约 38 秒 |
| 回溯 + 贪心排序 | 约 5 毫秒 |

（耗时因机器而异，量级差距是关键。第 27 章目录下的 `TestTemp.java` 是同一算法注释掉 `sort(ps)` 的版本，可以直接拿来对比。）

---

## 7. 完整代码与运行结果

```java
public class HorseChessBoard {
    private static int X = 6;
    private static int Y = 6;
    private static int[][] chessBoard = new int[Y][X];
    private static boolean[] visited = new boolean[X * Y];
    private static boolean finished = false;

    public static void main(String[] args) {
        int row = 2;
        int col = 2;
        long start = System.currentTimeMillis();
        traversalChessBoard(chessBoard, row - 1, col - 1, 1);
        long end = System.currentTimeMillis();
        System.out.println("遍历耗时=" + (end - start));
        for (int[] rows : chessBoard) {          // 输出棋盘
            for (int step : rows) {              // step 表示该位置是马儿走的第几步
                System.out.print(step + "\t");
            }
            System.out.println();
        }
    }
    // sort(...)、traversalChessBoard(...)、next(...) 见上文
}
```

运行结果（带贪心优化）：

```text
遍历耗时=5
25	22	13	2	35	32
12	1	24	33	14	3
23	26	21	36	31	34
8	11	30	17	4	15
27	20	9	6	29	18
10	7	28	19	16	5
```

解读：第 2 行第 2 列是 `1`（起点），从 1 到 36 每个数字恰好出现一次，相邻两个数字的位置都符合“马走日”的规则。

示例代码：`src/com/hspedu/HorseChessBoard.java`

---

## 8. 易错点与思考题

1. **行列与 x/y 搞反**：`Point.x` 是列、`Point.y` 是行；`next(new Point(col, row))` 而递归是 `traversalChessBoard(chessBoard, p.y, p.x, ...)`。一旦搞反，非正方形棋盘（`X != Y`）会直接越界。
2. **集合中复用同一个 `Point` 对象**：必须 `new Point(p1)`。
3. **忘记回溯时恢复 `visited`**：只把 `chessBoard` 置 0 而不恢复 `visited`，后续路径就再也走不到这个格子。
4. **没有 `finished` 标志**：成功后返回时会把整条路径撤销，最后输出全是 0。
5. `visited` 和 `chessBoard` 都是**静态变量**，如果在同一程序中多次求解，需要重新初始化（包括 `finished = false`）。
6. 思考：`sort` 中统计的是 `next(o).size()`，**包含了已经访问过的格子**。更精确的 Warnsdorff 规则应只统计未访问的出路数，改进后效果会更好。
7. 思考：纯回溯的最坏时间复杂度是指数级的（每步最多 8 种选择，共 X×Y 步）。贪心优化不改变最坏复杂度，但在实际中大幅减少回溯次数。
8. 如果棋盘无解（比如很小的棋盘），程序结束后 `finished` 仍为 `false`，棋盘被完全还原为 0，可以据此判断“无解”。

---

## 本章重点回顾

- [ ] 问题：马走日，每格只进一次，走遍 X×Y 棋盘；结果用二维数组记录步数。
- [ ] 数据结构：`int[][] chessBoard` 记步数，`boolean[] visited` 用 `row * X + col` 记访问，`finished` 标记成功，`Point` 的 x 是列、y 是行。
- [ ] `next`：根据 8 个方向判断越界，合法的点 `new Point(p1)` 加入 `ArrayList`。
- [ ] `traversalChessBoard`：标记 → 求候选点 → 逐个递归未访问的点 → `step < X*Y && !finished` 时撤销（回溯），否则 `finished = true`。
- [ ] 回溯三步：做选择、递归、撤销选择。
- [ ] 贪心优化：按“下一步的出路数”升序排序（`Comparator` 返回 `next(o1).size() - next(o2).size()`），优先走出路少的格子；6×6 实测从约 38 秒降到约 5 毫秒。
