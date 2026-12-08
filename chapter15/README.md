# 第 15 章 泛型 学习笔记

本章学习泛型（Generic）：为什么需要泛型、泛型的语法和使用细节、自定义泛型类 / 泛型接口 / 泛型方法、泛型的继承性与通配符，最后介绍 JUnit 单元测试，并用泛型 `DAO<T>` 完成作业。

---

## 一、泛型的引出

### 1.1 传统方法的问题

需求：在 `ArrayList` 中添加 3 个 `Dog` 对象，`Dog` 含有 `name` 和 `age`，遍历输出 `name` 和 `age`（要求使用 `getXxx()`）。

```java
ArrayList arrayList = new ArrayList();
arrayList.add(new Dog("旺财", 10));
arrayList.add(new Dog("发财", 1));
arrayList.add(new Dog("小黄", 5));
// 假如程序员不小心添加了一只猫
arrayList.add(new Cat("招财猫", 8));   // 编译通过！

for (Object o : arrayList) {
    Dog dog = (Dog) o;                 // 向下转型 Object -> Dog，遇到 Cat 时抛 ClassCastException
    System.out.println(dog.getName() + "-" + dog.getAge());
}
```

**传统方法的问题**

1. **不能对加入到集合中的数据类型进行约束**（不安全），加入 `Cat` 编译器也发现不了，运行时才抛 `ClassCastException`；
2. 遍历的时候，需要进行**类型转换**，如果集合中的数据量较大，对效率有影响。

示例代码：`generic/Generic01.java`

### 1.2 使用泛型改进

```java
ArrayList<Dog> arrayList = new ArrayList<Dog>();
arrayList.add(new Dog("旺财", 10));
arrayList.add(new Dog("发财", 1));
arrayList.add(new Dog("小黄", 5));
// arrayList.add(new Cat("招财猫", 8));  // 编译报错！
for (Dog dog : arrayList) {              // 直接取出 Dog 类型，不用转型
    System.out.println(dog.getName() + "-" + dog.getAge());
}
```

**老师解读**

1. `ArrayList<Dog>` 表示存放到 `ArrayList` 集合中的元素是 `Dog` 类型；
2. 如果编译器发现添加的类型不满足要求，就会报错；
3. 遍历的时候，可以直接取出 `Dog` 类型而不是 `Object`；
4. `public class ArrayList<E> {}` 中的 `E` 称为泛型，这里相当于 `Dog -> E`。

### 1.3 泛型的好处

1. **编译时检查添加元素的类型**，提高了安全性；
2. **减少了类型转换的次数**，提高效率：
   - 不使用泛型：`Dog` → 加入时转为 `Object` → 取出时还需要转回 `Dog`；
   - 使用泛型：`Dog` → `Dog` → `Dog`，放入和取出都不需要类型转换；
3. 不再提示编译警告。

示例代码：`generic/improve/Generic02.java`

---

## 二、泛型介绍与语法

### 2.1 概念

1. 泛型又称**参数化类型**，是 JDK 5.0 出现的新特性，解决数据类型的安全性问题；
2. 在类声明或实例化时只要指定好需要的具体类型即可；
3. Java 泛型可以保证：如果程序在编译时没有发出警告，运行时就不会产生 `ClassCastException` 异常，同时代码更加简洁、健壮；
4. 泛型的作用是：可以在类声明时通过一个标识表示类中**某个属性的类型**，或者是**某个方法的返回值类型**，或者是**参数类型**。

```java
class Person<E> {
    E s;                      // E 表示 s 的数据类型，在定义 Person 对象的时候指定
    public Person(E s) {      // E 也可以是参数类型
        this.s = s;
    }
    public E f() {            // 返回类型使用 E
        return s;
    }
    public void show() {
        System.out.println(s.getClass());  // 显示 s 的运行类型
    }
}

Person<String> person = new Person<String>("韩顺平教育");
person.show();   // class java.lang.String
Person<Integer> person2 = new Person<Integer>(100);
person2.show();  // class java.lang.Integer
```

**特别强调**：`E` 具体的数据类型在**定义 `Person` 对象的时候指定**，即在**编译期间**就确定 `E` 是什么类型。可以理解为：`Person<String>` 就相当于把类中所有的 `E` 都替换成了 `String`。

> 补充（类型擦除）：泛型只在编译阶段起作用，编译器完成类型检查并自动插入强制转换；编译后的字节码中泛型信息被擦除（`E` 擦除为 `Object` 或其上限）。所以 `new ArrayList<String>().getClass() == new ArrayList<Integer>().getClass()` 为 `true`。

示例代码：`generic/Generic03.java`

### 2.2 泛型的声明

```java
interface 接口<T> {}
class 类<K, V> {}
```

- 比如：`List`、`ArrayList`；
- 其中 `T`、`K`、`V` 不代表值，而是表示类型；
- 任意字母都可以，常用 `T`（Type 的缩写）、`E`（Element）、`K`（Key）、`V`（Value）。

### 2.3 泛型的实例化

要在类名后面指定类型参数的值（类型）：

