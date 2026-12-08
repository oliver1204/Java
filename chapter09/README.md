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
