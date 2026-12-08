# 第 14 章 集合 学习笔记

本章系统学习 Java 集合框架：单列集合 `Collection`（`List`、`Set`）和双列集合 `Map`，并**结合源码**分析 `ArrayList`、`Vector`、`LinkedList`、`HashSet`/`HashMap`、`LinkedHashSet`、`TreeSet`/`TreeMap`、`Hashtable` 的底层机制，最后介绍 `Collections` 工具类和集合选型。

> 说明：本章源码分析均基于 JDK 8。本章代码没有使用泛型（下一章才学），所以元素类型都是 `Object`，类上加了 `@SuppressWarnings({"all"})` 压制警告。

---

## 一、集合概述与体系

### 1.1 为什么需要集合

数组的不足：

1. 长度开始时必须指定，而且一旦指定，不能更改；
2. 保存的必须是同一类型的元素；
3. 使用数组进行增加/删除元素比较麻烦（需要新建数组、拷贝）。

集合的好处：

1. 可以**动态保存**任意多个对象，使用方便；
2. 提供了一系列方便的操作对象的方法：`add`、`remove`、`set`、`get` 等；
3. 增删元素的代码简洁明了。

### 1.2 集合体系图（必须记住）

集合主要分两组：**单列集合**（`Collection`）和**双列集合**（`Map`，存放 K-V）。

```
Collection（接口，单列）
├── List（接口：有序、可重复、支持索引）
│   ├── ArrayList   —— Object[] 数组，线程不安全
│   ├── LinkedList  —— 双向链表，线程不安全
│   └── Vector      —— Object[] 数组，线程安全
└── Set（接口：无序、不可重复、无索引）
    ├── HashSet         —— 底层 HashMap
    │   └── LinkedHashSet —— 底层 LinkedHashMap
    └── TreeSet         —— 底层 TreeMap（实现了 SortedSet / NavigableSet）

Map（接口，双列 K-V）
├── HashMap
│   └── LinkedHashMap
├── Hashtable
│   └── Properties
└── TreeMap（实现了 SortedMap / NavigableMap）
```

- `Collection` 接口有两个重要的子接口 `List` 和 `Set`，它们的实现子类都是单列集合。
- `Map` 接口的实现子类是双列集合，存放 K-V。
- `Collection` 继承了 `Iterable` 接口，所以所有单列集合都可以用迭代器遍历。
- 根目录 `Collection.uml`、`Map.uml` 是 IDEA 生成的类图，可以打开对照。

示例代码：`collection_/Collection_.java`

---

## 二、Collection 接口

### 2.1 特点

1. `Collection` 的实现子类可以存放多个元素，每个元素可以是 `Object`；
2. 有些实现类可以存放重复元素（`List`），有些不可以（`Set`）；
3. 有些是有序的（`List`），有些不是有序的（`Set`）；
4. `Collection` 接口没有直接的实现子类，是通过它的子接口 `Set` 和 `List` 来实现的。

### 2.2 常用方法（以 ArrayList 演示）

| 方法 | 作用 |
| --- | --- |
| `add(obj)` | 添加单个元素 |
| `remove(obj)` | 删除指定元素（`List` 还有 `remove(int index)` 按索引删除） |
| `contains(obj)` | 查找元素是否存在 |
| `size()` | 获取元素个数 |
| `isEmpty()` | 判断是否为空 |
| `clear()` | 清空 |
| `addAll(Collection)` | 添加多个元素 |
| `containsAll(Collection)` | 查找多个元素是否都存在 |
| `removeAll(Collection)` | 删除多个元素 |

```java
List list = new ArrayList();
list.add("jack");
list.add(10);          // 自动装箱：list.add(new Integer(10))
list.add(true);
list.remove(true);     // 删除指定对象 → [jack, 10]
list.contains("jack"); // true
list.size();           // 2
```

**易错点**：`list.remove(10)` 会被当成按**索引**删除（匹配 `remove(int)`）；要删除元素 10，需要写 `list.remove(Integer.valueOf(10))`。

示例代码：`collection_/CollectionMethod.java`

### 2.3 Iterator 迭代器遍历

**概念**

1. `Iterator` 对象称为迭代器，主要用于遍历 `Collection` 集合中的元素。
2. 所有实现了 `Collection` 接口的集合类都有一个 `iterator()` 方法，用以返回一个实现了 `Iterator` 接口的对象。
3. `Iterator` 仅用于遍历集合，本身并不存放对象。

**执行原理**

```java
Iterator iterator = col.iterator();  // 得到集合的迭代器
while (iterator.hasNext()) {         // hasNext()：判断是否还有下一个元素
    Object obj = iterator.next();    // next()：①指针下移 ②将下移后位置上的元素返回
    System.out.println(obj);
}
```

**注意事项**

1. 调用 `next()` 之前**必须**先调用 `hasNext()` 检测，否则没有下一个元素时会抛出 `NoSuchElementException`。
2. 退出 `while` 循环后，迭代器指向最后一个元素，再调用 `next()` 会抛 `NoSuchElementException`。
3. 如果希望**再次遍历，需要重置迭代器**：`iterator = col.iterator();`
4. IDEA 快捷键：`itit` 快速生成 while 迭代代码；`Ctrl + J` 查看所有快捷模板。
5. 迭代过程中不要用集合自身的 `add`/`remove` 修改集合结构，否则会抛 `ConcurrentModificationException`（底层通过 `modCount` 检测，即 fail-fast）；需要删除时用 `iterator.remove()`。

示例代码：`collection_/CollectionIterator.java`

### 2.4 增强 for 循环

```java
for (Object book : col) {
    System.out.println("book=" + book);
}
```

1. 增强 for 可以用于 `Collection` 集合，也可以直接用于数组。
2. 增强 for 的**底层仍然是迭代器**（Debug 可以看到调用了 `iterator()`、`hasNext()`、`next()`），可以理解成简化版的迭代器遍历。
3. IDEA 快捷键：输入大写 `I` 回车。

示例代码：`collection_/CollectionFor.java`、`collection_/CollectionExercise.java`（3 个 `Dog` 对象用迭代器和增强 for 两种方式遍历）

---

## 三、List 接口

### 3.1 特点

1. `List` 集合中元素**有序**（添加顺序和取出顺序一致）、且**可重复**。
2. `List` 中每个元素都有对应的顺序索引，即**支持索引**，索引从 0 开始。
3. `List` 容器中的元素都对应一个整数型的序号记载其在容器中的位置，可以根据序号存取容器中的元素。
4. 常用实现类：`ArrayList`、`LinkedList`、`Vector`。

示例代码：`list_/List_.java`

### 3.2 List 特有的常用方法（与索引相关）

| 方法 | 作用 |
| --- | --- |
| `void add(int index, Object ele)` | 在 index 位置插入 ele |
| `boolean addAll(int index, Collection eles)` | 从 index 位置开始将 eles 中的所有元素添加进来 |
| `Object get(int index)` | 获取 index 位置的元素 |
| `int indexOf(Object obj)` | 返回 obj 首次出现的位置 |
| `int lastIndexOf(Object obj)` | 返回 obj 末次出现的位置 |
| `Object remove(int index)` | 移除 index 位置的元素，并返回此元素 |
| `Object set(int index, Object ele)` | 把 index 位置的元素替换为 ele（index 必须已存在） |
| `List subList(int fromIndex, int toIndex)` | 返回 `[fromIndex, toIndex)` 的子集合（左闭右开） |

示例代码：`list_/ListMethod.java`、`list_/ListExercise.java`

### 3.3 List 的三种遍历方式

`ArrayList`、`LinkedList`、`Vector` 都可以使用：