```java
List<String> strList = new ArrayList<String>();
Iterator<Customer> iterator = customers.iterator();
```

### 2.4 泛型使用举例：HashSet / HashMap

需求：创建 3 个学生对象，放入 `HashSet` 中使用；放入 `HashMap` 中，要求 key 是 `String name`，value 是学生对象；使用两种方式遍历。

```java
// HashSet<Student>
HashSet<Student> students = new HashSet<Student>();
students.add(new Student("jack", 18));
for (Student student : students) {        // 直接是 Student 类型
    System.out.println(student);
}

// HashMap<String, Student>：public class HashMap<K,V> {}，K -> String，V -> Student
HashMap<String, Student> hm = new HashMap<String, Student>();
hm.put("milan", new Student("milan", 38));

// entrySet() 返回 Set<Map.Entry<K,V>>，泛型会“传递”下去
Set<Map.Entry<String, Student>> entries = hm.entrySet();
Iterator<Map.Entry<String, Student>> iterator = entries.iterator();
while (iterator.hasNext()) {
    Map.Entry<String, Student> next = iterator.next();   // 不需要向下转型
    System.out.println(next.getKey() + "-" + next.getValue());
}
```

**理解**：源码中 `public Set<Map.Entry<K,V>> entrySet()`、`public final Iterator<Map.Entry<K,V>> iterator()`，当 `K`、`V` 被指定为 `String`、`Student` 后，这些方法的返回类型也就随之确定，所以取出时不再需要强转。

示例代码：`generic/GenericExercise.java`

---

## 三、泛型使用的注意事项和细节

1. **泛型的类型只能是引用类型**，不能是基本数据类型：
   ```java
   List<Integer> list = new ArrayList<Integer>();   // OK
   // List<int> list2 = new ArrayList<int>();       // 错误
   ```
2. 在给泛型指定具体类型后，**可以传入该类型或者其子类类型**：
   ```java
   Pig<A> aPig  = new Pig<A>(new A());
   Pig<A> aPig2 = new Pig<A>(new B());   // B extends A，可以
   aPig2.f();                            // e.getClass() → class B（运行类型）
   ```
3. 泛型的使用形式：
   ```java
   ArrayList<Integer> list1 = new ArrayList<Integer>();
   List<Integer> list2 = new ArrayList<Integer>();
   // 实际开发中往往简写，编译器会进行类型推断（推荐）
   ArrayList<Integer> list3 = new ArrayList<>();
   List<Integer> list4 = new ArrayList<>();
   ```
4. 如果不写泛型，**默认是 `Object`**：
   ```java
   ArrayList arrayList = new ArrayList();
   // 等价于 ArrayList<Object> arrayList = new ArrayList<Object>();
   // 于是 add 方法相当于 public boolean add(Object e)

   Tiger tiger = new Tiger();   // class Tiger<E> 中的 E 被当成 Object
   ```

示例代码：`generic/GenericDetail.java`

---

## 四、泛型课堂练习：员工排序

**要求**

1. 定义 `Employee` 类，包含 `private` 成员变量 `name`、`sal`、`birthday`，其中 `birthday` 为 `MyDate` 类的对象；
2. 为每一个属性定义 getter、setter 方法；
3. 重写 `toString` 方法输出 `name`、`sal`、`birthday`；
4. `MyDate` 类包含 `private` 成员变量 `month`、`day`、`year`，并为每一个属性定义 getter、setter 方法；
5. 创建该类的 3 个对象，放入 `ArrayList` 集合中（`ArrayList` 需使用泛型来定义），对集合中的元素排序并遍历输出。

**排序方式**：调用 `ArrayList` 的 `sort` 方法，传入 `Comparator` 对象（使用泛型），**先按照 name 排序，如果 name 相同，则按生日日期的先后排序**（定制排序）。

**实现**

```java
ArrayList<Employee> employees = new ArrayList<>();
employees.add(new Employee("tom", 20000, new MyDate(1980, 12, 11)));
employees.add(new Employee("jack", 12000, new MyDate(2001, 12, 12)));
employees.add(new Employee("tom", 50000, new MyDate(1980, 12, 10)));

employees.sort(new Comparator<Employee>() {     // 使用泛型，compare 参数直接是 Employee
    @Override
    public int compare(Employee emp1, Employee emp2) {
        // 1. 先比较 name
        int i = emp1.getName().compareTo(emp2.getName());
        if (i != 0) {
            return i;
        }
        // 2. name 相同，比较生日。这个比较最好封装在 MyDate 中，提高可维护性和复用性
        return emp1.getBirthday().compareTo(emp2.getBirthday());
    }
});
// 结果：jack 在前；两个 tom 中生日 1980-12-10 的排在 1980-12-11 前面
```

```java
// MyDate 实现 Comparable<MyDate>，把年-月-日的比较封装在这里
public class MyDate implements Comparable<MyDate> {
    private int year, month, day;
    @Override
    public int compareTo(MyDate o) {
        int yearMinus = year - o.getYear();
        if (yearMinus != 0) return yearMinus;      // 先比较 year
        int monthMinus = month - o.getMonth();
        if (monthMinus != 0) return monthMinus;    // year 相同，比较 month
        return day - o.getDay();                   // year、month 都相同，比较 day
    }
}
```

