# 第 14 章 集合

本章系统讲解 Java 集合框架，包括单列集合 `Collection`（`List`、`Set`）和双列集合 `Map`，并深入分析常用实现类的底层源码。

## 主要内容

| 包 | 知识点 |
| --- | --- |
| `collection_` | 集合框架体系；`Collection` 常用方法；遍历方式：`Iterator` 迭代器、增强 `for` |
| `list_` | `List` 有序可重复、支持索引；常用方法与三种遍历；**`ArrayList` 源码**（`elementData`、默认容量 10、1.5 倍扩容）；**`Vector`**（线程安全、2 倍扩容）；**`LinkedList`**（双向链表、增删改查） |
| `set_` | `Set` 无序不可重复；**`HashSet` 源码**（底层 `HashMap`、数组 + 链表 + 红黑树、0.75 加载因子扩容、链表长度 ≥ 8 且表长 ≥ 64 时树化）；`LinkedHashSet`（双向链表维护插入顺序）；`TreeSet`（可传入 `Comparator` 排序） |
| `map_` | `Map` 的 key-value 特点；`Map` 常用方法与六种遍历方式（`keySet`、`values`、`entrySet`）；`HashMap` 源码；`Hashtable`；`Properties`；`TreeMap` |
| `collections_` | `Collections` 工具类：`reverse`、`shuffle`、`sort`、`swap`、`max`/`min`、`frequency`、`copy`、`replaceAll` |

根目录下的 `Collection.uml`、`Map.uml` 为集合体系类图。

## 课后作业（`homework`）

新闻标题处理与倒序遍历、`ArrayList` 常用方法、员工工资 `HashMap` 加薪与遍历、`TreeSet` / `HashSet` 去重原理分析等。

## 如何选择集合

- 存单个对象：
  - 允许重复：增删多用 `LinkedList`，改查多用 `ArrayList`。
  - 不允许重复：无序用 `HashSet`，排序用 `TreeSet`，保持插入顺序用 `LinkedHashSet`。
- 存键值对：无序用 `HashMap`，排序用 `TreeMap`，保持插入顺序用 `LinkedHashMap`，读取配置文件用 `Properties`。
