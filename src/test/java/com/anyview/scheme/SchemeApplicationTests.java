package com.anyview.scheme;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.KnowledgePointDao;
import com.anyview.dao.QuestionBankDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.SchoolService;
import com.anyview.utils.JwtUtil;
import lombok.extern.java.Log;
import org.checkerframework.checker.units.qual.A;
import org.dom4j.DocumentException;
import org.json.JSONException;
import org.junit.jupiter.api.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import java.util.*;
import java.util.function.Consumer;

@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
@Log
class SchemeApplicationTests {

    @Autowired
    private QuestionBankDao questionBankDao;

    @Autowired
    private SchoolService schoolService;

    private final Map<String, Object> map = new HashMap<>();


    @Test
    void testGetSuperMangerSchoolMapper() {
        output();
    }

    @Test
    void testGetMangerMapper() {

        map.put("roleId", 1);
        map.put("universityId", 63);
        map.put("createPersonId", 176);


        output();
    }


    @Test
    void testGetTeacherMapper() {
        map.put("roleId", 0);
        map.put("universityId", 63);
        map.put("createPersonId", 14);

        map.put("courseName", "数据结构");

        output();
    }


    void output() {
        log.info(JSON.toJSONString(questionBankDao.findByPage(map)));
    }


    @Test
    void getSuperManagerToken() {
//		(user.getRoleId(), user.getId(), user.getName(), user.getSchoolId()))
        Manager superManager = new Manager();
        superManager.setId(148L);
        superManager.setRoleId(-1L);
        superManager.setName("广工管理员1");
        superManager.setSchoolId(63L);
        superManager.setLastLoginDate(new Date());
        JwtUtil.EXPIRED_TIME = 1000 * 3600 * 24 * 30L;
        System.out.println(JwtUtil.buildTokenByUser(superManager));
//		superManager("超级管理员", -1),
//				schoolManager("校级管理员",1),
//				teacher("教师",0),
//				student("学生",3);
    }

    @Test
    void getStudent() {
//		(user.getRoleId(), user.getId(), user.getName(), user.getSchoolId()))
        Student student = new Student();
        student.setId(1752L);
        student.setRoleId(3L);
        student.setLastLoginDate(new Date());
        System.out.println(JwtUtil.buildTokenByUser(student));
//		superManager("超级管理员", -1),
//				schoolManager("校级管理员",1),
//				teacher("教师",0),
//				student("学生",3);
    }
    @Test
    void getTeacher() {
        Teacher teacher = new Teacher();
        teacher.setId(13L);
        teacher.setRoleId(0L);
        teacher.setSchoolId(63L);
        teacher.setLastLoginDate(new Date());
        System.out.println(JwtUtil.buildTokenByUser(teacher));
    }
    @Autowired
    QuestionDao questionDao;

    @Test
    void testGetQuestions() {
        map.put("user", GetUserInfo.getManagerUser());
        map.put("bankId", 227);

        List<Question> byParams = questionDao.findByPage(map);
        byParams.forEach(new Consumer<Question>() {
            @Override
            public void accept(Question question) {
                System.out.println("特定学校为" + question.getSpecificSchools());
                System.out.println(question);
            }
        });
    }

    @Test
    void getQuestionBank() {
        //添加用户信息
//		params.put("roleId",userInfo.getRoleId());
//		params.put("universityId",userInfo.getSchoolId());
//		params.put("createPersonId",userInfo.getId());
        UserInfo managerUser = GetUserInfo.getAdminUser();
        map.put("user", managerUser);
        System.out.println(questionBankDao.findByPage(map));

    }

    @Autowired
    QuestionService questionService;

    @Test
    void getQuestions() {
        UserInfo managerUser = GetUserInfo.getAdminUser();
        map.put("user", managerUser);
        System.out.println(questionService.findByPage(1, 1, map));
    }


    @Test
    void testJson() throws JSONException {
        KnowledgePoint knowledgePoint = new KnowledgePoint();
        knowledgePoint.setNumber("123");
        knowledgePoint.setWeight(12D);
        String s = JSON.toJSONString(knowledgePoint);
        System.out.println(s);

        String jsonArrayString = "[{'number':'123','weight':'12'},{'number':'123','weight':'123'}]";

    }

    @Test
    void testGetFile() throws DocumentException {
        Question question = questionService.find(2388L);
    }

    @Autowired
    KnowledgePointDao knowledgePointDao;
    public void test(){
        Map map = new HashMap();
        map.put("number", "0");
        List list = knowledgePointDao.findByParams(map);
        if(list != null){
            System.out.println(1);
        }
        if(list == null){
            System.out.println(2);
        }
        System.out.println(list);
    }
}
