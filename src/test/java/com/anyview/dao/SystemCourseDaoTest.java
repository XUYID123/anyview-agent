package com.anyview.dao;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author nbzw
 * @date 2021-10-17 22:05
 * @see SystemCourseDao
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class SystemCourseDaoTest {

    @Autowired
    private SystemCourseDao systemCourseDao;

    @Test
    public void before() {
        //添加
    }
    public void testNumOfCitedForCourse() {


    }
}
