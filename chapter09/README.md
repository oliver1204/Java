# 第 9 章 项目：房屋出租系统 学习笔记

本章是一个综合项目：用第 8 章学过的面向对象知识（封装、对象数组、引用传递、分层调用等），完成一个**基于文本界面的房屋出租系统**。重点不在于语法新知识，而在于学会**分层设计**和**一个功能一个功能地化繁为简实现**。

> 源码位于 `houserent/` 目录，包名为 `com.hspedu.houserent`（与 `chapter08/src/com/hspedu/houserent` 内容相同）。

---

## 1. 项目需求

实现对房屋信息的管理，主菜单如下：

```
=============房屋出租系统菜单============
			1 新 增 房 源
			2 查 找 房 屋
			3 删 除 房 屋 信 息
			4 修 改 房 屋 信 息
			5 房 屋 列 表
			6 退      出
请输入你的选择(1-6):
```

每条房屋信息包含：**编号、房主、电话、地址、月租、状态（未出租/已出租）**。

| 功能 | 要求 |
| --- | --- |
| 新增房源 | 输入姓名、电话、地址、月租、状态；**编号由系统自动分配（自增长）** |
| 查找房屋 | 输入编号，显示该房屋信息，不存在则提示 |
| 删除房屋 | 输入编号（-1 表示放弃），**需要确认 Y/N** 后再删除 |
| 修改房屋 | 输入编号（-1 表示放弃），逐项显示原值，**直接回车表示不修改该项** |
| 房屋列表 | 以表格形式显示所有房屋信息 |
| 退出 | **需要确认 Y/N**，只有输入 Y 才退出 |

---

## 2. 分层设计（程序框架图）

开发前先设计程序框架：系统有哪些类（文件），类之间是什么调用关系。

```
HouseRentApp（入口：创建 HouseView 并显示主菜单）
      │
      ▼
HouseView  【界面层 view】     —— 显示界面、接收用户输入、调用 HouseService
      │  调用
      ▼
HouseService 【业务层 service】 —— 用 House[] 保存数据，响应 view 的调用，完成增删改查 (CRUD)
      │  操作
      ▼
House 【数据层 domain/model】   —— 一个 House 对象表示一条房屋信息

Utility 【工具类 utils】        —— 被 HouseView 调用，处理各种键盘输入
```

| 层 / 包 | 类 | 职责 |
| --- | --- | --- |
| 入口 | `HouseRentApp` | `new HouseView().mainMenu();` 程序的入口 |
| `view` | `HouseView` | 1. 显示界面 2. 接收用户输入 3. 调用 `HouseService` 完成对房屋信息的各种操作 |
| `service` | `HouseService` | 1. 响应 `HouseView` 的调用 2. 完成对房屋信息的各种操作，即增删改查：c[create] r[read] u[update] d[delete] |
| `domain` | `House` | 实体类：属性 + 构造器 + getter/setter + `toString()` |
| `utils` | `Utility` | 工具类，处理各种情况的用户输入，按程序员的需求得到控制台输入 |

**分层的意义**：

1. 各层职责单一：界面层只负责交互，不直接操作数组；业务层只管数据，不负责打印菜单。
2. 层与层之间通过方法调用和返回值（如 `boolean`、`House`、`House[]`）交流，修改某一层不会牵动全部代码，便于维护和扩展。
3. 输入处理被封装到工具类中，避免在每个功能里重复写校验代码。

**实现顺序（化繁为简）**：先写 `House` 和 `HouseView` 的主菜单 → 再按“列表 → 添加 → 删除 → 退出确认 → 查找 → 修改”逐个功能实现，每完成一个功能就运行测试。每个功能都按 **view 方法（接收输入、显示结果） + service 方法（处理数据）** 成对实现。

---

## 3. domain 层：House 类

