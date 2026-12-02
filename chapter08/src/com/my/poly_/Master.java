package com.my.poly_;

/**
 * 有 feed 方法可以给动物喂食
 */
public class Master {
    public String name;

    public Master(String name) {
        this.name = name;
    }

    public void feed(Animal animal, Food food) {
        System.out.println("主人 " + this.name + " feed "  + animal.name + "," + animal.eat(food));
    }
}
