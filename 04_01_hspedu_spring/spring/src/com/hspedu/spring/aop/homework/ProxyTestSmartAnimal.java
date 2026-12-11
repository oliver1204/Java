package com.hspedu.spring.aop.homework;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;

/**
 * @author Oliver
 */
public class ProxyTestSmartAnimal {
  private SmartAnimal target_smartAnimal;
  public ProxyTestSmartAnimal(SmartAnimal smartAnimal) {
    this.target_smartAnimal = smartAnimal;
  }

  public SmartAnimal getProxy() {
    ClassLoader classLoader =
        target_smartAnimal.getClass().getClassLoader();
    Class<?>[] interfaces = target_smartAnimal.getClass().getInterfaces();

    InvocationHandler invocationHandler = new InvocationHandler() {
      @Override
      public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        System.out.println("日志-方法名-" + target_smartAnimal.getClass().getName() + "参数" + Arrays.toString(args));
        Object result = method.invoke(target_smartAnimal, args);
        System.out.println("日志-方法名-" + target_smartAnimal.getClass().getName() + "结果result=" + result + Arrays.toString(args));
        return result;
      }
    };
    return (SmartAnimal) Proxy.newProxyInstance(classLoader, interfaces, invocationHandler);
  }
}
