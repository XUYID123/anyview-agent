package com.anyview.scheme.service.impl;

import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.controller.QuestionBankController;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 题库测试
 * @author fzw
 * @date 2022-07-08 19:50
 */


@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class QuestionBankServiceImplTest {

    @Resource
    private QuestionBankService questionBankService;
    @Resource
    private QuestionBankController questionBankController;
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
    public void testInsert(){
        SchemeApplicationHelper.setCurrentUserInfo(managerUser);
        QuestionBank questionBank = new QuestionBank();
        questionBank.setName("测试");
        questionBank.setSystemCourseId(17L);
        questionBank.setPublicLevel(2);
        questionBank.setKind(3);
        questionBankController.insertQuestionBank(null,questionBank,null);
    }
}
