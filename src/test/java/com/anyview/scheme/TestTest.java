package com.anyview.scheme;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nbzw
 * @date 2021-10-26 19:31
 */


@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class TestTest {

    @Test
    public void test() {
        String student = "fshfosaofwf\n" +
                "####AV_DisplayArea_BEGIN:23423342983293----------------\n" +
                "\n" +
                "sdfhsofhwefwefhsddfsahdfadfnaejbwjewer\n" +
                "wer\n" +
                "wer\n" +
                "w\n" +
                "er\n" +
                "w\n" +
                "er\n" +
                "we\n" +
                "rwer\n" +
                "\n" +
                "####AV_DisplayArea_END";
        String studentAnswer = student.replaceAll(".*####AV_DisplayArea_BEGIN:\\d*-*\n?", "");
        studentAnswer = studentAnswer.replaceAll("\n?####AV_DisplayArea_END.*", "");
        System.out.println("======================");
        System.out.println(studentAnswer);
        System.out.println("======================");
    }

}
