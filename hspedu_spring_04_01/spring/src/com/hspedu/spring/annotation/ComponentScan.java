package com.hspedu.spring.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author 韩顺平
 * @version 1.0
 * 老韩解读
 * 1. @Target(ElementType.TYPE)指定我们的ComponentScan注解可以修饰 Type程序元素
 * 2. @Retention(RetentionPolicy.RUNTIME) 指定ComponentScan注解 保留范围
 * 3. String value() default ""; 表示ComponentScan 可以传入 value
 */

/**
 * public class     UserService  { }   // 定义一个类
 * public interface UserDao      { }   // 定义一个接口
 * public enum      Season       { }   // 定义一个枚举
 * public @interface ComponentScan { } // 定义一个注解
 *
 * - public 是访问修饰符，和 public class 里的 public 是同一个东西，表示其他包也能使用这个注解。
 * - @interface 是关键字，告诉编译器"我要定义的是一个注解"。
 * - ComponentScan 是这个注解的名字。
 *
 *  @interface 注解在底层就是一个接口。用 javap 反编译了一下，结果如下：
 *  public interface com.hspedu.spring.annotation.ComponentScan extends java.lang.annotation.Annotation {
 *   public abstract java.lang.String value();
 * }
 * 它在底层是一个继承了 Annotation 的接口，本身只是一个标记，具体做什么由反射读取它的代码决定。
 */

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ComponentScan {
    String value() default "";
}

/**
 * 详解： String value()
 * 下面是接口里的抽象方法
 * 接口里的方法只写声明、不写 {} 方法体，默认就是 public abstract，这是 Java 基础里接口那一章的内容。
 * String   value   ()        ;
 * 返回类型   方法名   参数列表为空  没有方法体
 *
 * 普通类里的 getter
 * public String getName() { return name; }
 *
 * 注解里的属性
 * String value();

interface Swimmable {
  void swim();      // 抽象方法：返回类型 void，方法名 swim，没有方法体
}

有方法体：{} 里是要执行的代码
public String value() {
    return "";
 }

 注解属性：没有方法体 {}，default 后面只能写一个常量值
 String value() default "";
 */
