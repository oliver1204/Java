package com.hspedu.myhomework;

/**
 * @author Oliver
 * (1) 该类包含:private成员变量name,sal,birthday，其中 birthday 为 MyDate 类的对象;
 * (2) 为每一个属性定义 getter, setter 方法;
 * (3) 重写 toString 方法输出 name, sal, birthday
 * */
public class Employee  {
    private String name;
    private double sal;
    private MyDate birthday;

    public Employee(String name, double sal, MyDate birthday) {
        this.name = name;
        this.sal = sal;
        this.birthday = birthday;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getSal() {
        return sal;
    }

    public void setSal(double sal) {
        this.sal = sal;
    }

    public MyDate getBirthday() {
        return birthday;
    }

    public void setBirthday(MyDate birthday) {
        this.birthday = birthday;
    }

    @Override
    public String toString() {
        return "\nEmployee{" +
                "name='" + name + '\'' +
                ", sal='" + sal + '\'' +
                ", birthday=" + birthday +
                '}';
    }
}