```java
public class House {
    // 编号  房主  电话  地址  月租  状态(未出租/已出租)
    private int id;
    private String name;
    private String phone;
    private String address;
    private int rent;
    private String state;

    public House(int id, String name, String phone, String address, int rent, String state) { ... }
    // getter / setter ...

    // 为了方便输出对象信息，重写 toString，按列表的列对齐
    @Override
    public String toString() {
        return id + "\t\t" + name + "\t" + phone + "\t\t" + address + "\t" + rent + "\t" + state;
    }
}
```

要点：

1. 属性全部 `private`，通过 getter/setter 访问——**封装**。
2. 重写 `toString()` 后，`System.out.println(house)` 直接按表格一行的格式输出（直接打印对象会自动调用 `toString`）。

示例代码：`houserent/domain/House.java`

---

## 4. service 层：HouseService 类

### 4.1 属性与构造器

```java
private House[] houses;       // 保存 House 对象
private int houseNums = 1;    // 记录当前有多少个房屋信息
private int idCounter = 1;    // 记录当前的 id 增长到哪个值

public HouseService(int size) {
    houses = new House[size];  // 创建 HouseService 对象时指定数组大小
    // 为了配合测试列表信息，初始化一个 House 对象
    houses[0] = new House(1, "jack", "112", "海淀区", 2000, "未出租");
}
```

- `HouseView` 中 `new HouseService(2)`，即数组容量为 2。
- 因为构造器中预先放入了一条 id 为 1 的数据，所以 `houseNums` 和 `idCounter` 的初值都是 1。
- `houseNums` 是**实际存放的房屋个数**，`houses.length` 是**数组容量**，两者不同。

### 4.2 房屋列表 list

```java
public House[] list() {
    return houses;
}
```

直接返回数组（返回的是数组的引用）。

### 4.3 添加 add —— 编号自增长

```java
public boolean add(House newHouse) {
    if (houseNums == houses.length) {     // 数组已满，不能再添加
        System.out.println("数组已满，不能再添加了...");
        return false;
    }
    houses[houseNums++] = newHouse;       // 放到第一个空位，然后个数 +1
    newHouse.setId(++idCounter);          // id 自增长，更新 newHouse 的 id
    return true;
}
```

设计要点：

1. **编号由系统分配**：view 层创建 `House` 时 id 先传 0，由 service 用 `++idCounter` 生成新编号后 `setId`。
2. `houses[houseNums++] = newHouse;`：后置 `++`，先用 `houseNums` 作下标放入，再加 1。
3. `idCounter` **只增不减**：删除房屋后编号不会被回收复用，保证编号唯一。
4. **数组扩容**：源码中暂时没有实现扩容，数组满时直接返回 `false`（老师留作思考：“能否自己加入数组扩容机制”）。扩容思路与第 6 章数组扩容一致——新建一个更大的数组，把旧元素拷贝过去，再让 `houses` 指向新数组：
   ```java
   // 扩展思路（非源码）：在判断已满时扩容，而不是返回 false
   if (houseNums == houses.length) {
       House[] newHouses = new House[houses.length * 2];
       for (int i = 0; i < houses.length; i++) {
           newHouses[i] = houses[i];
       }
       houses = newHouses;
   }
   ```

### 4.4 查找 findById

```java
public House findById(int findId) {
    for (int i = 0; i < houseNums; i++) {   // 只遍历有效元素
        if (findId == houses[i].getId()) {
            return houses[i];
        }
    }
    return null;                             // 找不到返回 null
}
```

- 循环上限用 `houseNums` 而不是 `houses.length`，否则会访问到 `null` 元素而抛出空指针异常。
- 返回的是**数组元素的引用**——这一点是“修改”功能能够生效的关键（见 5.5）。

### 4.5 删除 del —— 元素前移（难点）

