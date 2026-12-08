package com.hspedu.hspspringmvc.annotation;

import java.lang.annotation.*;

/**
 * @author 韩顺平
 * @version 1.0
 * 注解用于标识一个控制器组件
 * 这里设计到注解知识，在java基础讲过.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Controller {
    String value() default "";
}
