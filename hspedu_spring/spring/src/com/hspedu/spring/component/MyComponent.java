package com.hspedu.spring.component;

import org.springframework.stereotype.Component;

/**
 * @author 韩顺平
 * @version 1.0
 * @Component 标识该类是一个组件, 是一个通用的注解
 * 不属于@Controller, @Service, @Component三层的普通组件
 */
@Component(value = "hsp1")
public class MyComponent {
}
