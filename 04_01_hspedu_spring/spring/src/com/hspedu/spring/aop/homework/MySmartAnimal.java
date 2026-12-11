package com.hspedu.spring.aop.homework;

/**
 * @author Oliver
 */
public class MySmartAnimal implements SmartAnimal {
  @Override
  public int getSum(int a, int b) {
    int sum = a + b;
    System.out.println("内部打印result=" + sum);
    return  sum;
  }

  @Override
  public int getSub(int a, int b) {
    int sub = a - b;
    System.out.println("内部打印result=" + sub);
    return sub;
  }
}

