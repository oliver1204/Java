package com.ecosa.lab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 程序入口，相当于前端的 main.ts / createApp(App).mount()。
 *
 * <p>@SpringBootApplication 标识，这是一个@SpringBoot的项目
 * 会让 Spring 扫描 com.ecosa.lab 包及其子包，
 * 找到所有带 @RestController / @Service / @Configuration 的类，
 * 自动创建它们的实例（叫 "Bean"），并把它们互相"注入"进去。
 * 所以你不会在代码里看到 new OutletService(...)：创建对象的工作交给了 Spring。</p>
 */
@SpringBootApplication
public class WkposLabApplication {

  // 启动springBoot 项目，固定写法
  public static void main(String[] args) {
    // 传入本类的class, 参数通过  args 传人
    SpringApplication.run(WkposLabApplication.class, args);
  }


}