**要点**

1. 使用 `Comparator<Employee>` 后，`compare` 的参数直接就是 `Employee`，不需要强转（老师代码里的 `instanceof` 校验在使用泛型后其实已经多余，用于说明传统写法）；
2. `String` 的 `compareTo` 可以直接用于比较 name；
3. 把日期比较封装到 `MyDate.compareTo` 中，体现封装的好处。

示例代码：`generic/GenericExercise02.java`、`generic/Employee.java`、`generic/MyDate.java`；自己的练习实现见 `myhomework/Homework.java`

---

## 五、自定义泛型类

### 5.1 基本语法

```java
class 类名<T, R, ...> {   // ... 表示可以有多个泛型
    成员
}
```

### 5.2 注意细节

1. **普通成员可以使用泛型**（属性、方法、构造器、返回类型）；
2. **使用泛型的数组，不能初始化**：可以声明 `T[] ts;`，但不能 `new T[8]`——因为数组在 `new` 时不能确定 `T` 的类型，就无法在内存中开辟空间；
3. **静态方法和静态属性中不能使用类的泛型**：因为静态是和类相关的，在类加载时对象还没有创建，泛型类型还未确定，JVM 无法完成初始化；
4. 泛型类的类型，是在**创建对象时确定**的（因为创建对象时需要指定确定类型）；
5. 如果在创建对象时没有指定类型，**默认为 `Object`**。

```java
// Tiger 后面有泛型，所以称 Tiger 为自定义泛型类
// T, R, M 是泛型标识符，一般是单个大写字母，可以有多个
class Tiger<T, R, M> {
    String name;
    R r;          // 属性使用泛型
    M m;
    T t;
    T[] ts;       // 可以声明
    // T[] ts = new T[8];   // 错误：不能初始化

    public Tiger(String name, R r, M m, T t) {   // 构造器使用泛型
        this.name = name; this.r = r; this.m = m; this.t = t;
    }

    // static R r2;                  // 错误：静态属性不能使用类的泛型
    // public static void m1(M m) {} // 错误：静态方法不能使用类的泛型

    public M getM() { return m; }    // 返回类型可以使用泛型
    public void setT(T t) { this.t = t; }   // 方法参数使用泛型
}

Tiger<Double, String, Integer> g = new Tiger<>("john");   // T=Double, R=String, M=Integer
g.setT(10.9);      // OK
// g.setT("yy");   // 错误，类型不对

Tiger g2 = new Tiger("john~~");   // 没有指定：T、R、M 都是 Object
g2.setT("yy");                    // OK，"yy" 是 String，是 Object 的子类
```

示例代码：`customgeneric/CustomGeneric_.java`

---

## 六、自定义泛型接口

### 6.1 基本语法

```java
interface 接口名<T, R, ...> {
}
```

### 6.2 注意细节

1. 接口中，**静态成员也不能使用泛型**（这和泛型类规定一样）。接口中的属性默认是 `public static final` 的，所以 `U name;` 这样的写法不行；
2. 泛型接口的类型，在**继承接口**或者**实现接口**时确定；
3. 没有指定类型，默认为 `Object`；
4. 普通抽象方法中可以使用接口泛型；JDK 8 中接口的**默认方法**也可以使用泛型。

```java
interface IUsb<U, R> {
    int n = 10;
    // U name;           // 不能这样使用
    R get(U u);          // 普通方法中可以使用接口泛型
    void hi(R r);
    void run(R r1, R r2, U u1, U u2);
    default R method(U u) {   // JDK 8 默认方法也可以使用泛型
        return null;
    }
}

// 方式1：在继承接口时指定泛型接口的类型
interface IA extends IUsb<String, Double> { }
// 实现 IA 时，U 被替换成 String，R 被替换成 Double
class AA implements IA {
    public Double get(String s) { return null; }
    public void hi(Double aDouble) { }
    public void run(Double r1, Double r2, String u1, String u2) { }
}

// 方式2：实现接口时直接指定泛型接口的类型
class BB implements IUsb<Integer, Float> {
    public Float get(Integer integer) { return null; }
    public void hi(Float aFloat) { }
    public void run(Float r1, Float r2, Integer u1, Integer u2) { }
}

// 方式3：没有指定类型，默认为 Object（会有警告），建议写成 IUsb<Object, Object>
class CC implements IUsb {
    public Object get(Object o) { return null; }
    public void hi(Object o) { }
    public void run(Object r1, Object r2, Object u1, Object u2) { }
}
```

示例代码：`customgeneric/CustomInterfaceGeneric.java`

---

## 七、自定义泛型方法

### 7.1 基本语法

```java
修饰符 <T, R, ...> 返回类型 方法名(参数列表) {
}
```

### 7.2 注意细节

