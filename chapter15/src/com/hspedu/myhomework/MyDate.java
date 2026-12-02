package com.hspedu.myhomework;

import java.util.ArrayList;
import java.util.Date;

/**
 * (1) 包含: private成员变量 month,day,year;
 * (2) 为每一个属性定义 getter,。setter 方法:
 * (3)创建该类的 3个对象，并把这些对象放入 ArrayList 集合中(ArrayList 需使用泛型来定义)，
 *    对集合中的元素进行排序，并遍历输出:
 * (4)排序方式: 调用ArrayList 的 sort 方法,
 *    传入 Comparator对象[使用泛型]，
 *    先按照name排序，如果name相同，
 *    则按生日日期的先后排序。
 *   【即:定制排序】有一定难度，比较经典 泛型使用案例
 */
public class MyDate implements Comparable<MyDate>{
    private int year;
    private int month;
    private int day;

    public MyDate(int year, int month, int day) {
        this.month = month;
        this.day = day;
        this.year = year;
    }

    @Override
    public int compareTo(MyDate o) {
        int yearMinus = this.year - o.year;
        if(yearMinus != 0) {
            return yearMinus;
        }
        int monthMinus = this.month - o.month;
        if (monthMinus != 0) {
            return monthMinus;
        }
        return this.day - o.day;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getDay() {
        return day;
    }

    public void setDay(int day) {
        this.day = day;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    @Override
    public String toString() {
        return "MyDate{" +
                "month=" + month +
                ", day=" + day +
                ", year=" + year +
                '}';
    }
}
