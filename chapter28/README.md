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
9. [面试重点](#面试重点)
10. [本章重点回顾](#本章重点回顾)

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

## 面试重点

> 马踏棋盘本身较少被直接考，但它背后的**回溯、DFS、剪枝、贪心、递归**是算法面试和笔试的高频内容。【高频】表示几乎必问，【中频】表示常作为追问出现。

### Q1：什么是回溯算法？通用框架是什么？适合解决哪些问题？【高频】

- **定义**：在解空间树上做**深度优先搜索**，每一步做一个选择，走不通（或已经得到一个解）就**撤销选择**，退回上一步尝试其他选择。本质是“带撤销的穷举”。
- **通用框架**（本章 `traversalChessBoard` 就是这个结构，详见上文第 2、5 节）：

```java
void backtrack(路径, 选择列表) {
    if (满足结束条件) {
        记录结果;            // 求所有解时 return；只求一个解时可设置 finished 标志提前结束
        return;
    }
    for (选择 : 选择列表) {
        if (不合法 || 可剪枝) continue;
        做选择;              // 标记 visited、加入路径
        backtrack(路径, 新的选择列表);
        撤销选择;            // 恢复 visited、移出路径
    }
}
```

- **适用问题**：需要**枚举所有方案**或**找一个可行方案**，且无法用更高效的方法时。
  - 排列、组合、子集（LeetCode 46、77、78）
  - N 皇后、数独（LeetCode 51、37）
  - 单词搜索、迷宫路径（LeetCode 79）
  - 括号生成、电话号码字母组合、分割回文串
  - 图的哈密顿路径（马踏棋盘就是在“马步图”上找哈密顿路径）

### Q2：全排列、子集、N 皇后的回溯写法有什么区别？【高频】

| 问题 | 选择列表怎么控制 | 关键代码 |
| --- | --- | --- |
| 全排列 | 每层都可以从**所有**元素中选，用 `used[]` 排除已选 | `if (used[i]) continue;` |
| 组合 / 子集 | 只能选当前位置**之后**的元素，用 `start` 参数避免重复 | `for (int i = start; i < n; i++) backtrack(i + 1)` |
| 含重复元素的去重 | 先排序，同一层跳过相同元素 | `if (i > start && nums[i] == nums[i - 1]) continue;` |
| N 皇后 | 每行放一个，检查列和两条对角线 | 主对角线 `row - col` 相同，副对角线 `row + col` 相同 |

N 皇后示例：

```java
List<List<String>> res = new ArrayList<>();
boolean[] col, diag1, diag2;   // 列、主对角线（row - col + n - 1）、副对角线（row + col）

void solve(int row, int n, char[][] board) {
    if (row == n) {                                     // 每行都放好了
        List<String> one = new ArrayList<>();
        for (char[] r : board) one.add(new String(r));
        res.add(one);
        return;
    }
    for (int c = 0; c < n; c++) {
        if (col[c] || diag1[row - c + n - 1] || diag2[row + c]) continue;   // 剪枝：冲突就跳过
        board[row][c] = 'Q';
        col[c] = diag1[row - c + n - 1] = diag2[row + c] = true;            // 做选择
        solve(row + 1, n, board);
        board[row][c] = '.';
        col[c] = diag1[row - c + n - 1] = diag2[row + c] = false;           // 撤销选择
    }
}
// 调用前：col = new boolean[n]; diag1 = new boolean[2 * n - 1]; diag2 = new boolean[2 * n - 1];
//        board 每个格子初始化为 '.'，然后 solve(0, n, board)
```

### Q3：什么是剪枝？有哪些常见的剪枝方式？【高频】

剪枝就是在搜索过程中**提前判断某个分支不可能产生（更优的）解**，直接跳过整棵子树。

| 剪枝类型 | 说明 | 例子 |
| --- | --- | --- |
| **可行性剪枝** | 当前状态已经违反约束，后面不可能合法 | N 皇后中列或对角线冲突；马踏棋盘中跳过已访问的格子 |
| **最优性剪枝** | 当前代价已经不比已知最优解好 | 求最短路径时，当前步数 ≥ 已知最优步数就返回 |
| **去重剪枝** | 排序后同一层跳过相同元素，避免重复解 | 全排列 II、组合总和 II |
| **搜索顺序优化** | 优先尝试更可能成功或约束更强的分支，更快找到解 | 本章 Warnsdorff 规则：优先走出路少的格子 |
| **记忆化** | 记住已经算过的子问题结果，不重复搜索 | 状态有重叠时，回溯 + 记忆化就接近动态规划 |
| **提前终止** | 只需要一个解时，找到后立即停止 | 本章的 `finished` 标志 |

### Q4：DFS 和 BFS 有什么区别？各自适合什么场景？【高频】

| | DFS 深度优先 | BFS 广度优先 |
| --- | --- | --- |
| 数据结构 | 栈（递归调用栈或显式栈） | **队列** |
| 搜索方式 | 一条路走到底，走不通再回退 | 一层一层向外扩展 |
| 空间复杂度 | O(最大深度) | O(最宽一层的节点数)，通常更大 |
| 最短路径 | 找到的不一定是最短的 | **无权图中第一次到达目标时就是最短路径** |
| 适用 | 枚举所有方案、回溯、连通性、拓扑排序、判断环 | 最短路径、最少步数、层序遍历 |

结合本章：

- **马踏棋盘**要求走遍所有格子并记录完整路径，是在找哈密顿路径，只能 **DFS + 回溯**。
- 如果题目变成“马从 A 走到 B **最少需要几步**”（LeetCode 1197），就应该用 **BFS**。

### Q5：回溯、动态规划、贪心有什么区别？【高频】

| | 回溯 | 动态规划 | 贪心 |
| --- | --- | --- | --- |
| 思想 | 穷举所有可能，走不通就撤销 | 把问题拆成**重叠子问题**，保存子问题的解，自底向上（或记忆化）求解 | 每一步都做**当前看起来最优**的选择，不回头 |
| 适用条件 | 需要所有解或可行解，没有更好的结构可利用 | **最优子结构 + 重叠子问题** | **最优子结构 + 贪心选择性质** |
| 结果 | 能得到所有解，保证正确 | 保证最优 | 只有满足贪心选择性质时才最优 |
| 时间复杂度 | 通常为指数级或阶乘级 | 一般为多项式级（状态数 × 转移代价） | 通常最低，如 O(n log n) |
| 典型问题 | N 皇后、全排列、数独 | 背包、最长公共子序列、编辑距离 | 区间调度、哈夫曼编码、Dijkstra |

关系：回溯中如果出现大量**重复的子状态**，加上记忆化就变成了动态规划；本章是“回溯保证正确，贪心决定搜索顺序”的组合用法。

### Q6：如何判断一个问题能不能用贪心？【中频】

1. 需要同时满足：
   - **贪心选择性质**：每一步的局部最优选择，能导向全局最优解；
   - **最优子结构**：做出选择后，剩下的子问题的最优解加上当前选择，就是原问题的最优解。
2. 证明方法：常用**交换论证**——假设存在一个最优解与贪心解不同，证明把它的选择换成贪心的选择后不会变差。
3. 实践中：先尝试找**反例**。例如硬币面额 `{1, 3, 4}` 凑 6：贪心先拿 4，得到 `4 + 1 + 1` 共 3 枚；最优解是 `3 + 3` 共 2 枚，所以这里不能用贪心，要用动态规划。而人民币面额 `{1, 2, 5, 10, 20, 50, 100}` 用贪心是最优的。
4. 经典的正确贪心：区间调度（按**结束时间**排序）、哈夫曼编码、Dijkstra（要求无负权边）、Prim / Kruskal 最小生成树。

### Q7：马踏棋盘中的 Warnsdorff 规则是什么原理？能保证一定有解吗？【中频】

- **规则**：每一步从候选位置中，优先选择“**下一步可走的未访问位置最少**”的格子（详见上文第 6 节）。
- **直觉**：出路少的格子（尤其是角落和边缘）如果现在不走，以后它周围的格子被访问后，它就成了无法到达的“孤岛”，必然导致回溯；先走难走的格子，把容易走的留到后面。
- **它是启发式，不保证一定成功**：
  - 出路数相同时如何选择（tie-breaking）会影响结果，在某些棋盘尺寸和起点下，只用贪心、不回溯会走进死路；
  - 所以本章采用“**回溯 + 贪心排序**”：贪心让绝大多数情况一次走通，回溯保证在贪心失败时仍然能找到解（只要有解）。
- **解的存在性**：对于 n×n 棋盘，**n ≥ 5** 时一定存在骑士周游路线（不要求回到起点）；n = 2、3、4 时无解。
- 课程代码的改进点：`sort` 统计的出路数包含已访问的格子，改为只统计未访问的格子才是标准的 Warnsdorff 规则（详见上文第 8 节）。

### Q8：马踏棋盘的时间复杂度是多少？【中频】

设棋盘共 N = X × Y 个格子：

- **纯回溯**：搜索树深度为 N，每个节点最多 8 个分支（除起点外，来时的格子已访问，最多 7 个有效分支），最坏时间复杂度为 **O(8^N)** 量级的指数级。6×6 课程实测约 38 秒，8×8 纯回溯在很多起点下会跑非常久。
- **Warnsdorff 贪心（不需要回溯时）**：每一步对至多 8 个候选位置分别计算出路数（每个 O(8)）并排序，单步是常数时间，总时间约 **O(N)**。贪心**不改变最坏情况复杂度**，但大幅减少了实际的回溯次数（课程实测降到约 5 毫秒）。
- **空间复杂度**：棋盘和 `visited` 数组 O(N)，递归深度最多 N 层，也是 O(N)。

### Q9：递归太深会怎样？马踏棋盘会栈溢出吗？【高频】

- 每次方法调用都会在**虚拟机栈**中压入一个栈帧（局部变量表、操作数栈等），递归层数过深时抛出 **`StackOverflowError`**（属于 `Error`，不应该去 catch 它来“修复”程序）。
- 本章递归深度等于步数：6×6 是 36 层，8×8 是 64 层，完全没问题；但如果棋盘为 100×100，递归深度达到 10000 层，每层还有局部变量和 `ArrayList`，在默认栈大小下就有溢出风险。
- 解决办法：
  1. 调整栈大小：启动参数 `-Xss`（如 `-Xss4m`），或创建线程时用 `new Thread(group, runnable, name, stackSize)` 指定；
  2. **递归改迭代**，用显式栈（见 Q10）；
  3. 注意：Java（HotSpot）**不支持尾递归优化**，把递归写成尾递归形式也不会减少栈帧。

### Q10：如何把递归回溯改成迭代？【中频】

思路：用 `Deque` 模拟调用栈，每个栈帧保存“**当前位置 + 候选列表 + 下一个要尝试的候选下标**”，入栈相当于“做选择并递归”，出栈相当于“撤销选择并回溯”。

```java
static class Frame {
    int row, col;
    List<Point> cands;   // 已按 Warnsdorff 规则排好序的候选位置
    int next = 0;        // 下一个要尝试的候选下标
    Frame(int row, int col, List<Point> cands) { this.row = row; this.col = col; this.cands = cands; }
}

static boolean traversalIterative(int startRow, int startCol) {
    Deque<Frame> stack = new ArrayDeque<>();
    chessBoard[startRow][startCol] = 1;
    visited[startRow * X + startCol] = true;
    stack.push(new Frame(startRow, startCol, sortedNext(new Point(startCol, startRow))));

    while (!stack.isEmpty()) {
        if (stack.size() == X * Y) return true;           // 栈中帧数 = 已走步数，走满即成功
        Frame f = stack.peek();
        if (f.next < f.cands.size()) {
            Point p = f.cands.get(f.next++);              // 取下一个候选
            if (!visited[p.y * X + p.x]) {                // 做选择，相当于递归调用
                chessBoard[p.y][p.x] = stack.size() + 1;
                visited[p.y * X + p.x] = true;
                stack.push(new Frame(p.y, p.x, sortedNext(p)));
            }
        } else {                                          // 候选都试过了：撤销选择，相当于递归返回
            stack.pop();
            chessBoard[f.row][f.col] = 0;
            visited[f.row * X + f.col] = false;
        }
    }
    return false;                                         // 栈空：无解
}
// sortedNext(p) = next(p) 后再调用本章的 sort(ps)
```

这样递归深度不再受虚拟机栈限制，栈帧对象存放在堆中；代价是代码更复杂，需要手动维护每一层的状态。

---

## 本章重点回顾

- [ ] 问题：马走日，每格只进一次，走遍 X×Y 棋盘；结果用二维数组记录步数。
- [ ] 数据结构：`int[][] chessBoard` 记步数，`boolean[] visited` 用 `row * X + col` 记访问，`finished` 标记成功，`Point` 的 x 是列、y 是行。
- [ ] `next`：根据 8 个方向判断越界，合法的点 `new Point(p1)` 加入 `ArrayList`。
- [ ] `traversalChessBoard`：标记 → 求候选点 → 逐个递归未访问的点 → `step < X*Y && !finished` 时撤销（回溯），否则 `finished = true`。
- [ ] 回溯三步：做选择、递归、撤销选择。
- [ ] 贪心优化：按“下一步的出路数”升序排序（`Comparator` 返回 `next(o1).size() - next(o2).size()`），优先走出路少的格子；6×6 实测从约 38 秒降到约 5 毫秒。