```java
// 1. 迭代器
Iterator iterator = list.iterator();
while (iterator.hasNext()) {
    Object obj = iterator.next();
}
// 2. 增强 for
for (Object o : list) { }
// 3. 普通 for（List 支持索引）
for (int i = 0; i < list.size(); i++) {
    Object obj = list.get(i);
}
```

示例代码：`list_/ListFor.java`

### 3.4 练习：对 List 中的 Book 按价格排序

用冒泡排序，通过 `get` 取出两个 `Book`，比较价格后用 `set` 交换位置。同一个 `sort(List list)` 方法对 `ArrayList`、`LinkedList`、`Vector` 都适用，体现了面向接口编程。

```java
public static void sort(List list) {
    int listSize = list.size();
    for (int i = 0; i < listSize - 1; i++) {
        for (int j = 0; j < listSize - 1 - i; j++) {
            Book book1 = (Book) list.get(j);
            Book book2 = (Book) list.get(j + 1);
            if (book1.getPrice() > book2.getPrice()) {  // 从小到大
                list.set(j, book2);
                list.set(j + 1, book1);
            }
        }
    }
}
```

示例代码：`list_/ListExercise02.java`

---

## 四、ArrayList

### 4.1 注意事项

1. `ArrayList` 可以加入 `null`，并且可以加入多个。
2. `ArrayList` 是由**数组**实现数据存储的。
3. `ArrayList` 基本等同于 `Vector`，但 `ArrayList` 是**线程不安全**的（执行效率高），源码中方法没有 `synchronized`。多线程情况下，不建议使用 `ArrayList`。

```java
public boolean add(E e) {     // 没有 synchronized
    ensureCapacityInternal(size + 1);  // Increments modCount!!
    elementData[size++] = e;
    return true;
}
```

示例代码：`collection_/ArrayListDetail.java`

### 4.2 底层结构与扩容机制（重点、难点）

**结论**

1. `ArrayList` 中维护了一个 `Object` 类型的数组 `elementData`：`transient Object[] elementData;`（`transient` 表示该属性不会被序列化）。
2. 创建 `ArrayList` 对象时，如果使用的是**无参构造器**，则初始 `elementData` 容量为 0（空数组）；**第 1 次添加，扩容为 10**；如需再次扩容，则扩容为 `elementData` 的 **1.5 倍**。
3. 如果使用的是**指定大小的构造器**，则初始 `elementData` 容量为指定大小；如需扩容，则直接扩容为 `elementData` 的 **1.5 倍**。

| 构造方式 | 初始容量 | 扩容过程 |
| --- | --- | --- |
| `new ArrayList()` | 0（`DEFAULTCAPACITY_EMPTY_ELEMENTDATA`） | 0 → 10 → 15 → 22 → 33 → … |
| `new ArrayList(8)` | 8 | 8 → 12 → 18 → 27 → … |

**源码分析（无参构造 + add）**

```java
// 1. 无参构造器：创建一个空的 elementData 数组
public ArrayList() {
    this.elementData = DEFAULTCAPACITY_EMPTY_ELEMENTDATA;   // {}
}

// 2. 执行 list.add(i)：先确定是否要扩容，再赋值（int 会先自动装箱）
public boolean add(E e) {
    ensureCapacityInternal(size + 1);
    elementData[size++] = e;
    return true;
}

// 3. 确定 minCapacity：如果是无参构造的空数组，第一次取 max(10, minCapacity)
private static int calculateCapacity(Object[] elementData, int minCapacity) {
    if (elementData == DEFAULTCAPACITY_EMPTY_ELEMENTDATA) {
        return Math.max(DEFAULT_CAPACITY, minCapacity);     // DEFAULT_CAPACITY = 10
    }
    return minCapacity;
}
private void ensureCapacityInternal(int minCapacity) {
    ensureExplicitCapacity(calculateCapacity(elementData, minCapacity));
}

// 4. modCount++ 记录集合被修改的次数；如果数组容量不够，调用 grow 扩容
private void ensureExplicitCapacity(int minCapacity) {
    modCount++;
    if (minCapacity - elementData.length > 0)
        grow(minCapacity);
}

// 5. 真正的扩容
private void grow(int minCapacity) {
    int oldCapacity = elementData.length;
    int newCapacity = oldCapacity + (oldCapacity >> 1);  // 1.5 倍
    if (newCapacity - minCapacity < 0)                   // 第一次 0*1.5=0 不够，直接用 10
        newCapacity = minCapacity;
    if (newCapacity - MAX_ARRAY_SIZE > 0)
        newCapacity = hugeCapacity(minCapacity);
    elementData = Arrays.copyOf(elementData, newCapacity);  // 保留原数据，扩容到新长度
}
```

**`grow` 方法流程**

1. 记录原容量 `oldCapacity`；
2. 计算 `newCapacity = oldCapacity + (oldCapacity >> 1)`，即 1.5 倍；
3. 如果新容量仍小于所需最小容量（如第一次扩容时 0 的 1.5 倍还是 0），就直接使用 `minCapacity`（第一次即 10）；
4. 如果超过 `MAX_ARRAY_SIZE`（`Integer.MAX_VALUE - 8`），调用 `hugeCapacity` 处理；
5. 使用 `Arrays.copyOf` 创建新数组并拷贝原有元素，`elementData` 指向新数组。

**有参构造器**

```java
public ArrayList(int initialCapacity) {
    if (initialCapacity > 0) {
        this.elementData = new Object[initialCapacity];  // 直接创建指定大小的数组
    } else if (initialCapacity == 0) {
        this.elementData = EMPTY_ELEMENTDATA;
    } else {
        throw new IllegalArgumentException("Illegal Capacity: " + initialCapacity);
    }
}
```

之后的 `add` 流程完全一样，只是 `calculateCapacity` 不会再取 10，扩容时直接 1.5 倍。

**课堂演示**：`new ArrayList(8)` 后添加 1~10 → 第 9 个元素时扩容到 12；再添加 11~15 → 第 13 个元素时扩容到 18；再添加 `100`、`200`、`null` 正好 18 个，不扩容。

**Debug 小技巧**：IDEA 默认对集合的 Debug 显示是简化后的，看不到 `elementData` 中的 `null` 位置。需要在 `Settings → Build, Execution, Deployment → Debugger → Data Views → Java` 中取消勾选 “Enable alternative view for Collections classes”。

示例代码：`list_/ArrayListSource.java`

---

## 五、Vector

### 5.1 基本介绍

1. `Vector` 底层也是一个对象数组：`protected Object[] elementData;`
2. `Vector` 是**线程同步**的，即线程安全，`Vector` 类的操作方法带有 `synchronized`。
3. 在开发中，需要线程同步安全时，考虑使用 `Vector`。

### 5.2 源码分析

```java
// 1. 无参构造器：默认容量 10
public Vector() {
    this(10);
}
// 指定大小：new Vector(8)
public Vector(int initialCapacity) {
    this(initialCapacity, 0);     // capacityIncrement = 0
}

// 2. 添加数据（synchronized）
public synchronized boolean add(E e) {
    modCount++;
    ensureCapacityHelper(elementCount + 1);
    elementData[elementCount++] = e;
    return true;
}

// 3. 确定是否需要扩容：minCapacity - elementData.length > 0
private void ensureCapacityHelper(int minCapacity) {
    if (minCapacity - elementData.length > 0)
        grow(minCapacity);
}

// 4. 扩容：capacityIncrement > 0 时按增量扩容，否则扩容为原来的 2 倍
private void grow(int minCapacity) {
    int oldCapacity = elementData.length;
    int newCapacity = oldCapacity + ((capacityIncrement > 0) ?
                                     capacityIncrement : oldCapacity);
    if (newCapacity - minCapacity < 0)
        newCapacity = minCapacity;
    if (newCapacity - MAX_ARRAY_SIZE > 0)
        newCapacity = hugeCapacity(minCapacity);
    elementData = Arrays.copyOf(elementData, newCapacity);
}
```

