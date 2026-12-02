package com.hspedu.extend_;

public class Test {
    public String name;
    private String age;
    private Double sal;
    public Test() { // 无参构造器
    }

    public Test(String name, String age, Double sal) { // 有参构造器
        this.name = name;
        this.age = age;
        this.sal = sal;
    }
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAge() {
        return age;
    }

    public void setAge(String age) {
        this.age = age;
    }

    public Double getSal() {
        return sal;
    }

    public void setSal(Double sal) {
        this.sal = sal;
    }
}
