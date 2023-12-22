package com.anyview.user;

import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;
import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

//@SpringBootTest
class UserApplicationTests {

    @Test
    void contextLoads() {
        System.out.println(Pattern.matches("/user/.*", "user/login"));
    }

    @Test
    void getUser(){

        UserInfo currentUser = JwtUtil.getCurrentUser("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiItMSIsInVzZXIiOnsiY3JlYXRlZERhdGUiOm51bGwsImNyZWF0ZWRCeSI6bnVsbCwidXBkYXRlZERhdGUiOm51bGwsInVwZGF0ZWRCeSI6bnVsbCwiaWQiOjEsInJvbGVJZCI6LTEsIm5hbWUiOiLotoXnuqfnrqHnkIblkZgiLCJzY2hvb2xJZCI6MH0sImlhdCI6MTcwMDU2MzAzNiwiZXhwIjoxNzAwNjA2MjM2fQ.KxzpNzukCRZy4_OHuGdw4r3c-1JP2bkjnqVXxC3a5ik");
        System.out.println(currentUser);
    }


}