**结论**：无参构造默认 10，满后按 **2 倍**扩容；指定大小则每次直接按 2 倍扩容；也可以通过 `Vector(int initialCapacity, int capacityIncrement)` 指定每次的增量。

### 5.3 ArrayList 与 Vector 对比

| | 底层结构 | 版本 | 线程安全（同步）/ 效率 | 扩容倍数 |
| --- | --- | --- | --- | --- |
| `ArrayList` | 可变数组 `Object[]` | JDK 1.2 | 不安全，效率高 | 有参：1.5 倍；无参：第一次 10，之后 1.5 倍 |
| `Vector` | 可变数组 `Object[]` | JDK 1.0 | 安全，效率不高 | 无参：默认 10，满后 2 倍；有参：每次 2 倍 |

示例代码：`list_/Vector_.java`

---

## 六、LinkedList

### 6.1 基本介绍

1. `LinkedList` 底层实现了**双向链表**和**双端队列**的特点。
2. 可以添加任意元素（元素可以重复），包括 `null`。
3. 线程不安全，没有实现同步。

### 6.2 底层结构

1. `LinkedList` 中维护了两个属性 `first` 和 `last`，分别指向**首结点**和**尾结点**。
2. 每个结点（`Node` 对象）里面又维护了 `prev`、`next`、`item` 三个属性：通过 `prev` 指向前一个，通过 `next` 指向后一个，最终实现双向链表。
3. 所以 `LinkedList` 元素的添加和删除，不是通过数组完成的，**只需改变指针指向**，相对来说效率较高。

```java
private static class Node<E> {
    E item;        // 真正存放的数据
    Node<E> next;  // 指向后一个结点
    Node<E> prev;  // 指向前一个结点
}
```

**模拟双向链表**（`LinkedList01.java`）：创建 `jack`、`tom`、`老韩` 三个结点，手动设置 `next`/`pre` 连成链表，用 `first`/`last` 分别从头到尾、从尾到头遍历；再在 `tom` 和 `老韩` 之间插入 `smith`，只需修改 4 个指针：

```java
smith.next = hsp;
smith.pre  = tom;
hsp.pre    = smith;
tom.next   = smith;
```

体会链表增删“不需要移动元素”的优势。

示例代码：`list_/LinkedList01.java`

### 6.3 增删改查源码分析

**添加 `add`**

```java
// 1. new LinkedList()：空构造器，此时 first = null, last = null
public LinkedList() {}

// 2. add 调用 linkLast
public boolean add(E e) {
    linkLast(e);
    return true;
}

// 3. 将新结点加入到双向链表的最后
void linkLast(E e) {
    final Node<E> l = last;
    final Node<E> newNode = new Node<>(l, e, null);  // prev 指向原尾结点
    last = newNode;
    if (l == null)          // 第一次添加：first 和 last 都指向新结点
        first = newNode;
    else
        l.next = newNode;   // 原尾结点的 next 指向新结点
    size++;
    modCount++;
}
```

**删除 `remove()`（默认删除第一个结点）**

```java
public E remove() {
    return removeFirst();
}
public E removeFirst() {
    final Node<E> f = first;
    if (f == null)
        throw new NoSuchElementException();
    return unlinkFirst(f);
}
// 将 f 指向的第一个结点拿掉
private E unlinkFirst(Node<E> f) {
    final E element = f.item;
    final Node<E> next = f.next;
    f.item = null;
    f.next = null;          // help GC
    first = next;           // first 后移
    if (next == null)
        last = null;
    else
        next.prev = null;   // 新的首结点 prev 置空
    size--;
    modCount++;
    return element;
}
```

**其它操作**

```java
linkedList.remove(2);      // 删除指定索引的结点
linkedList.set(1, 999);    // 修改索引 1 的结点
linkedList.get(1);         // 得到双向链表的第二个对象
```

`get(index)` / `set(index)` 需要从头或尾遍历找到结点（源码 `node(index)` 会判断 index 在前半段还是后半段，从近的一端开始找），所以**按索引查改效率较低**。

`LinkedList` 实现了 `List` 接口，三种遍历方式（迭代器、增强 for、普通 for）都可以用。

示例代码：`list_/LinkedListCRUD.java`

### 6.4 ArrayList vs LinkedList vs Vector

| | 底层结构 | 增删效率 | 改查效率 | 线程安全 |
| --- | --- | --- | --- | --- |
| `ArrayList` | 可变数组 | 较低，可能要数组扩容/移动元素 | 较高，按索引直接访问 | 不安全 |
| `LinkedList` | 双向链表 | 较高，通过链表追加/改指针 | 较低，需要遍历 | 不安全 |
| `Vector` | 可变数组 | 较低 | 较高 | 安全（`synchronized`） |

**如何选择**

1. 改查操作多，选择 `ArrayList`；
2. 增删操作多，选择 `LinkedList`；
3. 一般程序中 80%~90% 都是查询，因此大部分情况下会选择 `ArrayList`；
4. 在一个项目中可以根据业务灵活选择，可能一个模块用 `ArrayList`，另一个模块用 `LinkedList`；
5. 需要线程安全时考虑 `Vector`。

---

## 七、Set 接口

### 7.1 特点

1. **无序**（添加和取出的顺序不一致），**没有索引**；
2. **不允许重复**元素，所以最多包含一个 `null`；
3. 取出的顺序虽然不是添加的顺序，但它是**固定**的（多次打印结果一样）；
4. 常用实现类：`HashSet`、`LinkedHashSet`、`TreeSet`。

### 7.2 常用方法与遍历

`Set` 是 `Collection` 的子接口，常用方法和 `Collection` 一样。遍历方式：

1. 迭代器；
2. 增强 for；
3. **不能**使用索引的方式（普通 for + `get(i)`）获取，`Set` 没有 `get(int)` 方法。

示例代码：`set_/SetMethod.java`

---

## 八、HashSet（重点）

### 8.1 基本说明

1. `HashSet` 实现了 `Set` 接口。
2. `HashSet` 实际上是 `HashMap`：
   ```java
   public HashSet() {
       map = new HashMap<>();
   }
   ```
3. 可以存放 `null` 值，但是只能有一个 `null`。
4. `HashSet` 不保证元素是有序的，取决于 hash 后再确定的索引结果。
5. 不能有重复元素/对象。
6. `add` 方法返回 `boolean`，添加成功返回 `true`，否则 `false`；可以 `remove` 指定对象删除。

```java
HashSet set = new HashSet();
set.add("john");             // T
set.add("lucy");             // T
set.add("john");             // F
set.add(new Dog("tom"));     // OK
set.add(new Dog("tom"));     // OK：两个不同对象，Dog 没重写 hashCode/equals
set.add(new String("hsp"));  // OK
set.add(new String("hsp"));  // 加入不了！经典面试题，见下面源码分析
```

示例代码：`set_/HashSet_.java`、`set_/HashSet01.java`

### 8.2 底层结构：数组 + 链表 + 红黑树

`HashSet` 底层是 `HashMap`，`HashMap` 底层是 **数组 + 链表 + 红黑树**（JDK 8）。数组的类型是 `HashMap$Node[]`，有人直接称其为 table（表）；数组某个位置上可以挂一条链表。

