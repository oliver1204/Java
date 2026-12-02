package com.hspedu.myhomework;

import java.util.ArrayList;
import java.util.Comparator;

/**
 * @author Oliver
 */
public class Homework {
    public static void main(String[] args) {
        ArrayList<Employee> employees = new ArrayList<>();
        employees.add(new Employee("oli", 500, new MyDate(1994, 12, 4)));
        employees.add(new Employee("oli", 600, new MyDate(1993, 2, 5)));
        employees.add(new Employee("oli", 700, new MyDate(1992, 1, 6)));

        employees.sort(new Comparator<Employee>() {
            @Override
            public int compare (Employee emp1, Employee emp2) {
                int i = emp1.getName().compareTo(emp2.getName());
                if( i != 0) {
                   return i;
                }
                return emp1.getBirthday().compareTo(emp2.getBirthday());
            }

        });

        System.out.println("==对雇员进行排序==");
        System.out.println(employees);
    }
}