1. 泛型方法，可以定义在**普通类**中，也可以定义在**泛型类**中；
2. 当泛型方法被**调用时**，类型会确定（编译器根据传入的参数推断）；
3. `public void eat(E e) {}`：修饰符后**没有 `<E>`**，所以 `eat` 方法**不是泛型方法**，而只是**使用了泛型**（使用的是类声明的泛型）；
4. 泛型方法可以使用类声明的泛型，也可以使用自己声明的泛型。

```java
class Car {                               // 普通类
    public <T, R> void fly(T t, R r) {    // 泛型方法，<T, R> 是提供给 fly 使用的
        System.out.println(t.getClass());
        System.out.println(r.getClass());
    }
}
Car car = new Car();
car.fly("宝马", 100);    // class java.lang.String / class java.lang.Integer（100 自动装箱）
car.fly(300, 100.1);    // class java.lang.Integer / class java.lang.Double

class Fish<T, R> {                         // 泛型类
    public <U, M> void eat(U u, M m) { }   // 泛型方法
    public void hi(T t) { }                // 不是泛型方法，只是使用了类声明的泛型 T
    public <K> void hello(R r, K k) {      // 泛型方法：既用类的泛型 R，也用自己的泛型 K
        System.out.println(r.getClass());
        System.out.println(k.getClass());
    }
}
Fish<String, ArrayList> fish = new Fish<>();  // T -> String, R -> ArrayList
fish.hello(new ArrayList(), 11.3f);           // class java.util.ArrayList / class java.lang.Float
```

### 7.3 泛型类、泛型接口、泛型方法对比

| | 声明位置 | 类型何时确定 | 静态成员能否使用 |
| --- | --- | --- | --- |
| 泛型类 | `class A<T>` | 创建对象时 | 不能使用类的泛型 |
| 泛型接口 | `interface I<T>` | 继承 / 实现接口时 | 不能 |
| 泛型方法 | `修饰符 <T> 返回类型 方法名(...)` | 调用方法时 | 静态方法可以声明自己的泛型 |

### 7.4 练习：下面代码是否正确，输出什么

```java
class Apple<T, R, M> {           // 自定义泛型类
    public <E> void fly(E e) {   // 泛型方法
        System.out.println(e.getClass().getSimpleName());
    }
    // public void eat(U u) {}   // 错误：U 没有声明
    public void run(M m) {}      // OK
}
class Dog {}

Apple<String, Integer, Double> apple = new Apple<>();  // T->String, R->Integer, M->Double
apple.fly(10);          // 10 自动装箱为 Integer，输出 Integer
apple.fly(new Dog());   // 输出 Dog
```

示例代码：`customgeneric/CustomMethodGeneric.java`、`customgeneric/CustomMethodGenericExercise.java`

---

## 八、泛型的继承和通配符

### 8.1 泛型不具备继承性

```java
Object o = new String("xx");                    // 对：多态
// List<Object> list = new ArrayList<String>(); // 错：泛型没有继承性
```

虽然 `String` 是 `Object` 的子类，但 `List<String>` **不是** `List<Object>` 的子类。

### 8.2 通配符

| 写法 | 含义 | 能接收的类型（以 `AA ← BB ← CC` 继承链为例） |
| --- | --- | --- |
| `<?>` | 支持任意泛型类型 | `List<Object>`、`List<String>`、`List<AA>`、`List<BB>`、`List<CC>` 都可以 |
| `<? extends A>` | 支持 A 类以及 A 类的子类，规定了泛型的**上限** | `List<AA>`、`List<BB>`、`List<CC>` |
| `<? super A>` | 支持 A 类以及 A 类的父类（不限于直接父类），规定了泛型的**下限** | `List<Object>`、`List<AA>` |

```java
class AA {}
class BB extends AA {}
class CC extends BB {}

// List<?> 表示任意的泛型类型都可以接受
public static void printCollection1(List<?> c) {
    for (Object object : c) {   // 通配符，取出时就是 Object
        System.out.println(object);
    }
}
// ? extends AA 表示上限，可以接受 AA 或者 AA 的子类
public static void printCollection2(List<? extends AA> c) { ... }
// ? super AA 表示下限，可以接受 AA 以及 AA 的父类
public static void printCollection3(List<? super AA> c) { ... }

List<Object> list1 = new ArrayList<>();
List<String> list2 = new ArrayList<>();
List<AA> list3 = new ArrayList<>();
List<BB> list4 = new ArrayList<>();
List<CC> list5 = new ArrayList<>();

printCollection1(list1);   // √（list2 ~ list5 同样都 √）

printCollection2(list1);   // ×
printCollection2(list2);   // ×
printCollection2(list3);   // √
printCollection2(list4);   // √
printCollection2(list5);   // √

printCollection3(list1);   // √
printCollection3(list2);   // ×
printCollection3(list3);   // √
printCollection3(list4);   // ×
printCollection3(list5);   // ×
```

**补充（使用通配符参数时的读写限制）**

1. `List<?>`、`List<? extends AA>`：可以读取（分别按 `Object`、`AA` 接收），但除了 `null` 外**不能 `add`** 元素，因为编译器不知道具体是哪个子类型；
2. `List<? super AA>`：可以 `add` `AA` 及其子类对象，但读取时只能按 `Object` 接收。

