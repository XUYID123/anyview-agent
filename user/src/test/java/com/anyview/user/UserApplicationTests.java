package com.anyview.user;

import com.anyview.dao.TouristCodeDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.TouristCode;
import com.anyview.user.service.TouristService;
import com.anyview.utils.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import javax.annotation.Resource;
import javax.xml.crypto.Data;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

@SpringBootTest
class UserApplicationTests {

    @Test
    void contextLoads() {
        System.out.println(Pattern.matches("/user/.*", "user/login"));
    }

    @Test
    void getUser(){
        UserInfo currentUser = JwtUtil.getCurrentUser(
                "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIzIiwidXNlciI6eyJjcmVhdGVkRGF0ZSI6bnVsbCwiY3JlYXRlZEJ5IjpudWxsLCJ1cGRhdGVkRGF0ZSI6bnVsbCwidXBkYXRlZEJ5IjpudWxsLCJpZCI6MTY3OCwicm9sZUlkIjozLCJuYW1lIjoi6ZmI5bu65oiQIiwic2Nob29sSWQiOjYzfSwiaWF0IjoxNzA5MjY3NTU2LCJleHAiOjE3MDkzMTA3NTZ9.-dzngX0FkTkK0dHBl_1kPVbRMgafI3adQ5QF5y7pN4A");
        System.out.println(currentUser);
        System.out.println(redisTemplate);

        redisTemplate.opsForValue().set(currentUser.getId().toString(),"ip");
        System.out.println(redisTemplate.opsForValue().get(currentUser.getId().toString()));
        redisTemplate.opsForValue().set(currentUser.getId().toString(),"ip2");
        System.out.println(redisTemplate.opsForValue().get("123."));

    }

    @Resource
    private RedisTemplate redisTemplate;
    @Resource
    private TouristCodeDao touristCodeDao;

    @Resource
    private TouristService touristService;
    @Test
    void test(){
/**
        TouristCode code = new TouristCode();
        Date date = new Date(System.currentTimeMillis());
        Date newDate = new Date();
        newDate.setTime(date.getTime() + 1000*60*60*24);
        code.setCode("123456");
        code.setCreateTime(date);
        code.setExpireTime(newDate);
        code.setPressId(1);
        code.setCid(1);
        code.setBid(2);
        System.out.println(code);
        List<TouristCode> list = new ArrayList<>();
        System.out.println(list);
        list.add(code);
        list.add(code);
        touristCodeDao.insertAll(list);
        System.out.println(list);
**/
        System.out.println(new Date(System.currentTimeMillis()));
        //touristService.addTouristCode(4,2,1, 6,new Date(System.currentTimeMillis()),0L);
    }


}
