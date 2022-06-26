package com.anyview.scheme.service;

import com.anyview.dao.LabQuestionAndPracticeQuestionDao;
import com.anyview.entity.Question;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author nbzw
 * @date 2021-10-21 22:05
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class KnowledgePointServiceTest {

    @Autowired
    private KnowledgePointService knowledgePointService;

    @Test
    public void testGetKnowledgePointTree() {
    }

    /**
     * 检测解析生成的题目中是否出现同名现象
     */
    private void checkRepeatCodeQuestionName(List<String> names) {
        //判断生成的题目中是否出现重名题目
        int questionSize = names.size();
        for (int i = 0; i < questionSize; i++) {
            String questionName = names.get(i);
            for (int j = i + 1; j < questionSize; j++) {
                if (names.get(j).equals(questionName)) {
                    throw new RuntimeException("解析生成的题目中出现重名题目["+ questionName +"]");
                }
            }
        }
    }

}
