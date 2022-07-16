package com.anyview.scheme.service;

import com.anyview.dao.SchemeDao;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.excel.labquestion.LabWordFileUtil;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;


/**
 * @author fzw
 * @date 2022-06-17 20:32
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class LabWordFileUtilTest {
    @Resource
    private SchemeDao schemeDao;

    @Test
    public void testParseWord() throws IOException {
        System.out.println(schemeDao.findQuestionTypeById(451L));

    }
}