```java
// 模拟（HashSetStructure.java）
Node[] table = new Node[16];
Node john = new Node("john", null);
table[2] = john;
Node jack = new Node("jack", null);
john.next = jack;          // 将 jack 结点挂载到 john
Node rose = new Node("Rose", null);
jack.next = rose;          // 将 rose 挂载到 jack
Node lucy = new Node("lucy", null);
table[3] = lucy;           // lucy 放到索引 3
```

这种结构让数据存储高效：先用数组定位，冲突的元素再用链表（或红黑树）组织。

示例代码：`set_/HashSetStructure.java`

### 8.3 添加元素的底层机制（结论先行）

1. `HashSet` 底层是 `HashMap`；
2. 添加一个元素时，先得到 hash 值，再转成索引值；
3. 找到存储数据表 table，看这个索引位置是否已经存放元素：
4. 如果没有，直接加入；
5. 如果有，调用 `equals` 比较，如果相同，就放弃添加；如果不相同，则添加到最后；
6. 在 Java 8 中，如果一条链表的元素个数到达 `TREEIFY_THRESHOLD`（默认 8），并且 table 的大小 ≥ `MIN_TREEIFY_CAPACITY`（默认 64），就会进行**树化**（红黑树），否则仍然采用数组扩容机制。

### 8.4 源码分析：add → put → putVal

```java
// 1. 构造器
public HashSet() {
    map = new HashMap<>();   // HashMap 构造器中 loadFactor = 0.75，table = null
}

// 2. add：value 统一使用一个静态的共享对象 PRESENT 占位
public boolean add(E e) {
    return map.put(e, PRESENT) == null;   // private static final Object PRESENT = new Object();
}

// 3. put：先计算 key 的 hash 值
public V put(K key, V value) {
    return putVal(hash(key), key, value, false, true);
}
static final int hash(Object key) {
    int h;
    return (key == null) ? 0 : (h = key.hashCode()) ^ (h >>> 16);
}
```

**hash 计算**：`hash = key.hashCode() ^ (h >>> 16)`，即让 hashCode 的高 16 位参与运算，减少冲突。它**不等于** `hashCode()`。`null` 的 hash 为 0。索引的计算方式是 `i = (n - 1) & hash`（n 为 table 长度，必须是 2 的幂）。

```java
// 4. putVal（核心）
final V putVal(int hash, K key, V value, boolean onlyIfAbsent, boolean evict) {
    Node<K,V>[] tab; Node<K,V> p; int n, i;   // 辅助变量
    // (1) table 为 null 或长度为 0，第一次扩容到 16
    if ((tab = table) == null || (n = tab.length) == 0)
        n = (tab = resize()).length;
    // (2) 根据 hash 计算该 key 应存放在 table 的哪个索引，取出该位置的结点赋给 p
    //     p 为 null，说明还没有存放元素，直接创建 Node 放进去
    if ((p = tab[i = (n - 1) & hash]) == null)
        tab[i] = newNode(hash, key, value, null);
    else {
        Node<K,V> e; K k;   // 开发技巧：需要辅助变量时再创建
        // (3) 链表第一个元素与要添加的 key：hash 相同，并且满足下面之一：
        //     ① 是同一个对象  ② equals 返回 true
        //     → 认为是相同的 key，不能加入
        if (p.hash == hash &&
            ((k = p.key) == key || (key != null && key.equals(k))))
            e = p;
        // (4) p 是红黑树结点，按红黑树方式添加
        else if (p instanceof TreeNode)
            e = ((TreeNode<K,V>)p).putTreeVal(this, tab, hash, key, value);
        // (5) 是链表，循环逐个比较
        else {
            for (int binCount = 0; ; ++binCount) {
                // 比较完都不相同 → 加到链表最后
                if ((e = p.next) == null) {
                    p.next = newNode(hash, key, value, null);
                    // 添加后立即判断链表是否已达到 8 个结点 → treeifyBin 尝试树化
                    if (binCount >= TREEIFY_THRESHOLD - 1) // -1 for 1st
                        treeifyBin(tab, hash);
                    break;
                }
                // 比较过程中发现相同 → 直接 break
                if (e.hash == hash &&
                    ((k = e.key) == key || (key != null && key.equals(k))))
                    break;
                p = e;
            }
        }
        // (6) e != null 表示 key 已存在：替换 value，返回旧 value（add 因此返回 false）
        if (e != null) {
            V oldValue = e.value;
            if (!onlyIfAbsent || oldValue == null)
                e.value = value;
            afterNodeAccess(e);
            return oldValue;
        }
    }
    ++modCount;
    // (7) 每加入一个结点 Node，size 就 ++；超过临界值就扩容
    if (++size > threshold)
        resize();
    afterNodeInsertion(evict);   // 留给子类 LinkedHashMap 实现，HashMap 中是空方法
    return null;                 // 返回 null 表示添加成功
}
```

**树化判断 `treeifyBin`**

```java
final void treeifyBin(Node<K,V>[] tab, int hash) {
    int n, index; Node<K,V> e;
    // table 为 null 或长度 < 64：暂不树化，而是先扩容
    if (tab == null || (n = tab.length) < MIN_TREEIFY_CAPACITY)
        resize();
    else ... // 否则才真正转成红黑树
}
```

**面试题解答**：`set.add(new String("hsp"))` 两次只成功一次，因为 `String` 重写了 `hashCode()` 和 `equals()`：两个内容相同的字符串 hash 相同、`equals` 为 `true`，在 `putVal` 第 (3) 步被判定为同一个 key。而 `Dog` 没有重写，用的是 `Object` 的 `hashCode`（通常不同）和 `equals`（比较地址），所以都能加入。

示例代码：`set_/HashSetSource.java`

### 8.5 扩容与树化机制

1. `HashSet` 底层是 `HashMap`，**第一次添加时，table 数组扩容到 16**，临界值 `threshold = 16 × 加载因子 loadFactor(0.75) = 12`；
2. 如果 table 中元素个数**超过**临界值 12，就扩容到 `16 × 2 = 32`，新的临界值是 `32 × 0.75 = 24`，依此类推；
3. 扩容序列：`0 → 16(12) → 32(24) → 64(48) → 128(96) → …`
4. 在 Java 8 中，如果一条链表的元素个数到达 `TREEIFY_THRESHOLD`（默认 8），并且 table 大小 ≥ `MIN_TREEIFY_CAPACITY`（默认 64），就会树化（红黑树），否则仍采用数组扩容机制。

**细节 1：size 统计的是所有结点数**

“超过临界值”判断的是 `size`，**每加入一个 Node 就 `size++`**，不论它是放在 table 的空位上，还是挂在某条链表后面。

```java
for (int i = 1; i <= 7; i++) hashSet.add(new A(i));  // A 的 hashCode 都是 100，挂在同一条链表
for (int i = 1; i <= 7; i++) hashSet.add(new B(i));  // B 的 hashCode 都是 200，挂在另一条链表
// 虽然 table 只用了 2 个位置，但加到第 13 个元素时 size = 13 > 12，table 扩容到 32
```

**细节 2：链表达到 8 个但 table < 64 时先扩容**

所有元素 hashCode 相同时（都挂在同一条链表上）：链表已有 8 个结点、再添加第 9 个时调用 `treeifyBin`，此时 table 长度 16 < 64，于是扩容到 32；再加一个，扩容到 64；再加一个，table 已经 ≥ 64，这条链表才真正转成红黑树（结点类型变为 `TreeNode`）。

示例代码：`set_/HashSetIncrement.java`

### 8.6 面试题：重写 equals 和 hashCode 实现去重

**需求**：定义 `Employee`（`name`、`age`），当 `name` 和 `age` 相同时认为是同一个员工，不能重复加入 `HashSet`。

