package com.hspedu.spring.aop.mylog;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义日志注解
 * 1. @Target: 只能标注在类和方法上
 * 2. @Retention(RUNTIME): 必须保留到运行时, 切面才能通过反射读到它
 * 3. value: 日志描述, 例如 @MyLog("下单")
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface MyLog {
    String value() default "";
}
