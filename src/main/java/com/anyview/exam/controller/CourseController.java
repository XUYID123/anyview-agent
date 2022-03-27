package com.anyview.exam.controller;

import com.anyview.dto.CourseSelectDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Course;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
    @ExamControllerLog(description = "根据班级id获取课程列表")
    public ResultDto<List<Course>> getCourses(@RequestParam("classIds") Long[] classIds) {
        List<Course> courseList = courseService.findByClassId(classIds[0]);
        for (int i = 1 ; i < classIds.length; i++) {
            //多个班级课程取交集
            courseList.retainAll(courseService.findByClassId(classIds[i]));
        }
        return ResultDto.buildSuccessData(courseList);
    }

    /**
     * 练习获取课程填充
     * 暂时只做学校管理员和教师的
     * @return 可选课程id+课程名集合
     */
    @GetMapping("/get/select")
    @ExamControllerLog(description = "练习获取课程填充")
    public ResultDto<List<CourseSelectDto>> getList(@RequestParam(value = "term", required = false) String term){
        return ResultDto.buildSuccessData(courseService.getSelect(term));
    }

    /**
     * 获取某个同学含有的练习的课程
     * @param term 学期
     * @return 课程id与课程名
     */
    @GetMapping("/get/filter/select")
    @ExamControllerLog(description = "获取某个同学含有的练习的课程")
    public ResultDto<?> getListWithHasPractice(@RequestParam(value = "term", required = false) String term){
        return ResultDto.buildSuccessData(courseService.getWithHasPractice(term));
    }

}