**思路**：`HashSet` 判断重复靠 `hashCode()`（决定索引）+ `equals()`（决定是否相同），所以两个方法都要重写，且都基于 `name` 和 `age`（IDEA `Alt + Insert` 可自动生成）：

```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    Employee employee = (Employee) o;
    return age == employee.age && Objects.equals(name, employee.name);
}
@Override
public int hashCode() {
    return Objects.hash(name, age);   // name 和 age 相同则 hash 值相同
}
```

```java
hashSet.add(new Employee("milan", 18));  // ok
hashSet.add(new Employee("smith", 28));  // ok
hashSet.add(new Employee("milan", 18));  // 加入失败，最终 2 个
```

**为什么两个都要重写？**

- 只重写 `equals`：两个“相同”对象 hashCode 不同，很可能落在不同索引，根本不会进行 `equals` 比较，仍然重复加入。
- 只重写 `hashCode`：落在同一索引，但 `equals` 仍比较地址，返回 `false`，依然会挂到链表后面加入。

示例代码：`set_/HashSetExercise.java`

---

## 九、LinkedHashSet

### 9.1 基本说明

1. `LinkedHashSet` 是 `HashSet` 的子类；
2. `LinkedHashSet` 底层是一个 `LinkedHashMap`（`HashMap` 的子类），底层维护了一个 **数组 + 双向链表**；
3. `LinkedHashSet` 根据元素的 hashCode 值来决定元素的存储位置，同时使用链表维护元素的次序，这使得元素看起来是以**插入顺序**保存的；
4. `LinkedHashSet` 不允许添加重复元素。

### 9.2 底层机制

1. `LinkedHashSet` 加入顺序和取出顺序一致；
2. 底层维护的是一个 `LinkedHashMap`；
3. 底层结构是 **数组 table + 双向链表**；
4. 第一次添加时，直接将数组 table 扩容到 16，存放的结点类型是 `LinkedHashMap$Entry`；
5. 数组类型是 `HashMap$Node[]`，存放的元素是 `LinkedHashMap$Entry` 类型（多态：子类对象放入父类数组）。

```java
// LinkedHashMap 的静态内部类，继承关系在内部类中完成
static class Entry<K,V> extends HashMap.Node<K,V> {
    Entry<K,V> before, after;   // 维护双向链表
    Entry(int hash, K key, V value, Node<K,V> next) {
        super(hash, key, value, next);
    }
}
```

6. `LinkedHashMap` 中有 `head` 和 `tail` 分别指向双向链表的头和尾；每个结点有 `before` 和 `after` 属性。添加一个元素时，先求 hash 值、再求索引，确定在 table 中的位置，然后将元素加入双向链表（如果已存在则不添加，原则同 `HashSet`）：
   ```
   tail.after = newElement;
   newElement.before = tail;
   tail = newElement;
   ```
7. 因此遍历 `LinkedHashSet` 也能确保插入顺序和遍历顺序一致。

示例代码：`set_/LinkedHashSetSource.java`

### 9.3 练习

`Car`（`name`、`price`），如果 `name` 和 `price` 一样则认为是相同元素，不能添加到 `LinkedHashSet`。做法与 `HashSet` 相同：重写 `equals` 和 `hashCode`（`price` 是 `double`，`equals` 中用 `Double.compare(car.price, price) == 0` 比较）。输出顺序与添加顺序一致。

示例代码：`set_/LinkedHashSetExercise.java`

---

## 十、TreeSet

### 10.1 特点与 Comparator 排序

1. `TreeSet` 底层是 `TreeMap`，元素放在 `TreeMap` 的 key 上（value 是 `PRESENT`）。
2. 使用**无参构造器**时，按元素的自然顺序排序（元素需实现 `Comparable`，如 `String` 按字典序）。老师注释中说“仍然是无序的”，指的是并非按添加顺序。
3. 使用 `TreeSet` 提供的构造器，可以传入一个比较器（`Comparator` 匿名内部类）并指定排序规则。

```java
TreeSet treeSet = new TreeSet(new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        // return ((String) o2).compareTo((String) o1);   // 按字符串从大到小
        return ((String) o1).length() - ((String) o2).length();  // 按长度从小到大
    }
});
treeSet.add("jack");
treeSet.add("tom");   // 长度 3
treeSet.add("sp");
treeSet.add("a");
treeSet.add("abc");   // 长度也是 3，compare 返回 0，加不进去！
System.out.println(treeSet);  // [a, sp, tom, jack]
```

### 10.2 源码分析

```java
// 1. 构造器把传入的比较器对象赋给底层 TreeMap 的属性 comparator
public TreeMap(Comparator<? super K> comparator) {
    this.comparator = comparator;
}

// 2. 调用 treeSet.add("tom")，底层执行到 TreeMap.put：
if (cpr != null) {          // cpr 就是我们传入的匿名内部类对象
    do {
        parent = t;
        cmp = cpr.compare(key, t.key);   // 动态绑定到匿名内部类的 compare
        if (cmp < 0)
            t = t.left;
        else if (cmp > 0)
            t = t.right;
        else                             // 相等（返回 0），这个 key 就不加入
            return t.setValue(value);
    } while (t != null);
}
```

**关键结论**：`TreeSet` / `TreeMap` 判断“重复”的依据是 **`compare`（或 `compareTo`）返回 0**，而不是 `equals`/`hashCode`。

示例代码：`set_/TreeSet_.java`

---

## 十一、Map 接口

### 11.1 Map 接口实现类的特点（JDK 8）

1. `Map` 与 `Collection` 并列存在，用于保存具有映射关系的数据：Key-Value（双列元素）；
2. `Map` 中的 key 和 value 可以是任何引用类型的数据，会封装到 `HashMap$Node` 对象中；
3. `Map` 中的 **key 不允许重复**，原因和 `HashSet` 一样（前面分析过源码）；
4. `Map` 中的 **value 可以重复**；
5. `Map` 的 key 可以为 `null`，value 也可以为 `null`；注意 key 为 `null` **只能有一个**，value 为 `null` 可以有多个；
6. 常用 `String` 类作为 `Map` 的 key；
7. key 和 value 之间存在单向一对一关系，即通过指定的 key 总能找到对应的 value；
8. 当 put 相同的 key 时，**等价于替换 value**（key 不变）。

```java
Map map = new HashMap();
map.put("no1", "韩顺平");
map.put("no2", "张无忌");
map.put("no1", "张三丰");    // 相同的 key → 替换 value
map.put("no3", "张三丰");    // value 可以重复
map.put(null, null);
map.put(null, "abc");        // 等价替换
map.put("no4", null);
map.put("no5", null);        // value 为 null 可以多个
map.put(1, "赵敏");
map.put(new Object(), "金毛狮王");
map.get("no2");              // 张无忌
```

示例代码：`map_/Map_.java`

### 11.2 Node、Entry、EntrySet 的关系（难点）

1. k-v 最终存放在 `HashMap$Node node = newNode(hash, key, value, null)` 中；
2. 为了方便程序员遍历，还会创建 `EntrySet` 集合，该集合存放的元素类型是 `Entry`，一个 `Entry` 对象就有 k、v：`transient Set<Map.Entry<K,V>> entrySet;`
3. `entrySet` 中定义的类型是 `Map.Entry`，但实际上存放的还是 `HashMap$Node`，因为 `static class Node<K,V> implements Map.Entry<K,V>`；
4. 当把 `HashMap$Node` 对象“存放”到 `entrySet` 中，就方便我们遍历，因为 `Map.Entry` 提供了重要方法 `K getKey()` 和 `V getValue()`。

> 注意：`EntrySet` 并不是把 Node 再复制一份，它只是一个“视图”，遍历时通过迭代器直接访问 table 中的 Node。