示例代码：`GenericExtends.java`

---

## 九、JUnit 单元测试

### 9.1 为什么需要 JUnit

1. 一个类有很多功能代码需要测试，为了测试，就需要写入到 `main` 方法中；
2. 如果有多个功能代码测试，就需要来回注销、切换，很麻烦；
3. 如果可以直接运行一个方法，就方便很多，并且可以给出相关信息 → JUnit。

### 9.2 基本介绍

1. JUnit 是一个 Java 语言的**单元测试框架**；
2. 多数 Java 开发环境都已经集成了 JUnit 作为单元测试的工具。

### 9.3 使用步骤

1. 在要测试的方法上加 `@Test` 注解；
2. IDEA 中如果报红，`Alt + Enter` 选择添加 JUnit 5.x 到类路径（本模块的 `lib/` 目录中已经放好了 JUnit 5 的 jar：`junit-jupiter-api`、`junit-jupiter-engine` 等）；
3. 点击方法左侧的运行按钮，即可**单独运行某个方法**，不需要写 `main`。

```java
import org.junit.jupiter.api.Test;

public class JUnit_ {
    public static void main(String[] args) {
        // 传统方式：必须在 main 里调用
        // new JUnit_().m1();
        // new JUnit_().m2();
    }

    @Test
    public void m1() {
        System.out.println("m1方法被调用");
    }

    @Test
    public void m2() {
        System.out.println("m2方法被调用");
    }
}
```

**注意**：测试方法通常写成 `public void` 且无参数。

示例代码：`junit_/JUnit_.java`（当前代码整体被注释，取消注释并导入 `org.junit.jupiter.api.Test` 即可运行）

---

## 十、本章作业：泛型 DAO

### 10.1 题目要求

定义一个泛型类 `DAO<T>`，在其中定义一个 `Map` 成员变量，`Map` 的键为 `String` 类型，值为 `T` 类型。分别创建以下方法：

1. `public void save(String id, T entity)`：保存 `T` 类型的对象到 `Map` 成员变量中；
2. `public T get(String id)`：从 `map` 中获取 `id` 对应的对象；
3. `public void update(String id, T entity)`：替换 `map` 中 key 为 `id` 的内容，改为 `entity` 对象；
4. `public List<T> list()`：返回 `map` 中存放的所有 `T` 对象；
5. `public void delete(String id)`：删除指定 `id` 对象。

定义一个 `User` 类：包含 `private` 成员变量（`int` 类型）`id`、`age`；（`String` 类型）`name`。

创建 `DAO` 类的对象，分别调用其 `save`、`get`、`update`、`list`、`delete` 方法来操作 `User` 对象，使用 JUnit 单元测试类进行测试。

### 10.2 实现思路

1. 定义 `User` 类（属性、构造器、getter/setter、`toString`）；
2. 定义泛型类 `DAO<T>`，成员 `private Map<String, T> map = new HashMap<>();`；
3. `save` / `update` 都调用 `map.put(id, entity)`（key 相同时 `put` 就是替换）；
4. `get` 调用 `map.get(id)`，`delete` 调用 `map.remove(id)`；
5. `list`：遍历 `map` 的 `keySet()`，把每个 value（`T` 对象）放到 `ArrayList<T>` 中返回；
6. 测试时创建 `DAO<User>`，此时 `T` 被确定为 `User`，所有方法的参数和返回值都是 `User`。

```java
public class DAO<T> {
    private Map<String, T> map = new HashMap<>();

    public void save(String id, T entity) { map.put(id, entity); }
    public T get(String id) { return map.get(id); }
    public void update(String id, T entity) { map.put(id, entity); }
    public void delete(String id) { map.remove(id); }

    // 遍历 map，把所有 value 封装到 ArrayList 返回
    public List<T> list() {
        List<T> list = new ArrayList<>();
        Set<String> keySet = map.keySet();
        for (String key : keySet) {
            list.add(map.get(key));   // 也可以直接使用本类的 get(key)
        }
        return list;
    }
}
```

```java
DAO<User> dao = new DAO<>();
dao.save("001", new User(1, 10, "jack"));
dao.save("002", new User(2, 18, "king"));
dao.save("003", new User(3, 38, "smith"));
System.out.println("list=" + dao.list());

dao.update("003", new User(3, 58, "milan"));
dao.delete("001");
System.out.println("list=" + dao.list());
System.out.println("id=003 " + dao.get("003"));   // milan
```

这里的测试写在 `main` 中；按题目要求，也可以把这些调用放进一个带 `@Test` 注解的方法里，用 JUnit 运行。

### 10.3 自己的实现（`myhomework`）的差异

- `DAO` 通过构造器传入外部的 `Map<String, T>`；
- `update` 使用 `map.replace(id, entity)`：只有 key **已存在**时才替换，不会新增，比 `put` 更贴合“修改”的语义。

示例代码：`homework/DAO.java`、`homework/User.java`、`homework/Homework01.java`；`myhomework/Homework01.java`

> `src/com/hspedu/Test.java` 是线程状态（`getState()`）的演示代码，属于后续多线程章节的内容，与泛型无关。

