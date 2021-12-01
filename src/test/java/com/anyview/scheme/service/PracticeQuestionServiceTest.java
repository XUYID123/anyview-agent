package com.anyview.scheme.service;

import com.anyview.entity.PracticeQuestion;
import com.anyview.scheme.model.PracticeQuestionDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import java.util.LinkedList;
import java.util.List;

/**
 * @author fzw
 * @date 2021-11-11 15:51
 */

@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class PracticeQuestionServiceTest {

    @Autowired
    private PracticeQuestionService practiceQuestionService;

    private PracticeQuestion practiceQuestion;


    @Test
    public void testFind() throws JsonProcessingException {
        PracticeQuestionDto practiceQuestionDto = practiceQuestionService.findPracticeQuestionDto(practiceQuestion.getId());
        //配置practiceQuestion
        System.out.println(practiceQuestionDto);
    }
    @After
    public void testDeletes() {
        List<Long> list = new LinkedList<>();
        list.add(practiceQuestion.getId());
        String message = practiceQuestionService.deletes(list);
        Assert.assertEquals("共删除了1个练习题", message);
    }

}