```java
Set set = map.entrySet();
System.out.println(set.getClass());     // class java.util.HashMap$EntrySet
for (Object obj : set) {
    // obj.getClass() 是 HashMap$Node
    Map.Entry entry = (Map.Entry) obj;  // 向下转型为 Map.Entry
    System.out.println(entry.getKey() + "-" + entry.getValue());
}
map.keySet().getClass();   // class java.util.HashMap$KeySet
map.values().getClass();   // class java.util.HashMap$Values
```

示例代码：`map_/MapSource_.java`

### 11.3 Map 常用方法

| 方法 | 作用 |
| --- | --- |
| `put(k, v)` | 添加；key 已存在则替换 value |
| `remove(k)` | 根据键删除映射关系 |
| `get(k)` | 根据键获取值 |
| `size()` | 获取 k-v 个数 |
| `isEmpty()` | 判断个数是否为 0 |
| `clear()` | 清除所有 k-v |
| `containsKey(k)` | 查找键是否存在 |
| `keySet()` | 获取所有的键（`Set`） |
| `values()` | 获取所有的值（`Collection`） |
| `entrySet()` | 获取所有关系 k-v（`Set<Map.Entry>`） |

示例代码：`map_/MapMethod.java`

### 11.4 Map 的六种遍历方式

```java
// 第一组：先取出所有的 key，再通过 key 取出 value
Set keyset = map.keySet();
for (Object key : keyset) {                       // (1) 增强 for
    System.out.println(key + "-" + map.get(key));
}
Iterator iterator = keyset.iterator();            // (2) 迭代器
while (iterator.hasNext()) {
    Object key = iterator.next();
    System.out.println(key + "-" + map.get(key));
}

// 第二组：把所有的 values 取出（只能拿到 value）
Collection values = map.values();
for (Object value : values) { }                   // (3) 增强 for
Iterator iterator2 = values.iterator();           // (4) 迭代器
while (iterator2.hasNext()) { Object value = iterator2.next(); }

// 第三组：通过 EntrySet 获取 k-v
Set entrySet = map.entrySet();
for (Object entry : entrySet) {                   // (5) 增强 for
    Map.Entry m = (Map.Entry) entry;
    System.out.println(m.getKey() + "-" + m.getValue());
}
Iterator iterator3 = entrySet.iterator();         // (6) 迭代器
while (iterator3.hasNext()) {
    Object entry = iterator3.next();              // 运行类型 HashMap$Node，实现了 Map.Entry
    Map.Entry m = (Map.Entry) entry;
    System.out.println(m.getKey() + "-" + m.getValue());
}
```

| 方式 | 取得内容 | 说明 |
| --- | --- | --- |
| `keySet` + 增强 for / 迭代器 | key（再 `get` 取 value） | 每次 `get` 都要再查一次 |
| `values` + 增强 for / 迭代器 | 只有 value | 不能拿到 key |
| `entrySet` + 增强 for / 迭代器 | 同时拿到 key 和 value | 需要同时用 k 和 v 时效率最好 |

示例代码：`map_/MapFor.java`

### 11.5 练习：遍历工资大于 18000 的员工

用 `HashMap` 添加 3 个员工对象，键为员工 id、值为员工对象，遍历显示工资 > 18000 的员工（至少两种方式）：

- 方式 1：`keySet()` + 增强 for，`(Emp) hashMap.get(key)` 后判断工资；
- 方式 2：`entrySet()` + 迭代器，`(Map.Entry) iterator.next()` 后 `(Emp) entry.getValue()` 判断工资。

示例代码：`map_/MapExercise.java`

---

## 十二、HashMap

### 12.1 小结

1. `Map` 接口的常用实现类：`HashMap`、`Hashtable` 和 `Properties`；
2. `HashMap` 是 `Map` 接口使用频率最高的实现类；
3. `HashMap` 是以 key-val 对的方式来存储数据（`HashMap$Node` 类型）；
4. key 不能重复，但是值可以重复；允许使用 `null` 键和 `null` 值；
5. 如果添加相同的 key，则会覆盖原来的 key-val，等同于修改（**key 不会替换，value 会替换**）；
6. 与 `HashSet` 一样，不保证映射的顺序，因为底层是以 hash 表的方式来存储的（JDK 8 的 `HashMap` 底层：数组 + 链表 + 红黑树）；
7. `HashMap` 没有实现同步，因此是**线程不安全**的，方法没有做同步互斥操作，没有 `synchronized`。

### 12.2 底层机制及源码剖析

（`HashSet` 的源码就是 `HashMap` 的源码，这里从 `HashMap` 视角再梳理一遍。）

1. `HashMap` 底层维护了 `Node` 类型的数组 `table`，默认为 `null`；
2. 创建对象时，将加载因子 `loadFactor` 初始化为 0.75；
3. 添加 key-val 时，通过 key 的哈希值得到在 table 的索引，然后判断该索引处是否有元素：
   - 没有元素：直接添加；
   - 有元素：继续判断该元素的 key 和准备加入的 key 是否相等（hash 相同且 `==` 或 `equals`），相等则直接**替换 val**；不相等需要判断是树结构还是链表结构，做出相应处理。如果添加时发现容量不够，则需要扩容；
4. 第 1 次添加，需要扩容 table 容量为 16，临界值 `threshold` 为 12（16 × 0.75）；
5. 以后再扩容，table 容量变为原来的 2 倍（32），临界值为原来的 2 倍（24），依次类推；
6. 在 Java 8 中，如果一条链表的元素个数超过 `TREEIFY_THRESHOLD`（默认 8），并且 table 大小 ≥ `MIN_TREEIFY_CAPACITY`（默认 64），就会进行树化（红黑树）。

```java
HashMap map = new HashMap();
map.put("java", 10);   // ok
map.put("php", 10);    // ok
map.put("java", 20);   // 替换 value
System.out.println("map=" + map);  // 只有 2 个 k-v，java 对应的 value 是 20
```

`putVal` 中替换 value 的关键代码：

```java
if (e != null) {                 // existing mapping for key
    V oldValue = e.value;
    if (!onlyIfAbsent || oldValue == null)
        e.value = value;         // 替换 key 对应的 value
    afterNodeAccess(e);
    return oldValue;
}
```

**课后任务**：自己设计代码验证 table 扩容：`0 → 16(12) → 32(24) → 64(48) → 128(96)`。例如循环 `put(i, "hello")` 12 次后再 `put` 第 13 个，Debug 观察 table 长度从 16 变为 32。

**补充**：红黑树中的结点数量在扩容拆分时减少到 6（`UNTREEIFY_THRESHOLD`）及以下会退化回链表。

示例代码：`map_/HashMapSource1.java`、`map_/HashMapSource2.java`

---

## 十三、Hashtable

### 13.1 基本介绍

1. 存放的元素是键值对：即 K-V；
2. `Hashtable` 的**键和值都不能为 `null`**，否则会抛出 `NullPointerException`；
3. `Hashtable` 使用方法基本上和 `HashMap` 一样；
4. `Hashtable` 是**线程安全**的（`synchronized`），`HashMap` 是线程不安全的。

```java
Hashtable table = new Hashtable();
table.put("john", 100);       // ok
// table.put(null, 100);      // NullPointerException
// table.put("john", null);   // NullPointerException
table.put("lic", 100);
table.put("lic", 88);         // 替换
```

### 13.2 底层机制

1. 底层有数组 `Hashtable$Entry[]`，**初始化大小为 11**；
2. 临界值 `threshold = 8`（11 × 0.75）；
3. 执行 `addEntry(hash, key, value, index)` 将 K-V 封装到 `Entry` 中添加；
4. 当 `if (count >= threshold)` 满足时，进行扩容（`rehash`）；
5. 扩容大小：`int newCapacity = (oldCapacity << 1) + 1;`，即**原容量 × 2 + 1**（11 → 23 → 47 …）。