---

## 面试重点

> 本模块按主题汇总本章相关的常见 Java 面试题，标注【高频】/【中频】。基础语法上文已有的只做提炼，并注明“详见上文第 X 节”。

### （一）泛型基础

### Q1：什么是泛型？泛型有什么作用？【高频】

- 泛型（JDK 5 引入）即**参数化类型**：把类型当作参数，在定义类、接口、方法时不指定具体类型，使用时再确定（上文 2.1）。
- 作用：
  1. **编译期类型检查**：把类型错误从运行期的 `ClassCastException` 提前到编译期；
  2. **消除强制类型转换**：取出元素不用手动向下转型，代码更简洁（转型由编译器自动插入）；
  3. **代码复用**：一套代码适用于多种类型（如集合框架、`Comparator<T>`、上文第十节的 `DAO<T>`）；
  4. 提高可读性，`List<User>` 一眼就能看出存放的是什么。

### Q2：什么是类型擦除？擦除后会变成什么？【高频】

- Java 的泛型是**伪泛型**，只在编译期有效：`javac` 完成类型检查后，会把泛型信息**擦除**，生成的字节码中不再有类型参数（这是为了兼容 JDK 5 之前的代码）。
- 擦除规则：
  - 无界类型参数 `T` 擦除为 `Object`；
  - 有上界的 `T extends Number` 擦除为 `Number`；多个上界 `T extends Number & Comparable<T>` 擦除为**第一个**上界 `Number`；
  - 在使用泛型值的地方由编译器**自动插入强制类型转换**。

```java
List<String> l1 = new ArrayList<>();
List<Integer> l2 = new ArrayList<>();
System.out.println(l1.getClass() == l2.getClass()); // true：运行时都是 ArrayList

// 编译后大致相当于：
// List l1 = new ArrayList();
// String s = (String) l1.get(0);   // 编译器插入的转型
```

- 对比：C# 的泛型在运行时保留类型信息（真泛型），C++ 模板则为每种类型生成一份代码。

### Q3：类型擦除会带来哪些限制？【高频】

1. **不能 `new T()`**：运行时不知道 `T` 是什么类型（可以传入 `Class<T>` 用反射 `clazz.getDeclaredConstructor().newInstance()` 创建，或传入 `Supplier<T>`）；
2. **不能创建泛型数组**：`new T[10]`、`new List<String>[10]` 都编译错误（见 Q4）；
3. **不能对参数化类型使用 `instanceof`**：`obj instanceof List<String>` 错误，只能写 `obj instanceof List<?>` 或 `obj instanceof List`；
4. **不能用基本类型作类型实参**（见 Q11）；
5. **静态成员不能使用类的类型参数**（见 Q10）；
6. **不能用 `List<String>.class`**，只有 `List.class`；
7. **擦除后签名相同的方法不能重载**（见 Q12）；
8. **泛型类不能继承 `Throwable`**，`catch` 中也不能捕获类型参数 `T`；
9. 原始类型与泛型混用可能出现**堆污染**（heap pollution），运行时在意想不到的地方抛 `ClassCastException`。

### Q4：为什么不能创建泛型数组？【中频】

- 数组是**协变**的（`String[]` 是 `Object[]` 的子类）且运行时会检查元素类型（`ArrayStoreException`）；而泛型是**不变**的且运行时被擦除。两者结合会破坏类型安全：

```java
// 假设允许：
List<String>[] arr = new List<String>[1];   // 实际编译错误
Object[] objs = arr;                         // 数组协变，合法
objs[0] = Arrays.asList(1);                  // 运行时只知道是 List，检查通过
String s = arr[0].get(0);                    // ClassCastException，编译器却无法发现
```

- 替代方案：用 `List<List<String>>` 代替数组；或 `(T[]) new Object[n]`（`ArrayList` 内部就是用 `Object[]`）；需要真实类型的数组时用 `(T[]) Array.newInstance(clazz, n)`。
- 上文 5.2 中“泛型数组不能初始化”就是这个原因；可以**声明** `T[] arr`，但不能 `new T[]`。

### Q5：什么是桥方法（bridge method）？【中频】

- 类型擦除后，子类重写泛型父类/接口的方法时，方法签名可能对不上，编译器会自动生成一个**桥方法**来保证多态正常工作。

```java
class MyComparator implements Comparator<String> {
    @Override
    public int compare(String a, String b) { return a.compareTo(b); }
}
// 接口擦除后是 compare(Object, Object)，而类中只有 compare(String, String)，
// 编译器自动生成桥方法：
// public int compare(Object a, Object b) { return compare((String) a, (String) b); }
```

- 桥方法由编译器生成，带有 `ACC_BRIDGE`、`ACC_SYNTHETIC` 标志，可通过 `Method.isBridge()` 判断；用 `javap -c` 反编译可以看到。

### Q6：泛型擦除了，为什么还能在运行时拿到泛型的实际类型？【中频】

