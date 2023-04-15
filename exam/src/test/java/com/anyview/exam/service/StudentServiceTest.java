package com.anyview.exam.service;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class StudentServiceTest {

    @Autowired
    StudentService studentService;

    @Test
    void testFindCurrentClassBySid() {

        List<Long> classId = studentService.findClassBySid(4473L);
        List<Long> currentClassId = studentService.findCurrentClassBySid(4473L);


        System.out.println(classId);

        System.out.println(currentClassId);
    }


}
