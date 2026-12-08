package com.hspedu.spring.lifecycle;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;

/**
 * 演示 Bean 生命周期中各个初始化/销毁方法的执行顺序
 * 1. 初始化: @PostConstruct -> afterPropertiesSet() -> init-method
 * 2. 销毁:   @PreDestroy    -> destroy()            -> destroy-method
 */
public class LifeBean implements InitializingBean, DisposableBean {

    private String name;

    public LifeBean() {
        // 构造器执行时还没有注入属性, name 为 null
        System.out.println("1. 构造器 LifeBean(), 此时 name=" + name);
    }

    public void setName(String name) {
        System.out.println("2. setter 注入 setName(" + name + ")");
        this.name = name;
    }

    /**
     * @PostConstruct 要求: 返回 void, 无参数, 非 static
     * 由 CommonAnnotationBeanPostProcessor 在 postProcessBeforeInitialization 阶段调用
     */
    @PostConstruct
    public void postConstruct() {
        System.out.println("4. @PostConstruct, 此时 name=" + name + "(已注入, 可以使用)");
    }

    @Override
    public void afterPropertiesSet() {
        System.out.println("5. InitializingBean.afterPropertiesSet()");
    }

    // 在 XML 中通过 init-method="initMethod" 指定
    public void initMethod() {
        System.out.println("6. init-method initMethod()");
    }

    @PreDestroy
    public void preDestroy() {
        System.out.println("9. @PreDestroy");
    }

    @Override
    public void destroy() {
        System.out.println("10. DisposableBean.destroy()");
    }

    // 在 XML 中通过 destroy-method="destroyMethod" 指定
    public void destroyMethod() {
        System.out.println("11. destroy-method destroyMethod()");
    }

    @Override
    public String toString() {
        return "LifeBean{name='" + name + "'}";
    }
}
