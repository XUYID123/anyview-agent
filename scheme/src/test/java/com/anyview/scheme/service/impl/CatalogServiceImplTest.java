package com.anyview.scheme.service.impl;

import com.anyview.dao.CatalogDao;
import com.anyview.dao.ExerciseDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.CatalogService;
import com.anyview.scheme.service.QuestionService;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
/**
 * catalog测试
 * @author fzw
 * @date 2022-07-08 9:56
 */

@RunWith(SpringRunner.class)
public class CatalogServiceImplTest {

    @InjectMocks
    private CatalogService catalogService;

    @Mock
    private CatalogDao catalogDao;

    @Mock
    private SchemeDao schemeDao;

    @Mock
    private ExerciseDao exerciseDao;

    @Mock
    private QuestionService questionService;


    private static UserInfo studentUser;


    @BeforeClass
    public static void insertBefore() {
        //设置学生
        studentUser = new UserInfo();
        studentUser.setRoleId(3L);
        studentUser.setId(2379L);

    }


    @Test
    public void testGetCatalog() {

    }
}
