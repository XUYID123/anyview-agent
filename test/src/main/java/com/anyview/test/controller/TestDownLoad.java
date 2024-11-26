package com.anyview.test.controller;

import com.anyview.test.service.ClassService;
import com.anyview.test.service.StudentService;
import com.anyview.test.service.TestStudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author 郭程朗
 */
@RestController
@RequestMapping("/test")
public class TestDownLoad {

    @Autowired
    private ClassService classService;

    @Autowired
    private StudentService studentService;

    @PostMapping("/download")
    public void download() {
        classService.getById(456L);
        studentService.getById(234L);
    }
}
