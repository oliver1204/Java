package com.hspedu.spring.lifecycle;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * 演示 @PostConstruct / afterPropertiesSet / init-method / 后置处理器 的执行顺序
 */
public class LifecycleTest {

    @Test
    public void lifecycleOrderTest() {
        ApplicationContext ioc = new ClassPathXmlApplicationContext("beans13.xml");
        LifeBean lifeBean = ioc.getBean("lifeBean", LifeBean.class);
        System.out.println("8. 使用 bean: " + lifeBean);

        System.out.println("===== 关闭容器 =====");
        // ApplicationContext 没有 close(), 需要强转; 只有正常关闭容器才会执行销毁方法
        ((ConfigurableApplicationContext) ioc).close();
    }
}