```java
public boolean del(int delId) {
    // 1. 先找到要删除的房屋信息对应的下标
    //    一定要搞清楚：下标和房屋的编号不是一回事
    int index = -1;
    for (int i = 0; i < houseNums; i++) {
        if (delId == houses[i].getId()) {
            index = i;
        }
    }
    if (index == -1) {        // delId 在数组中不存在
        return false;
    }
    // 2. 从 index 开始，后面的元素依次往前移一位
    for (int i = index; i < houseNums - 1; i++) {
        houses[i] = houses[i + 1];
    }
    // 3. 把当前存在的房屋信息的最后一个置为 null，同时个数 -1
    houses[--houseNums] = null;
    return true;
}
```

执行流程示意（删除 id=3，`houseNums = 4`）：

```
删除前： [H1, H2, H3, H4, null]    index = 2
前移后： [H1, H2, H4, H4, null]    循环 i 从 2 到 houseNums-2
置 null：[H1, H2, H4, null, null]  houses[--houseNums] = null，houseNums 变为 3
```

要点：

1. **id ≠ 下标**：删除过之后，编号与下标就不再一一对应了，必须先遍历查找下标。
2. 用 `index = -1` 作为“没找到”的标志。
3. 前移循环的终止条件是 `i < houseNums - 1`，避免 `houses[i + 1]` 越界。
4. `houses[--houseNums] = null`：前置 `--`，先把个数减 1，再用减后的值作为最后一个有效元素的下标置空。这样保证有效数据始终**连续存放在数组前部**，后面的 `null` 不会出现在中间。

示例代码：`houserent/service/HouseService.java`

---

## 5. view 层：HouseView 类

### 5.1 属性与主菜单

```java
private boolean loop = true;     // 控制显示菜单
private char key = ' ';          // 接收用户选择
private HouseService houseService = new HouseService(2);  // 数组大小为 2

public void mainMenu() {
    do {
        // 打印菜单 ...
        key = Utility.readChar();
        switch (key) {
            case '1': addHouse();   break;
            case '2': findHouse();  break;
            case '3': delHouse();   break;
            case '4': update();     break;
            case '5': listHouses(); break;
            case '6': exit();       break;
        }
    } while (loop);
}
```

- `do-while` + `loop` 标志控制菜单循环，与零钱通一致。
- `key` 是 `char`，所以 `case` 写 `'1'`（字符）而不是 `"1"`。
- view 持有一个 `HouseService` 对象作为属性，所有数据操作都委托给它。

### 5.2 房屋列表 listHouses

```java
House[] houses = houseService.list();
for (int i = 0; i < houses.length; i++) {
    if (houses[i] == null) {   // 如果为 null，就不用再显示了
        break;
    }
    System.out.println(houses[i]);   // 自动调用 House 的 toString
}
```

**老师提出的“坑”**：`list()` 返回的是整个数组，数组容量可能大于实际房屋数，后面的元素是 `null`。如果不判断，直接 `println(null)` 虽然只会打印 `null`，但若调用 `houses[i].getXxx()` 就会空指针。因为删除时保证了有效元素连续存放，所以遇到第一个 `null` 就可以 `break`。

### 5.3 添加 addHouse

```java
System.out.print("姓名: ");
String name = Utility.readString(8);
System.out.print("电话: ");
String phone = Utility.readString(12);
System.out.print("地址: ");
String address = Utility.readString(16);
System.out.print("月租: ");
int rent = Utility.readInt();
System.out.print("状态: ");
String state = Utility.readString(3);
// 创建 House 对象，注意 id 是系统分配的，这里先给 0
House newHouse = new House(0, name, phone, address, rent, state);
if (houseService.add(newHouse)) {
    System.out.println("=============添加房屋成功============");
} else {
    System.out.println("=============添加房屋失败============");
}
```

- 用 `Utility.readString(limit)` 限制每项输入的最大长度，`readInt()` 保证月租是合法整数。
- view 根据 service 返回的 `boolean` 决定显示成功还是失败，service 本身不负责界面提示（数组已满的提示除外）。

### 5.4 查找 findHouse