### 13.3 HashMap vs Hashtable

| | 版本 | 线程安全（同步） | 效率 | 允许 null 键 / null 值 | 初始容量 | 扩容 |
| --- | --- | --- | --- | --- | --- | --- |
| `HashMap` | 1.2 | 不安全 | 高 | 可以 | 16（第一次 put 时） | 2 倍 |
| `Hashtable` | 1.0 | 安全 | 较低 | 不可以 | 11 | 2 倍 + 1 |

示例代码：`map_/HashTableExercise.java`

---

## 十四、Properties

1. `Properties` 类**继承自 `Hashtable`** 并实现了 `Map` 接口，也是使用键值对的形式保存数据；
2. 使用特点和 `Hashtable` 类似，key 和 value 都**不能为 `null`**；
3. `Properties` 还可以用于从 `xxx.properties` 文件中加载数据到 `Properties` 类对象，并进行读取和修改（配置文件，在 IO 流章节详细讲）。

```java
Properties properties = new Properties();
// properties.put(null, "abc");   // NullPointerException
// properties.put("abc", null);   // NullPointerException
properties.put("john", 100);
properties.put("lic", 100);
properties.put("lic", 88);        // 相同 key，value 被替换
properties.get("lic");            // 88
properties.remove("lic");         // 删除
properties.put("john", "约翰");    // 修改
```

示例代码：`map_/Properties_.java`

---

## 十五、TreeMap

1. 使用默认构造器创建 `TreeMap` 时，按 key 的自然顺序排序（key 需实现 `Comparable`）；
2. 可以传入 `Comparator` 指定排序规则；
3. `TreeSet` 底层就是 `TreeMap`，两者排序、去重机制相同。

```java
TreeMap treeMap = new TreeMap(new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        // return ((String) o2).compareTo((String) o1);       // 按 key 从大到小
        return ((String) o2).length() - ((String) o1).length(); // 按 key 长度从大到小
    }
});
treeMap.put("jack", "杰克");
treeMap.put("tom", "汤姆");
treeMap.put("kristina", "克瑞斯提诺");
treeMap.put("smith", "斯密斯");
treeMap.put("hsp", "韩顺平");   // 长度与 "tom" 相同，key 加入不了
System.out.println(treeMap);
// {kristina=克瑞斯提诺, smith=斯密斯, jack=杰克, tom=韩顺平}
```

**易错点**：`"hsp"` 这个 key 没有加入，但源码中 `return t.setValue(value);` 会把已有 key `"tom"` 的 **value 替换成 `"韩顺平"`**。

**源码分析**

```java
// 1. 构造器：把传入的 Comparator 赋给 TreeMap 的 comparator 属性
public TreeMap(Comparator<? super K> comparator) {
    this.comparator = comparator;
}
// 2.1 第一次添加：把 k-v 封装到 Entry 对象，放入 root
Entry<K,V> t = root;
if (t == null) {
    compare(key, key);   // 类型（和可能的 null）检查
    root = new Entry<>(key, value, null);
    size = 1;
    modCount++;
    return null;
}
// 2.2 以后添加：遍历所有 key，给当前 key 找到适当位置
Comparator<? super K> cpr = comparator;
if (cpr != null) {
    do {
        parent = t;
        cmp = cpr.compare(key, t.key);   // 动态绑定到匿名内部类的 compare
        if (cmp < 0)
            t = t.left;
        else if (cmp > 0)
            t = t.right;
        else                             // 相等就不添加，只替换 value
            return t.setValue(value);
    } while (t != null);
}
```

**补充**：第一次添加时的 `compare(key, key)` 会做类型检查，所以使用自然排序时 key 必须实现 `Comparable`（否则 `ClassCastException`），且 key 不能为 `null`（`NullPointerException`）。

示例代码：`map_/TreeMap_.java`

---

## 十六、Collections 工具类

`Collections` 是一个操作 `Set`、`List` 和 `Map` 等集合的工具类，提供了一系列**静态方法**对集合元素进行排序、查询和修改等操作。

### 16.1 排序操作（均为 static 方法）

| 方法 | 作用 |
| --- | --- |
| `reverse(List)` | 反转 `List` 中元素的顺序 |
| `shuffle(List)` | 对 `List` 元素进行随机排序（打乱） |
| `sort(List)` | 根据元素的自然顺序按升序排序 |
| `sort(List, Comparator)` | 根据 `Comparator` 产生的顺序排序 |
| `swap(List, int i, int j)` | 交换 i 处和 j 处的元素 |

### 16.2 查找、替换

| 方法 | 作用 |
| --- | --- |
| `Object max(Collection)` | 根据自然顺序返回最大元素 |
| `Object max(Collection, Comparator)` | 根据 `Comparator` 返回最大元素 |
| `Object min(Collection)` / `min(Collection, Comparator)` | 参考 `max` |
| `int frequency(Collection, Object)` | 返回指定元素出现的次数 |
| `void copy(List dest, List src)` | 将 src 中的内容复制到 dest 中 |
| `boolean replaceAll(List list, Object oldVal, Object newVal)` | 用新值替换 `List` 中所有旧值 |

```java
// 按字符串长度从大到小排序
Collections.sort(list, new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        return ((String) o2).length() - ((String) o1).length();
    }
});
// 返回长度最大的元素
Object maxObject = Collections.max(list, new Comparator() {
    @Override
    public int compare(Object o1, Object o2) {
        return ((String) o1).length() - ((String) o2).length();
    }
});
Collections.frequency(list, "tom");        // tom 出现的次数
Collections.replaceAll(list, "tom", "汤姆");
```

**易错点：`copy` 的 dest 大小**

`Collections.copy(dest, src)` 要求 `dest.size() >= src.size()`，否则抛出 `IndexOutOfBoundsException: Source does not fit in dest`。注意是 `size`（元素个数）而不是容量，所以要先给 dest 填充元素：

```java
ArrayList dest = new ArrayList();
for (int i = 0; i < list.size(); i++) {
    dest.add("");                 // 先占位，让 dest.size() == list.size()
}
Collections.copy(dest, list);
```

示例代码：`collections_/Collections_.java`

---

## 十七、开发中如何选择集合实现类

在开发中，选择什么集合实现类，主要取决于**业务操作特点**，然后根据集合实现类特性进行选择：

1. 先判断存储的类型（一组对象 [单列] 或一组键值对 [双列]）；
2. 一组对象 [单列]：`Collection` 接口
   - 允许重复：`List`
     - 增删多：`LinkedList`（底层维护了一个双向链表）
     - 改查多：`ArrayList`（底层维护 `Object` 类型的可变数组）
   - 不允许重复：`Set`
     - 无序：`HashSet`（底层是 `HashMap`，维护了一个哈希表，即 数组 + 链表 + 红黑树）
     - 排序：`TreeSet`
     - 插入和取出顺序一致：`LinkedHashSet`（维护 数组 + 双向链表）
3. 一组键值对 [双列]：`Map`
   - 键无序：`HashMap`（底层是哈希表，JDK 7：数组 + 链表；JDK 8：数组 + 链表 + 红黑树）
   - 键排序：`TreeMap`
   - 键插入和取出顺序一致：`LinkedHashMap`
   - 读取文件：`Properties`

---

## 十八、本章作业

### 作业 1：新闻标题处理

