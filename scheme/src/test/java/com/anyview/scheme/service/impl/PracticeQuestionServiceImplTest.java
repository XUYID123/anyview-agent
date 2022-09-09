package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.dto.UserInfo;
import com.anyview.entity.OptionSelect;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 练习题目管理测试
 * @author fzw
 * @date 2022-07-08 18:18
 */
@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class PracticeQuestionServiceImplTest {

    @Resource
    private PracticeQuestionService practiceQuestionService;
    private static UserInfo studentUser;
    private static UserInfo managerUser;

    @BeforeClass
    public static void before() {
        //设置学生
        studentUser = new UserInfo();
        studentUser.setRoleId(3L);
        studentUser.setId(2379L);
        //设置管理员
        managerUser = new UserInfo();
        managerUser.setRoleId(-1L);
        managerUser.setId(1L);
    }

    @Test
    public void testInsert() throws JsonProcessingException {
        SchemeApplicationHelper.setCurrentUserInfo(managerUser);
        //添加多选
        PracticeQuestionDto practiceQuestion = new PracticeQuestionDto();
        practiceQuestion.setType(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue());
        practiceQuestion.setName("测试多选");
        practiceQuestion.setPublicLevel(EnumConstants.publiclevelEnum.secrecy.getValue());
        //添加选项
        List<OptionSelect> optionSelects = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            OptionSelect optionSelect = new OptionSelect();
            optionSelect.setContent("选项内容");
            optionSelects.add(optionSelect);
        }
        practiceQuestion.setOptionSelects(optionSelects);
        //添加答案
        ArrayList<Boolean> optionSolution = new ArrayList<>();
        optionSolution.add(false);
        optionSolution.add(false);
        optionSolution.add(false);
        optionSolution.add(true);
        practiceQuestion.setOptionSolution(new ArrayList<>());
        practiceQuestion.setOptionSolution(optionSolution);

        practiceQuestion.setQuestionStem("题干");
        practiceQuestion.setDifficulty(5);
        practiceQuestion.setCanSubmitArchive(1);
        practiceQuestion.setRemark("简介");
        practiceQuestion.setUpdatedUserData(managerUser);
        practiceQuestion.setCreatedUserData(managerUser);

        practiceQuestionService.insert(practiceQuestion);
        PracticeQuestionDto practiceQuestion2 = practiceQuestionService.findPracticeQuestionDto(practiceQuestion.getId());
        System.out.println(practiceQuestion2);
    }

}