- 擦除的是**字节码指令中的**类型信息，但类、字段、方法的**声明**中的泛型签名会保存在 class 文件的 `Signature` 属性中，可以通过反射读取：
  - `Class.getGenericSuperclass()` / `getGenericInterfaces()`：获取父类/接口的泛型参数；
  - `Field.getGenericType()`、`Method.getGenericReturnType()` / `getGenericParameterTypes()`；
  - 返回值是 `ParameterizedType` 时，调用 `getActualTypeArguments()` 拿到实际类型。
- 但**局部变量** `new ArrayList<String>()` 这种对象本身的类型参数是拿不到的。
- 常用技巧——**匿名子类捕获类型**（Gson 的 `TypeToken`、Jackson 的 `TypeReference`、Spring 的 `ParameterizedTypeReference` 都是这个原理）：

```java
abstract class TypeRef<T> {
    final Type type;
    protected TypeRef() {
        // 匿名子类的父类是 TypeRef<List<User>>，这个信息被写进了子类的 class 文件
        ParameterizedType pt = (ParameterizedType) getClass().getGenericSuperclass();
        this.type = pt.getActualTypeArguments()[0];
    }
}
Type t = new TypeRef<List<User>>() {}.type;   // 注意末尾的 {}：创建匿名子类
// Gson：new Gson().fromJson(json, new TypeToken<List<User>>(){}.getType());
```

- 上文第十节的泛型 DAO 在实际项目中（如 `BaseDao<T>`）也常用 `getGenericSuperclass()` 获取实体类型。

### （二）通配符

### Q7：`<? extends T>` 和 `<? super T>` 的区别？什么是 PECS 原则？【高频】

（接收范围和读写限制详见上文 8.2）

| | `<? extends T>`（上界通配符） | `<? super T>`（下界通配符） |
| --- | --- | --- |
| 能接收 | `T` 及其子类的泛型 | `T` 及其父类的泛型 |
| 读取 | 可以，按 `T` 接收 | 只能按 `Object` 接收 |
| 写入 | 除 `null` 外**不能写** | 可以写入 `T` 及其子类对象 |
| 角色 | **生产者**（只从中取数据） | **消费者**（只往里放数据） |

- **PECS：Producer Extends, Consumer Super**（出自《Effective Java》）。典型例子是 `Collections.copy`：

```java
public static <T> void copy(List<? super T> dest, List<? extends T> src)
// src 是生产者（只读）用 extends，dest 是消费者（只写）用 super
```

- 为什么 `<? extends T>` 不能 add：`List<? extends Number>` 可能实际是 `List<Integer>` 也可能是 `List<Double>`，编译器无法确定，放什么都可能不安全；而 `List<? super Integer>` 实际可能是 `List<Integer>`/`List<Number>`/`List<Object>`，放 `Integer` 总是安全的。
- 既要读又要写时，不要用通配符，直接用 `List<T>`。

### Q8：`List<?>`、`List<Object>`、原始类型 `List` 有什么区别？【中频】

| | 原始类型 `List` | `List<Object>` | `List<?>` |
| --- | --- | --- | --- |
| 含义 | 不使用泛型，放弃类型检查（为兼容老代码保留） | 元素类型就是 `Object` | 某种**未知**的具体类型 |
| 能否接收 `List<String>` | 可以（会有 unchecked 警告） | **不可以**（泛型不具备继承性，上文 8.1） | 可以 |
| 能否 `add` | 任何对象都能放（不安全） | 任何对象都能放 | 除 `null` 外不能放 |
| 读取 | `Object` | `Object` | `Object` |
| 类型安全 | 不安全 | 安全 | 安全 |

- 结论：新代码不要使用原始类型；只读、不关心元素类型时用 `List<?>`。
- 原始类型的危害示例：

```java
List<String> strs = new ArrayList<>();
List raw = strs;          // 原始类型可以接收
raw.add(123);             // 只有警告，编译通过
String s = strs.get(0);   // 运行时 ClassCastException
```

### （三）泛型类与泛型方法

### Q9：泛型方法和泛型类有什么区别？【中频】

（语法详见上文第五、七节）

- **泛型类**：类型参数声明在类名后 `class Box<T>`，在**创建对象**时确定，作用于整个类的实例成员；
- **泛型方法**：类型参数声明在返回值前 `public <E> void m(E e)`，在**调用方法**时确定（通常由编译器根据实参自动推断，也可以显式写 `obj.<String>m("a")`），作用范围仅限该方法；可以定义在普通类中，也可以是静态方法。
- 只**使用**了类的泛型、自己没有声明 `<T>` 的方法不是泛型方法（上文 7.2）。
- 泛型方法的类型参数与类的同名时，方法的会遮蔽类的，应避免同名。

### Q10：为什么静态方法/静态变量不能使用类的泛型参数？【高频】

- 类的类型参数是在**创建对象时**才确定的（`new Box<String>()`、`new Box<Integer>()` 可以各不相同），而静态成员属于**类本身**，在类加载时就存在，被所有实例共享，不依赖任何对象，因此无法知道 `T` 是什么。
- 而且擦除后所有 `Box<X>` 共用同一个 `Box.class`，静态变量只有一份，不可能同时是 `String` 和 `Integer`。
- 解决：静态方法可以**自己声明**类型参数，成为静态泛型方法：

