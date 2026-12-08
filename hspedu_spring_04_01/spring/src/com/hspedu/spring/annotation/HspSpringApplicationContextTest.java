package com.hspedu.spring.annotation;

import com.hspedu.spring.component.MyComponent;
import com.hspedu.spring.component.UserAction;
import com.hspedu.spring.component.UserDao;
import com.hspedu.spring.component.UserService;

/**
 * 手写的注解版 Spring 容器（@ComponentScan）
 *
 * @author 韩顺平
 * @version 1.0
 * HspSpringConfig.class  它是内存里已经保存在ConcurrentHashMap 中的 `Class` 对象
 * HspSpringConfig 它相当于 `new HspSpringConfig()` 的说明书，而不是 new 出来的对象
 * HspSpringConfig.class 是 Java 的一种特殊语法，不能写成 `.getClass` 或其他形式
 */
public class HspSpringApplicationContextTest {

  public static void main(String[] args) {

    HspSpringApplicationContext ioc =
        new HspSpringApplicationContext(HspSpringConfig.class); // 为这份config分配到的ioc 容器

    System.out.println("ioc=" + ioc);           // class com.hspedu.spring.annotation.HspSpringConfig
    System.out.println("ioc.getName() " + ioc.getName()); // com.hspedu.spring.annotation.HspSpringConfig

    UserAction userAction = (UserAction) ioc.getBean("userAction");
    System.out.println("userAction" + userAction);

    MyComponent myComponent = (MyComponent) ioc.getBean("myComponent");
    System.out.println("myComponent" + myComponent);

    UserService userService = (UserService) ioc.getBean("userService");
    System.out.println("userService=" + userService);

    UserDao userDao = (UserDao) ioc.getBean("userDao");
    System.out.println("userDao=" + userDao);

    System.out.println("ok");
  }
}