输入 id → `houseService.findById(findId)` → 不为 `null` 就打印该房屋，否则提示“查找房屋信息id不存在”。

### 5.5 修改 update —— 回车表示不修改（难点）

```java
int updateId = Utility.readInt();
if (updateId == -1) { System.out.println("你放弃修改房屋信息"); return; }

// 返回的是引用类型，即数组的元素本身！
House house = houseService.findById(updateId);
if (house == null) { System.out.println("修改房屋信息编号不存在.."); return; }

System.out.print("姓名(" + house.getName() + "): ");
String name = Utility.readString(8, "");   // 直接回车表示不修改，默认返回 ""
if (!"".equals(name)) {
    house.setName(name);
}
// 电话、地址、状态同理：readString(limit, "") + 判断是否为 ""
System.out.print("租金(" + house.getRent() + "):");
int rent = Utility.readInt(-1);             // 直接回车返回默认值 -1
if (rent != -1) {
    house.setRent(rent);
}
```

设计要点：

1. **为什么 `house.setXxx()` 能修改到数组里的数据？** 因为 `findById` 返回的是 `houses` 数组中元素的**引用**，`house` 和 `houses[i]` 指向堆中同一个 `House` 对象，所以通过 `house` 修改，就是修改 `HouseService` 中数组的元素，不需要再写一个“放回数组”的方法。
2. **回车不修改**：利用 `Utility` 中带默认值的读取方法——`readString(limit, "")` 直接回车返回 `""`，`readInt(-1)` 直接回车返回 `-1`；然后只在值不是默认值时才调用 setter。
3. 提示语中用括号显示原值，如 `姓名(jack):`，方便用户对照。
4. 输入 `-1` 表示放弃操作，用 `return` 提前结束方法（“过关斩将”式：先排除放弃、不存在等情况）。

### 5.6 删除 delHouse —— 确认删除

```java
int delId = Utility.readInt();
if (delId == -1) { System.out.println("放弃删除房屋信息"); return; }
// 该方法本身就有循环判断的逻辑，必须输入 Y/N
char choice = Utility.readConfirmSelection();
if (choice == 'Y') {
    if (houseService.del(delId)) {
        System.out.println("删除房屋信息成功");
    } else {
        System.out.println("房屋编号不存在，删除失败");
    }
} else {
    System.out.println("放弃删除房屋信息");
}
```

### 5.7 退出 exit —— 确认退出

```java
public void exit() {
    char c = Utility.readConfirmSelection();   // 使用 Utility 提供的方法完成确认
    if (c == 'Y') {
        loop = false;
    }
}
```

对比零钱通中自己写 `while(true) + break` 的确认逻辑，这里把它封装进了工具类，view 中一行即可复用。

示例代码：`houserent/view/HouseView.java`

---

## 6. 工具类 Utility

### 6.1 作用与特点

**处理各种情况的用户输入，并且能够按照程序员的需求，得到用户的控制台输入。** 老师提示：可以把它当做一个 API 直接使用，重点是会调用并理解其思路。

1. 所有方法都是 `static`（静态方法），**可以直接通过 `类名.方法名()` 调用**，不需要创建对象，如 `Utility.readInt()`（static 的细节在下一章讲）。
2. `Scanner` 也是静态属性：`private static Scanner scanner = new Scanner(System.in);`，整个程序共用一个。
3. 体现“**将小的功能封装到一个方法中**”的思想。

### 6.2 核心私有方法 readKeyBoard

```java
private static String readKeyBoard(int limit, boolean blankReturn) {
    String line = "";
    while (scanner.hasNextLine()) {          // 判断有没有下一行
        line = scanner.nextLine();           // 读取一整行
        if (line.length() == 0) {            // 用户直接回车
            if (blankReturn) return line;    // 允许空串：返回 ""
            else continue;                   // 不允许空串：继续等待输入
        }
        if (line.length() < 1 || line.length() > limit) {   // 长度超过 limit
            System.out.print("输入长度（不能大于" + limit + "）错误，请重新输入：");
            continue;
        }
        break;                               // 0 < 长度 <= limit，接受
    }
    return line;
}
```

