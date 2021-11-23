package com.anyview.user;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

//@SpringBootTest
class UserApplicationTests {

    @Test
    void contextLoads() {
        System.out.println(Pattern.matches("/user/.*", "user/login"));
    }

}
