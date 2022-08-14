package com.anyview.scheme.service.impl.excel.labquestion;


import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.service.excel.labquestion.LabHtmlFileUtil;
import com.anyview.scheme.service.excel.labquestion.LabQuestionBankUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author fzw
 * @date 2022-07-10 22:21
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class LabQuestionBankUtilTest {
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
    public void testGetQuestionsFromMultipartFile() throws IOException {
        SchemeApplicationHelper.setCurrentUserInfo(managerUser);
        File file = new File("src/test/resources/实验题库导入DS08ES.zip");
        QuestionBank questionBank = new QuestionBank();
        questionBank.setKind(QuestionEnum.questionKind.LAB_QUESTION.getValue());
        questionBank.setPublicLevel(EnumConstants.publiclevelEnum.openAll.getValue());
        questionBank.setSystemCourseId(17L);
        List<LabQuestionDto> labQuestionDtoList = LabQuestionBankUtil.getQuestionsFromMultipartFile(file,questionBank);
        System.out.println(labQuestionDtoList);
        LabQuestionDto labQuestionDto = labQuestionDtoList.get(0);
        LabHtmlFileUtil.practiceQuestionLabelReplace(labQuestionDto);
        System.out.println(labQuestionDto);
    }
}