- `limit`：允许的最大长度。
- `blankReturn`：`true` 表示可以读空字符串（用于“回车取默认值”），`false` 表示不能读空字符串。
- 用 `nextLine()` 读取整行，才能识别“直接回车”这一输入。
- 其它所有公开方法都基于它实现。

### 6.3 公开方法一览

| 方法 | 功能 | 实现要点 |
| --- | --- | --- |
| `char readMenuSelection()` | 读取 1~5 的菜单选项 | `readKeyBoard(1, false)` 取 `charAt(0)`，不在范围内循环重输（本项目未使用） |
| `char readChar()` | 读取一个字符 | `readKeyBoard(1, false).charAt(0)`，主菜单使用 |
| `char readChar(char defaultValue)` | 读取一个字符，直接回车返回默认值 | `readKeyBoard(1, true)`，长度为 0 返回默认值 |
| `int readInt()` | 读取整数 | `readKeyBoard(10, false)` 后 `Integer.parseInt`，捕获 `NumberFormatException` 提示“数字输入错误”并循环重输 |
| `int readInt(int defaultValue)` | 读取整数，直接回车返回默认值 | 读到 `""` 返回默认值，否则同上（修改租金时用 `readInt(-1)`） |
| `String readString(int limit)` | 读取不超过 limit 长度的字符串 | `readKeyBoard(limit, false)`，不允许为空 |
| `String readString(int limit, String defaultValue)` | 同上，直接回车返回默认值 | `readKeyBoard(limit, true)`，为 `""` 时返回默认值 |
| `char readConfirmSelection()` | 读取确认选项 Y 或 N | 先提示“请输入你的选择(Y/N)”；`readKeyBoard(1, false).toUpperCase()` 把 y/n **转成大写**，不是 Y/N 就循环重输，最终只会返回 `'Y'` 或 `'N'` |

细节：

1. 同名方法 `readChar`、`readInt`、`readString` 带不带默认值参数构成**方法重载**。
2. `for (;;)` 是无限循环，满足条件才 `break`，这是“必须输入合法值”的通用写法。
3. `readInt` 中的 `try-catch` 是异常处理（后续章节详细讲），这里理解为：输入的不是数字时不会让程序崩溃，而是提示重新输入。

### 6.4 TestUtility

测试类，演示 `Utility.readString(3)`、`Utility.readString(10, "hspedu")`（直接回车得到 `"hspedu"`），并说明 `A.cry()` 能用类名直接调用是因为 `cry` 是 `static` 方法。

示例代码：`houserent/utils/Utility.java`、`houserent/utils/TestUtility.java`

---

## 7. 入口类 HouseRentApp 与附带的小知识点

```java
public static void main(String[] args) {
    byte b1 = 123;
    b1 += 100000;          // 如果写成 b1 = b1 + 100000; 编译都不能通过
    System.out.println(b1);

    byte b2 = 123;
    b2 = (byte) (b2 + 100000);
    System.out.println(b2);

    // 创建 HouseView 对象，并且显示主菜单，是整个程序的入口
    new HouseView().mainMenu();
    System.out.println("===你退出房屋出租系统==");
}
```

入口前面插入了一个复合赋值运算符的复习：

1. `b1 = b1 + 100000` 中 `b1 + 100000` 的结果是 `int`，赋给 `byte` 需要强转，因此**编译错误**。
2. `b1 += 100000` 等价于 `b1 = (byte)(b1 + 100000)`，**复合赋值运算符会进行隐式的类型转换**，可以编译通过。
3. 两种写法结果相同：123 + 100000 = 100123，强转为 `byte` 只保留低 8 位，100123 − 391 × 256 = **27**，两行都输出 `27`。

