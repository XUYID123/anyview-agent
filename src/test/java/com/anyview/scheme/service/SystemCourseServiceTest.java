package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.util.ObjectFileUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;

/**
 * SystemCourseService的测试
 * @author nbzw
 * @date 2021-10-12 12:53
 */
@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class SystemCourseServiceTest {

    @Autowired
    private SystemCourseService systemCourseService;

    //系统课程
    private SystemCourse systemCourse;

    @Before
    @Test
    public void testInsertBefore() throws IOException, ClassNotFoundException {
        InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream(
                "systemcourse/1.13 知识点集合-数据结构10.0.xlsx");
        MultipartFile knowledgePointFile = new MockMultipartFile(
                "1.13 知识点集合-数据结构10.0.xlsx",
                "1.13 知识点集合-数据结构10.0.xlsx",
                "xlsx",inputStream);
        systemCourse = new SystemCourse();
        systemCourse.setName("测试知识点集合");
        //添加知识点集合
        ResultDto resultDto = systemCourseService.updateOrInsert(systemCourse, knowledgePointFile);
        Assert.assertEquals(new Integer(200), resultDto.getCode());
        //获取知识点集合并测试
        //获取正确的知识点对象
        SystemCourse systemCourseYes = ObjectFileUtil.readObjectInClassPath("systemcourse/知识点测试对象.dat");
        systemCourse = systemCourseService.find(systemCourse.getId());
        systemCourse.setChapterList(null);
        systemCourseYes.setId(systemCourse.getId());
        Assert.assertEquals(systemCourseYes, systemCourse);
    }

    @After
    public void testDeleteAfter(){
        systemCourseService.delete(systemCourse.getId());
        Assert.assertNull(systemCourseService.find(systemCourse.getId()));
    }





}
