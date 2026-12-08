package com.hspedu;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hspedu.entity.Monster;

import java.util.ArrayList;
import java.util.List;

/**
 * @author 韩顺平
 * @version 1.0
 */
public class HspTest {
    public static void main(String[] args) {

        List<Monster> monsters =
                new ArrayList<>();
        monsters.add(new Monster(100, "牛魔王", "芭蕉扇", 400));
        monsters.add(new Monster(200, "老猫妖怪", "抓老鼠", 200));

        //把monsters 转成json
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            String monstersJson = objectMapper.writeValueAsString(monsters);
            System.out.println("monstersJson=" + monstersJson);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }
}
