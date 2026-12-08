package com.hspedu.spring.component;

import org.springframework.stereotype.Repository;

/**
 * @author 韩顺平
 * @version 1.0
 * 使用 @Repository 标识该类是一个Repository是一个持久化层的类/对象
 * 持久化层又叫 DAO 层（Data Access Object）或数据访问层，负责和数据库打交道，
 * 也就是对数据做增删改查（CRUD）。持久化层的类就是专门写这些数据库操作的类。
 * "持久化"的意思是把内存里的数据保存到数据库、文件这类不会因断电而丢失的地方。
 * 浏览器请求
 *    ↓
 * Controller（表现层 / Web 层）   接收请求、返回响应
 *    ↓
 * Service（业务层）               处理业务逻辑、事务
 *    ↓
 * DAO / Repository（持久化层）    执行 SQL，读写数据库
 *    ↓
 * 数据库
 *
 * 老师解读
 * 1. 标记注解后，类名首字母小写作为id的值(默认)
 * 2. value = "hspUserDao" 使用指定的 hspUserDao作为UserDao对象的id
 */
@Repository/*(value = "hspUserDao")*/
public class UserDao {
}
