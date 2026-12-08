package com.hspedu.spring.lifecycle;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * 自定义后置处理器: 只打印 LifeBean 的日志, 避免其他 bean 干扰输出
 * 说明: 为什么 "3." 先于 "4. @PostConstruct" 打印?
 *   1. @PostConstruct 是在 CommonAnnotationBeanPostProcessor 的 postProcessBeforeInitialization 中执行的
 *   2. CommonAnnotationBeanPostProcessor 实现了 MergedBeanDefinitionPostProcessor,
 *      Spring 注册后置处理器时会把这类"内部处理器"重新注册到列表末尾
 *   3. 所以实际顺序是: ... -> LifeBeanPostProcessor -> CommonAnnotationBeanPostProcessor -> ...
 *      即自定义后置处理器的 before 方法先于 @PostConstruct 执行
 */
public class LifeBeanPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof LifeBean) {
            System.out.println("3. 自定义后置处理器 postProcessBeforeInitialization, beanName=" + beanName);
        }
        return bean; // 规范写法: 返回 bean, 不要返回 null
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof LifeBean) {
            System.out.println("7. 自定义后置处理器 postProcessAfterInitialization, beanName=" + beanName);
        }
        return bean;
    }
}