- **要求**：
  1. 封装 `News` 类，包含标题和内容属性，提供 get/set，重写 `toString` 只打印标题；
  2. 只提供一个带参构造器，实例化时只初始化标题；实例化两个新闻对象；
  3. 将新闻对象添加到 `ArrayList`，并**倒序遍历**；
  4. 遍历时对标题处理：超过 15 字只保留前 15 个，后面加 `"..."`；
  5. 打印处理后的标题。
- **思路**：倒序用普通 for：`for (int i = size - 1; i >= 0; i--)`，`(News) arrayList.get(i)`；单独写 `processTitle(String title)`：`null` 返回 `""`，长度 > 15 返回 `title.substring(0, 15) + "..."`。

示例代码：`homework/Homework01.java`

### 作业 2：ArrayList 操作 Car

- **要求**：用 `ArrayList` 完成对 `Car {name, price}` 的 `add`、`remove`、`contains`、`size`、`isEmpty`、`clear`、`addAll`、`containsAll`、`removeAll` 操作，并用增强 for 和迭代器遍历（重写 `toString`）。
- **细节**：`arrayList.addAll(arrayList)` 把自己加进自己，元素翻倍；`arrayList.removeAll(arrayList)` 相当于清空。

示例代码：`homework/Homework02.java`

### 作业 3：员工工资 HashMap

- **要求**：
  1. 用 `HashMap` 存员工姓名（`String`）和工资（`int`）：jack 650、tom 1200、smith 2900；
  2. 将 jack 的工资改为 2600；
  3. 所有员工工资加薪 100；
  4. 遍历所有员工；
  5. 遍历所有工资。
- **思路**：修改用 `m.put("jack", 2600)`（相同 key 替换）；加薪遍历 `keySet()`，`m.put(key, (Integer) m.get(key) + 100)`；遍历员工用 `entrySet()` + 迭代器；遍历工资用 `values()`。

示例代码：`homework/Homework03.java`

### 作业 4：HashSet 和 TreeSet 如何去重（简答）

```java
TreeSet treeSet = new TreeSet();
treeSet.add("hsp");
treeSet.add("tom");
treeSet.add("king");
treeSet.add("hsp");          // 加入不了
System.out.println(treeSet); // [hsp, king, tom]
```

- **HashSet 去重**：`hashCode()` + `equals()`。底层先通过 hash 值得到索引，如果该位置没有数据就直接存放；如果有数据，就遍历比较 `equals`，相同则不加入，不同则加入。
- **TreeSet 去重**：如果传入了 `Comparator` 匿名对象，就用实现的 `compare` 去重，方法返回 0 就认为是相同元素，不添加；如果没有传入 `Comparator`，则以添加对象实现的 `Comparable` 接口的 `compareTo` 去重（`String` 实现了 `Comparable`）。

示例代码：`homework/Homework04.java`

### 作业 5：TreeSet 添加未实现 Comparable 的对象

```java
TreeSet treeSet = new TreeSet();
treeSet.add(new Person());   // Person 没有实现 Comparable → ClassCastException
```

- **分析**：`TreeSet()` 构造器没有传入 `Comparator`，所以在底层会执行 `Comparable<? super K> k = (Comparable<? super K>) key;`，即把 `Person` 转成 `Comparable` 类型，`Person` 没有实现该接口，抛出 `ClassCastException`。
- 如果让 `Person implements Comparable` 且 `compareTo` 恒返回 0，则不会报错，但之后所有 `Person` 都被视为相同元素，只能加入 1 个。

示例代码：`homework/Homework05.java`（代码已全部注释）

### 作业 6：经典面试题（修改属性后 remove）

```java
HashSet set = new HashSet();
Person p1 = new Person(1001, "AA");
Person p2 = new Person(1002, "BB");
set.add(p1);
set.add(p2);
p1.name = "CC";
set.remove(p1);
System.out.println(set);           // 2 个
set.add(new Person(1001, "CC"));
System.out.println(set);           // 3 个
set.add(new Person(1001, "AA"));
System.out.println(set);           // 4 个
```

（`Person` 按 `id` 和 `name` 重写了 `equals` 和 `hashCode`。）

**分析**：

1. `p1` 加入时按 `(1001, "AA")` 计算 hash，存放在索引位置 X；
2. `p1.name = "CC"` 后，`p1` 仍放在位置 X（不会重新计算存放位置）；
3. `set.remove(p1)` 按 `(1001, "CC")` 重新计算 hash，得到位置 Y，Y 处没有元素，**删除失败**，仍是 2 个；
4. `add(new Person(1001, "CC"))` 计算出位置 Y，Y 处为空，**加入成功**，3 个；
5. `add(new Person(1001, "AA"))` 计算出位置 X，X 处有 `p1`，hash 相同但 `equals` 比较时 `p1.name` 已是 `"CC"`，不相等，于是挂到链表后面，**加入成功**，4 个。

**启示**：参与 `hashCode` 计算的属性，在对象放入 `HashSet`/作为 `HashMap` 的 key 后不应再修改。

示例代码：`homework/Homework06.java`

---

## 本章重点回顾

- [ ] 集合体系图：`Collection`（`List`、`Set`）单列，`Map` 双列；各实现类的底层结构。
- [ ] `Collection` 常用方法；迭代器 `hasNext()`/`next()` 原理，遍历完要重置迭代器；增强 for 底层就是迭代器。
- [ ] `List` 有序、可重复、支持索引；常用方法；三种遍历方式。
- [ ] `ArrayList`：`transient Object[] elementData`；无参构造为空数组，第一次 add 扩容到 10，之后 1.5 倍；有参构造按指定容量，之后 1.5 倍；`grow` 流程与 `Arrays.copyOf`。
- [ ] `Vector`：默认 10，2 倍扩容，`synchronized` 线程安全。
- [ ] `LinkedList`：双向链表，`first`/`last`，`Node(item, next, prev)`；`linkLast`、`unlinkFirst` 源码；增删快、改查慢。
- [ ] `ArrayList` / `LinkedList` / `Vector` 对比与选择。
- [ ] `Set` 无序、不重复、无索引，不能用普通 for 遍历。
- [ ] `HashSet` 底层 `HashMap`，`add` 调用 `map.put(e, PRESENT)`；`hash = h ^ (h >>> 16)`，索引 `(n - 1) & hash`。
- [ ] `putVal` 流程：table 为空先 `resize` 到 16 → 位置为空直接放 → 首结点相同则替换 → 红黑树 `putTreeVal` → 链表逐个比较，尾部追加，满 8 个调用 `treeifyBin`。
- [ ] 扩容：16 × 0.75 = 12，`size` 超过临界值扩容 2 倍；size 统计所有结点；链表 ≥ 8 且 table ≥ 64 才树化，否则先扩容。
- [ ] 自定义类去重必须同时重写 `equals` 和 `hashCode`。
- [ ] `LinkedHashSet`：底层 `LinkedHashMap`，数组 + 双向链表，`LinkedHashMap$Entry`（`before`/`after`）维护插入顺序。
- [ ] `TreeSet` / `TreeMap`：通过 `Comparator` 或 `Comparable` 排序，`compare` 返回 0 视为重复（`TreeMap` 会替换 value）。
- [ ] `Map` 特点：key 不重复（相同 key 替换 value）、value 可重复、`null` 键只能一个。
- [ ] `HashMap$Node` 实现 `Map.Entry`；`entrySet` 中存放的实际是 `Node`；六种遍历方式（keySet、values、entrySet × 增强 for / 迭代器）。
- [ ] `Hashtable`：初始 11、临界值 8、扩容 `× 2 + 1`、线程安全、键值都不能为 `null`；`Properties` 继承 `Hashtable`，用于配置文件。
- [ ] `Collections` 工具类常用方法，`copy` 时 dest 的 size 要足够。
- [ ] 开发中如何选择集合实现类。
