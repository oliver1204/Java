package com.hspedu.spring.aop.mylog;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * 自定义注解 @MyLog + AOP 实现日志记录
 */
public class MyLogTest {

    @Test
    public void myLogTest() {
        ApplicationContext ioc = new ClassPathXmlApplicationContext("beans12.xml");
        OrderService orderService = ioc.getBean(OrderService.class);
        // 运行类型是 CGLIB 代理类: OrderService$$EnhancerBySpringCGLIB$$...
        System.out.println("orderService 运行类型=" + orderService.getClass());

        System.out.println("===== 1. 有 @MyLog 的方法 =====");
        orderService.createOrder(1, 100);

        System.out.println("===== 2. 没有 @MyLog 的方法 =====");
        orderService.queryOrder("order-1-100");

        System.out.println("===== 3. 方法抛出异常 =====");
        try {
            orderService.cancelOrder("order-1-100");
        } catch (RuntimeException e) {
            System.out.println("调用方捕获到异常: " + e.getMessage());
        }

        System.out.println("===== 4. 同类内部 this 调用(内部的 createOrder 不打印日志) =====");
        orderService.batchOrder(2);
    }
}
