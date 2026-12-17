package com.ecosa.lab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * 仿照 SCM 的 config/PrestashopDataSourceConfig.java。
 *
 * <p>@Configuration 表示这个类专门用来"生产" Bean。
 * 带 @Bean 的方法的返回值会被 Spring 管理起来，名字默认就是方法名，这里是 "psSlaveJdbc"。</p>
 *
 * <p>SCM 里有两个数据库（自己的 SCM 库 + PS 库），所以要用名字区分，
 * 注入的时候写 @Qualifier("psSlaveJdbc")。这里虽然只有一个库，也保持同样的写法，
 * 以后看 SCM 代码时就能直接对上。</p>
 */
@Configuration
public class PrestashopDataSourceConfig {

  /**
   * DataSource（连接池）由 Spring Boot 根据 application.yml 的 spring.datasource 自动创建，
   * 作为参数传进来就能用。这种"要什么就在参数里声明"的方式叫依赖注入。
   */
  @Bean
  public JdbcTemplate psSlaveJdbc(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
  }
}
