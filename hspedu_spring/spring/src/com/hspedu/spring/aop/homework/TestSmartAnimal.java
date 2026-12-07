package com.hspedu.spring.aop.homework;

/**
 * @author Oliver
 */
public class TestSmartAnimal {
  public static void main(String[] args) {
    MySmartAnimal mySmartAnimal = new MySmartAnimal();

    ProxyTestSmartAnimal proxyTestSmartAnimal = new ProxyTestSmartAnimal(mySmartAnimal);
    SmartAnimal proxy = proxyTestSmartAnimal.getProxy();
    proxy.getSum(3, 5);
    proxy.getSub(9,3);

  }
}