`new HouseView().mainMenu();` 使用**匿名对象**调用主菜单；当 `loop` 被置为 `false` 后 `mainMenu()` 返回，打印退出提示。

示例代码：`houserent/HouseRentApp.java`

---

## 8. 易错点汇总

1. **编号和下标不是一回事**：删除、查找都要按 `getId()` 匹配，不能直接用 id 当下标。
2. 遍历有效数据用 `houseNums`，遍历整个数组 `houses.length` 时要处理 `null`。
3. `houses[houseNums++]`（先用后加）与 `houses[--houseNums]`（先减后用）的前后置区别。
4. 删除时元素前移的循环边界 `i < houseNums - 1`，前移后要把最后一个有效位置置 `null`。
5. `findById` 返回的是引用，修改它就是修改数组中的对象。
6. “回车不修改”依赖带默认值的读取方法 + 判断是否等于默认值。
7. `switch (key)` 中 `key` 为 `char`，`case` 要用字符字面量 `'1'`。
8. 当前实现数组容量固定为 2（含 1 条初始数据），只能再加 1 条，扩容需自行实现。

---

## 面试重点

> 小项目在面试中通常以“介绍一下你做过的项目”的形式出现，面试官会顺着项目追问设计思路、数据结构和可扩展性。下面结合本项目总结常见问题，不局限于课程源码。频率标注：【高频】几乎必问，【中频】常见追问。

### Q1：介绍一下这个项目的整体架构，各层的职责是什么？和 MVC 是什么关系？【高频】

- 分层与职责详见上文第 2 节：`HouseView`（界面层）→ `HouseService`（业务层）→ `House`（实体/数据），`Utility` 为工具类，`HouseRentApp` 为入口。
- 与 **MVC** 的对应关系：

| MVC | 含义 | 本项目 |
| --- | --- | --- |
| Model（模型） | 数据与业务逻辑 | `House`（实体）+ `HouseService`（业务与数据存储） |
| View（视图） | 展示数据、与用户交互 | `HouseView` 中打印菜单、列表的部分 |
| Controller（控制器） | 接收输入、调度模型、选择视图 | `HouseView` 中 `switch` 分发菜单选项的部分（本项目 V 和 C 合在一个类中） |

- 实际 Java Web 后端常见的分层是 **Controller → Service → DAO（Mapper）→ 数据库**，实体类（Entity/POJO）贯穿各层。可以这样回答：本项目的 `HouseService` 同时承担了 Service 和 DAO 的职责（既有业务逻辑又直接操作数组），如果做成正式项目，应把“数据存取”抽成独立的 `HouseDao`。

### Q2：为什么要分层？什么是高内聚、低耦合？【高频】

- **高内聚**：一个模块（类）只负责一类紧密相关的职责，如 `HouseService` 只管房屋数据的增删改查，不负责打印菜单。
- **低耦合**：模块之间依赖尽量少、尽量通过稳定的接口交互，如 `HouseView` 只调用 `houseService.add(house)` 并根据返回的 `boolean` 提示结果，不关心数据存在数组里还是数据库里。
- 分层的收益：
  1. **职责单一**，代码易读、易定位问题（对应“单一职责原则”）；
  2. **便于修改和替换**：把控制台界面换成 Web 页面只需改 view 层，把数组换成数据库只需改 service/dao 层；
  3. **便于复用和测试**：service 层不依赖控制台，可以单独写单元测试；
  4. **便于分工协作**。
- 进一步解耦的做法：为业务层定义接口 `HouseService`，实现类 `HouseServiceArrayImpl`，view 依赖接口而非具体实现（**依赖倒置原则**）；在 Spring 中再通过依赖注入（IoC/DI）由容器装配，view 中不必自己 `new`。

### Q3：项目里用数组存数据有什么问题？为什么实际开发更多用 `ArrayList`？`ArrayList` 是怎么扩容的？【高频】