```java
class Box<T> {
    // static T value;                   // 错误
    // public static void m(T t) {}      // 错误
    public static <E> void m(E e) {}     // 正确：静态泛型方法，E 与类的 T 无关
}
```

### Q11：为什么基本数据类型不能作为泛型的类型实参？【中频】

- 类型擦除后类型参数会变成 `Object`（或上界），而 `int`、`double` 等基本类型不是 `Object` 的子类，无法存放。
- 所以只能写 `List<Integer>`，不能写 `List<int>`（上文第三节），存取时依赖自动装箱/拆箱，有一定性能和内存开销。
- 对性能敏感的场景可以使用基本类型专用的 API，如 `IntStream`、`IntFunction`、`OptionalInt`，或第三方的原始类型集合库。

### Q12：泛型方法能否根据类型参数重载？【中频】

- **不能**。擦除后两个方法签名相同，编译报错（name clash: have the same erasure）：

```java
public void print(List<String> list) {}
public void print(List<Integer> list) {}   // 编译错误：擦除后都是 print(List)
```

- 解决：改用不同的方法名，或使用一个泛型方法 `public <T> void print(List<T> list)`。

### （四）JUnit

### Q13：JUnit 常用注解有哪些？JUnit 4 和 JUnit 5 有什么区别？【中频】

（本章使用的是 JUnit 5，见上文第九节）

| 作用 | JUnit 4（`org.junit`） | JUnit 5（`org.junit.jupiter.api`） |
| --- | --- | --- |
| 标记测试方法 | `@Test` | `@Test` |
| 每个测试方法**前**执行 | `@Before` | `@BeforeEach` |
| 每个测试方法**后**执行 | `@After` | `@AfterEach` |
| 所有测试前执行一次（`static` 方法） | `@BeforeClass` | `@BeforeAll` |
| 所有测试后执行一次（`static` 方法） | `@AfterClass` | `@AfterAll` |
| 忽略/禁用测试 | `@Ignore` | `@Disabled` |
| 期望抛出异常 | `@Test(expected = XxxException.class)` | `assertThrows(XxxException.class, () -> ...)` |
| 超时 | `@Test(timeout = 1000)` | `@Timeout` 或 `assertTimeout(...)` |
| 扩展机制 | `@RunWith`、`@Rule` | `@ExtendWith` |
| 分组/标签 | `@Category` | `@Tag` |
| 显示名称 | 无 | `@DisplayName` |
| 参数化测试 | `@RunWith(Parameterized.class)` | `@ParameterizedTest` + `@ValueSource`/`@CsvSource` 等 |
| 嵌套测试 | 无 | `@Nested` |

- 其他区别：
  - JUnit 5 由三部分组成：**JUnit Platform**（测试运行平台）+ **JUnit Jupiter**（新的编程模型和扩展模型）+ **JUnit Vintage**（兼容运行 JUnit 3/4 的测试）；
  - JUnit 4 要求测试类和方法必须是 `public`，JUnit 5 允许包访问权限；
  - JUnit 5 需要 Java 8+，支持 Lambda 断言，如 `assertAll` 分组断言；
  - 断言类：JUnit 4 是 `org.junit.Assert`，JUnit 5 是 `org.junit.jupiter.api.Assertions`。
- 测试方法要求：返回值为 `void`，且（普通 `@Test` 方法）无参数。

---

## 本章重点回顾

- [ ] 传统集合的两个问题：不能约束元素类型、遍历需要向下转型。
- [ ] 泛型的好处：编译时检查类型、减少类型转换、消除警告。
- [ ] 泛型又称参数化类型（JDK 5），可以表示属性类型、方法返回值类型、参数类型；类型在编译期确定。
- [ ] 泛型细节：只能是引用类型；可以传入指定类型的子类型；推荐简写 `new ArrayList<>()`；不写泛型默认 `Object`。
- [ ] 能用 `ArrayList<Employee>` + `Comparator<Employee>` 完成“先按 name、再按生日”的定制排序，并把日期比较封装在 `MyDate implements Comparable<MyDate>` 中。
- [ ] 自定义泛型类：普通成员可用泛型；泛型数组不能初始化；静态成员不能用类的泛型；创建对象时确定类型，不指定默认 `Object`。
- [ ] 自定义泛型接口：静态成员不能用泛型；继承或实现接口时确定类型；不指定默认 `Object`。
- [ ] 自定义泛型方法：`修饰符 <T> 返回类型 方法名()`；调用时确定类型；没有 `<T>` 声明、只用了类泛型的方法不是泛型方法。
- [ ] 泛型不具备继承性：`List<Object> list = new ArrayList<String>()` 错误。
- [ ] 通配符：`<?>` 任意类型；`<? extends A>` 上限（A 及其子类）；`<? super A>` 下限（A 及其父类）。
- [ ] JUnit：`@Test` 注解，可以单独运行某个方法。
- [ ] 作业：泛型 `DAO<T>` + `Map<String, T>` 实现增删改查。
