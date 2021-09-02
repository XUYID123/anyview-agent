package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.exam.service.ClassService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    /**
     * 获取可选学校列表
     * @return
     */
    @GetMapping("/list")
    public ResultDto<List<ClassEntity>> getClassEntity(@RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        List<ClassEntity> classEntityList = null;
        if(EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            classEntityList = classService.findTeachClassByTeacherId(currentUser.getId());
        } else if (EnumConstants.authorityEnum.schoolManager.getValue().equals(currentUser.getRoleId())){
            classEntityList = classService.findClassByManagerId(currentUser.getId());
        }
        classEntityList=classEntityList.stream()
                .filter(classEntity -> classEntity.getYear()>=Calendar.getInstance().get(Calendar.YEAR)-1 && classEntity.getYear()<=Calendar.getInstance().get(Calendar.YEAR))
                .sorted((classEntity1,classEntity2)-> classEntity2.getYear()-classEntity1.getYear())
                .collect(Collectors.toList());
        return ResultDto.buildSuccessData(classEntityList);
    }

}
