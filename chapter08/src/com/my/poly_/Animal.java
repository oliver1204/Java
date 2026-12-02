package com.my.poly_;

public class Animal {
    public String name;

    public Animal(String name) {
        this.name = name;
    }

    public String eat(Food food) {
        return this.name + " " + "like to eat" + " " + food.food;
    }
}