数组的问题：容量固定（本项目 `new HouseService(2)` 只能再加 1 条，见上文第 8 节易错点 8），扩容、删除时元素移动都要自己写，还要额外维护 `houseNums` 记录有效个数。

| 对比项 | 数组 `House[]` | `ArrayList<House>` |
| --- | --- | --- |
| 容量 | 创建时固定 | 自动扩容 |
| 元素个数 | 需自己维护（`houseNums`） | `size()` |
| 增删 | 自己写移动、置 `null` 逻辑 | `add` / `remove` 内部用 `System.arraycopy` 完成 |
| 类型 | 可存基本类型 | 只能存对象（基本类型需包装类），支持泛型 |
| 性能 | 略优，无额外开销 | 底层也是数组（`Object[] elementData`），随机访问同样 O(1) |

`ArrayList` 扩容机制（以 **JDK 8** 为例）：

1. `new ArrayList<>()` 时底层是一个**空数组**，第一次 `add` 时才扩容到默认容量 **10**（懒加载）；
2. 容量不足时扩容为原来的 **1.5 倍**：`newCapacity = oldCapacity + (oldCapacity >> 1)`；
3. 扩容通过 `Arrays.copyOf` 创建新数组并拷贝旧数据，代价是 O(n)，所以已知数据量时最好用 `new ArrayList<>(初始容量)` 预分配。

这正是本项目“数组扩容思路”（新建大数组 + 拷贝 + 改引用）的工业级实现。

### Q4：删除房屋的时间复杂度是多少？如何优化查找和删除？【中频】

- 本项目 `del`（详见上文第 4.5 节）：先遍历查找下标 O(n)，再把后续元素前移 O(n)，整体 **O(n)**；`findById` 也是 O(n)。`ArrayList.remove(index)` 同样需要移动元素，也是 O(n)。
- 优化思路：
  1. **按 id 频繁查找/删除** → 用 `HashMap<Integer, House>`，以 id 为 key，查找、删除平均 **O(1)**；需要保持插入顺序可用 `LinkedHashMap`。
  2. 如果不要求有效元素连续、可以打乱顺序，可把**最后一个元素移到被删位置**，删除移动部分降为 O(1)。
  3. `LinkedList` 删除节点本身是 O(1)，但按 id 定位节点仍需 O(n)，并不能真正解决问题。
- 追问：在 `for-each` 遍历 `ArrayList` 时调用 `list.remove()` 会抛 `ConcurrentModificationException`（fail-fast 机制），应使用 `Iterator.remove()` 或 `list.removeIf(h -> h.getId() == id)`（JDK 8 起）。

### Q5：现在数据存在内存里，程序一退出就丢失。如何做持久化？【高频】

由易到难的几种方案：

1. **文件**：退出时把数据写入文本文件（如 CSV、JSON），启动时读回；或让 `House` 实现 `Serializable`，用 `ObjectOutputStream` / `ObjectInputStream` 序列化整个集合（IO 流在后续章节学习）。
2. **数据库**（正式做法）：建 `house` 表，id 列使用数据库**自增主键**取代 `idCounter`；通过 **JDBC**（或 `JdbcTemplate`、MyBatis 等框架）实现 CRUD。
3. 结构上新增 **DAO 层**：`HouseDao` 负责 SQL/文件操作，`HouseService` 调用 `HouseDao` 并处理业务规则。由于分层，view 层**一行都不用改**——这正是分层的价值（可呼应 Q2）。

补充：若改成多用户同时访问（如 Web 版），内存中的数组和 `idCounter++` 都**不是线程安全的**，需要加锁、使用 `AtomicInteger`，或直接交给数据库的事务与自增主键处理。

### Q6：项目是如何做输入校验的？校验应该放在哪一层？【中频】

