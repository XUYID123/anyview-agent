package com.anyview.exercise.service;

import org.junit.jupiter.api.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.Random;

/**
 * @author ou`zi`ming
 * @date 2024年04月29日10时
 * discription
 */
public class test {
    @Test
    public void code(){
        for (int i = 0; i < 10; i++) {
            long time = System.nanoTime();
            String str = String.valueOf(time);
            //str = "1714358502314";
            System.out.println(str);
            for (int j = 0; j < 6; j++) {
                Random random = new Random();
                //随机字符
                char randomChar;
                if (random.nextBoolean()) {
                    // 如果随机生成的布尔值为true，生成一个小写字母
                    randomChar = (char) (random.nextInt(26) + 'a');
                } else {
                    // 如果随机生成的布尔值为false，生成一个大写字母
                    randomChar = (char) (random.nextInt(26) + 'A');
                }
                int randomPosition = random.nextInt(str.length() + 1);
                str = str.substring(0,randomPosition)+randomChar+str.substring(randomPosition);
            }
            System.out.println(str);
        }
    }

    public void coe1(){

    }
}
