package com.hspedu.hspspringmvc.annotation;

import java.lang.annotation.*;

/**
 * @author 韩顺平
 * @version 1.0
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoWired {
    String value() default "";
}
