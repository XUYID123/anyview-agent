package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ClassSelectDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.ClassService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Calendar;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @Author CZM
 * @create 2020/11/9
 */
@RestController
@RequestMapping("/class")
public class ClassController {

    @Autowired
    private ClassService classService;

    @GetMapping("/list")
    @ExamControllerLog(description = "获取可选班级列表")
    public ResultDto<List<ClassEntity>> getClassEntity(@RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        List<ClassEntity> classEntityList = null;
        if(EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            classEntityList = classService.findTeachClassByTeacherId(currentUser.getId());
        } else if (EnumConstants.authorityEnum.schoolManager.getValue().equals(currentUser.getRoleId())){
            classEntityList = classService.findClassByManagerId(currentUser.getId());
        }
        assert classEntityList != null;
        classEntityList=classEntityList.stream()
                .sorted((classEntity1,classEntity2)-> classEntity2.getYear()-classEntity1.getYear())
                .collect(Collectors.toList());
        return ResultDto.buildSuccessData(classEntityList);
    }

    @GetMapping("/get/select")
    @ExamControllerLog(description = "根据课程id获取可选班级列表")
    public ResultDto<?> getClassSelectByCourseIdAndTerm(@RequestParam(value = "courseId") Long courseId,
                                                        @RequestParam(value = "term", required = false) String term){
        return ResultDto.buildSuccessData(classService.getSelect(courseId, term));
    }

}
