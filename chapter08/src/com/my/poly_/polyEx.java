package com.my.poly_;

public class polyEx {
    public static void main(String[] args) {
        Animal cat = new Animal("Cat");
        Food food = new Food("fish");
        Master tom = new Master("Tom");
        tom.feed(cat, food);
    }
}
