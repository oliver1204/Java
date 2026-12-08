package com.hspedu.spring.aop.mylog;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 日志切面: 凡是方法上标注了 @MyLog 的, 都会自动打印日志
 */
@Aspect
@Component
public class MyLogAspect {

    /**
     * 1. @annotation(myLog): 匹配"方法上"标注了 @MyLog 的方法
     * 2. 括号里写的是参数名 myLog, Spring 会根据参数类型 MyLog 找到注解,
     *    并把注解对象传进来, 这样就能读取 myLog.value()
     * 3. 如果只匹配不读取, 也可以写全类名:
     *    @annotation(com.hspedu.spring.aop.mylog.MyLog)
     */
    @Around("@annotation(myLog)")
    public Object log(ProceedingJoinPoint joinPoint, MyLog myLog) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        System.out.println("[MyLog] " + myLog.value() + " 开始, 方法=" + methodName
                + " 参数=" + Arrays.toString(joinPoint.getArgs()));
        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed(); // 执行目标方法
            System.out.println("[MyLog] " + myLog.value() + " 结束, 返回=" + result
                    + " 耗时=" + (System.currentTimeMillis() - start) + "ms");
            return result;
        } catch (Throwable e) {
            System.out.println("[MyLog] " + myLog.value() + " 异常: " + e.getMessage());
            // 一定要重新抛出: 否则异常被吞掉, 调用方和 @Transactional 都感知不到
            throw e;
        }
    }
}
