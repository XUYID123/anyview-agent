package com.anyview.scheme.service.impl;

import com.anyview.dto.UserInfo;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.SchemeService;
import org.junit.*;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * SystemCourseService的测试
 * @author nbzw
 * @date 2021-10-12 12:53
 */
@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class SchemeServiceImplTest {

    @Autowired
    private SchemeService schemeService;
    private static UserInfo studentUser;

    @BeforeClass
    public static void insertBefore() {
        studentUser = new UserInfo();
        studentUser.setRoleId(3L);
        studentUser.setId(2379L);
    }

    @Test
    public void testListSchemesOfHomeWorkByStudentId() {
        List<Scheme> schemes = schemeService.listSchemesOfHomeWorkByStudentId(studentUser.getId());
        System.out.println(schemes);
    }



}

