package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Course;
import com.anyview.exam.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
@RestController
@RequestMapping("/course")
public class CourseController {

    @Autowired
    private CourseService courseService;

    @RequestMapping("/list")
    public ResultDto<List<Course>> getCourses(@RequestParam("classIds") Long[] classIds) {
        List<Course> courseList = courseService.findByClassId(classIds[0]);
        for (int i = 1 ; i < classIds.length; i++) {
            //多个班级课程取交集
            courseList.retainAll(courseService.findByClassId(classIds[i]));
        }
        return ResultDto.buildSuccessData(courseList);
    }

}
