package com.anyview.user;

import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import javax.annotation.Resource;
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




}
