package com.anyview.scheme.service;

import com.anyview.dao.SchemeDao;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;


/**
 * @author fzw
 * @date 2022-06-17 20:32
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class LabHtmlFileUtilTest {
    @Resource
    private SchemeDao schemeDao;

    @Test
    public void testParseWord() throws IOException {
        System.out.println(schemeDao.findQuestionTypeById(451L));

    }
}
