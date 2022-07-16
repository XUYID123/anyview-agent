package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.service.CourseService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 课程控制层
 * @author xql
 */
@RestController
@RequestMapping("/course")
public class CourseController {

    @Autowired
    private CommonService commonService;

    @Autowired
    private CourseService courseService;

    /**
     * 教师
     * 获取课程编排上相关有作业表的课程
     * @param token
     * @param term 学期：null：当前学期； "全部学期"：全部学期
     * @return
     */
    @GetMapping("/tea/list")
    public ResultDto<?> findByTea(@RequestHeader("token") String token, String term) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!AnyviewRole.as(currentUser.getRoleId()).isTeacher()) {
            throw new RuntimeException("不是教师");
        }
        // null => 当前。 ”全部学期“ => null
        term = commonService.getTerm(term);
        return ResultDto.buildSuccessData(courseService.findHasHomeworksByTea(currentUser.getId(), term));
    }

    @GetMapping("/stu/list")
    public ResultDto<?> findByStu(@RequestHeader("token") String token, String term) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!currentUser.isStudent()) {
            throw new RuntimeException("不是学生");
        }
        term = commonService.getTerm(term);
        return ResultDto.buildSuccessData(courseService.findHasHomeworksByStu(currentUser.getId(), term));
    }

}
