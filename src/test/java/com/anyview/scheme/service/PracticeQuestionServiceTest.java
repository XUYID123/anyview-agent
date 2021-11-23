package com.anyview.scheme.service;

import com.anyview.constants.SchemeEnum;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionSolution;
import com.anyview.entity.cotent.ContentPart;
import com.anyview.entity.cotent.Option;
import com.anyview.scheme.SchemeApplication;
import com.anyview.scheme.model.InsertAndUpdatePracticeQuestionDto;
import com.anyview.scheme.model.PracticeQuestionDto;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.utils.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.checkerframework.checker.units.qual.C;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.swing.text.AbstractDocument;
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

    @Before
    public void before() throws JsonProcessingException {
        //添加用户
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiItMSIsInVzZXIiOnsiY3JlYXRlZERhdGUiOm51bGwsImNyZWF0ZWRCeSI6bnVsbCwidXBkYXRlZERhdGUiOm51bGwsInVwZGF0ZWRCeSI6bnVsbCwiaWQiOjE0OCwicm9sZUlkIjotMSwibmFtZSI6IuW5v-W3peeuoeeQhuWRmDEiLCJzY2hvb2xJZCI6NjN9LCJpYXQiOjE2MzUxNDQ2NTAsImV4cCI6MTYzNzczNjY1MH0.5WB41ZpFlDB2S79-mPOWQ6Ih7lMvA5GDNwkzCkYv9HI";
        SchemeApplicationHelper.setCurrentUserInfo(JwtUtil.getCurrentUser(token));
        testInsert();
    }

    @Test
    public void testInsert() throws JsonProcessingException {
        practiceQuestion = getSinglePracticeQuestion();
        PracticeQuestionSolution practiceQuestionSolution = getSinglePracticeQuestionSolution();
        List<Long> knowledgePointIds = new LinkedList<>();
        for (Long i = 0L; i < 10; i++) {
            knowledgePointIds.add(i);
        }
        InsertAndUpdatePracticeQuestionDto practiceQuestionDto = new InsertAndUpdatePracticeQuestionDto();
        practiceQuestionDto.setPracticeQuestion(practiceQuestion);
        practiceQuestionDto.setSolution(practiceQuestionSolution);
        practiceQuestionDto.setKnowledgePointIds(knowledgePointIds);
        //测试
        String message = practiceQuestionService.updateOrInsert(practiceQuestionDto);
        Assert.assertEquals("添加成功", message);
    }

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


    private PracticeQuestion getSinglePracticeQuestion(){
        PracticeQuestion practiceQuestion = new PracticeQuestion();
        practiceQuestion.setSubject("请问：abcd那个字母最帅");
        practiceQuestion.setPublicLevel(1);
        practiceQuestion.setDifficulty(5);
        List<ContentPart> content = new LinkedList<>();
        //添加题干
        for (int i = 0 ; i < 100; i++){
            content.add(new ContentPart(1, "随便写点啥"));
        }
        practiceQuestion.setQuestionStem(content);
        //添加选项
        List<Option> options = new LinkedList<>();
        Option optionA = new Option();
        Option optionB = new Option();
        Option optionC = new Option();
        Option optionD = new Option();
        List<ContentPart> contentA = new LinkedList<>();
        List<ContentPart> contentB = new LinkedList<>();
        List<ContentPart> contentC = new LinkedList<>();
        List<ContentPart> contentD = new LinkedList<>();
        for (int i = 0; i < 3; i++){
            contentA.add(new ContentPart(1, "地址"));
            contentB.add(new ContentPart(1, "随便"));
            contentC.add(new ContentPart(0, "随便"));
            contentD.add(new ContentPart(0, "真随便"));
        }
        optionA.setContent(contentA);
        optionB.setContent(contentB);
        optionD.setContent(contentD);
        optionC.setContent(contentC);
        options.add(optionA);
        options.add(optionB);
        options.add(optionC);
        options.add(optionD);
        practiceQuestion.setOptions(options);
        //添加题目类型为单选
        practiceQuestion.setType(1);
        practiceQuestion.setNumber("2342");
        practiceQuestion.setChapterId(2L);
        practiceQuestion.setPracticeQuestionBankId(1L);
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        practiceQuestion.setCreatedUserData(userInfo);
        practiceQuestion.setUpdatedUserData(userInfo);
        return practiceQuestion;
    }

    private PracticeQuestionSolution getSinglePracticeQuestionSolution() {
        PracticeQuestionSolution practiceQuestionSolution = new PracticeQuestionSolution();
        List<ContentPart> content = new LinkedList<>();
        for (int i = 0; i < 50; i++){
            ContentPart contentPart = new ContentPart();
            contentPart.setType(SchemeEnum.contentType.STRING.getValue());
            contentPart.setValue("随便了");
            content.add(contentPart);
        }
        practiceQuestionSolution.setSolutionContent(content);
        return practiceQuestionSolution;
    }
}