- 本项目由 `Utility` 统一处理（详见上文第 6 节）：`readKeyBoard(limit, blankReturn)` 用 `for(;;)` 循环读取，长度不合法或格式错误（如 `readInt` 中捕获 `NumberFormatException`）就提示重新输入，直到合法为止；`readConfirmSelection()` 只接受 Y/N。
- 好处：校验逻辑集中、复用，view 层各功能不必重复写。
- 追问“校验放在哪一层”：
  1. **界面层**做格式校验（非空、长度、数字格式），提升用户体验；
  2. **业务层**必须做业务规则校验（如租金不能为负、状态只能是“已出租/未出租”），因为业务层可能被其他入口调用，**不能只依赖界面层校验**（Web 开发中称为“前端校验不可信，后端必须再校验”）；
  3. 数据库层用约束（非空、唯一、长度）兜底。

### Q7：如果要新增功能（如按区域查询、按租金排序、分页显示），你会怎么扩展？【中频】

- 按分层“成对新增”：view 层增加菜单项和对应方法（接收输入、显示结果），service 层增加业务方法（如 `List<House> findByAddress(String address)`），**不修改已有功能的代码**，符合**开闭原则**（对扩展开放、对修改关闭）。
- 实现示例思路：
  - 按区域查询：遍历过滤，或 JDK 8 起用 Stream：`list.stream().filter(h -> h.getAddress().equals(addr)).collect(Collectors.toList())`；
  - 按租金排序：`list.sort(Comparator.comparingInt(House::getRent))`（JDK 8 起）；
  - 分页：根据页码和每页条数计算起止下标，`subList(from, to)`；数据库中用 `LIMIT offset, size`（MySQL）。
- 菜单分支越来越多时，可以把每个菜单项抽象成命令对象，用 `Map<Character, Runnable>` 代替冗长的 `switch`。

### Q8：`findById` 直接返回数组中对象的引用，修改功能利用了这一点，这样有什么隐患？【中频】

- 现状（详见上文第 5.5 节）：view 拿到 `findById` 返回的引用后直接调 setter 修改，因为引用指向的就是数组中的同一个对象，所以修改立即生效。
- 隐患：view 层**绕过了 service 层直接修改数据**，业务校验无法集中执行，也违背了“view 只负责交互、service 负责数据操作”的分层约定；一旦改成数据库存储，修改内存对象并不会写回数据库。
- 改进：service 提供 `boolean update(House house)` 方法，由 service 完成校验与保存；对外返回数据时可以返回**副本**（防御性拷贝），或让实体对外只读。

---

## 9. 本章重点回顾

- [ ] 能画出 `HouseRentApp → HouseView → HouseService → House` 以及 `Utility` 的分层调用关系，说清各层职责。
- [ ] 理解“先搭框架、再逐个功能实现、每个功能 view + service 成对编写、写完就测试”的开发流程。
- [ ] `House` 实体类的封装与 `toString()` 重写。
- [ ] `HouseService` 用 `House[]` + `houseNums` + `idCounter` 管理数据；编号自增长 `setId(++idCounter)`。
- [ ] 删除：先找下标（`index = -1` 标志）→ 后续元素前移 → `houses[--houseNums] = null`。
- [ ] 修改：`findById` 返回引用直接 setter 修改；`readString(limit, "")` / `readInt(-1)` 实现回车不修改。
- [ ] 删除与退出都通过 `Utility.readConfirmSelection()` 进行 Y/N 确认。
- [ ] 列表遍历时遇到 `null` 即 `break` 的“坑”。
- [ ] 数组扩容的思路（新建大数组 + 拷贝 + 改引用）。
- [ ] `Utility` 的核心 `readKeyBoard(limit, blankReturn)`、静态方法用类名调用、方法重载、`for(;;)` 循环校验输入。
- [ ] 复合赋值运算符 `+=` 自带强制类型转换。

---

> 说明：本目录根下的 `SpringBeanTest.java`、`JdbcTemplateTest.java`、`Monster.java` 属于后续 Spring 课程（Bean 配置、`JdbcTemplate`）的测试代码，与本章房屋出租项目无关。
