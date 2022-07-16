package com.anyview.scheme;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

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
        Integer test = null;
        System.out.println("".equals(test));
    }
}
