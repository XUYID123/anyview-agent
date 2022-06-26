package com.anyview.scheme.service;

import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.excel.labquestion.LabWordFileUtil;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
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

    @Test
    public void testParseWord() throws IOException {
        InputStream inputStream = new FileInputStream(new File("D:\\myfile\\anyview\\所有题目.docx"));
        LabWordFileUtil labWordFileUtil2 = new LabWordFileUtil();
        labWordFileUtil2.parseWord(inputStream,new LabQuestionDto(),new QuestionBank(),new ArrayList<>());
    }
}
