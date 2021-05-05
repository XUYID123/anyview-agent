package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exercise.service.ClassService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;

/**
 * 班级的控制层
 * @author xql
 * @date 2021.3.29
 */
@RestController
@RequestMapping("/class")
public class ClassController {

    @Autowired
    private ClassService classService;

    /**
     * 获取指定作业表的相关班级
     * @param token 请求头
     * @param schemeId 作业表id
     * @param schoolId 学校id
     * @return 班级列表
     */
    @GetMapping("/list")
    public ResultDto<?> getClassEntity(@RequestHeader("token") String token,
                                           Long schemeId,
                                           Long schoolId
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();

        HashMap<String, Object> map = new HashMap<>();

        // 判断权限
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            map.put("teacherId",teacherId);
        } else {
            if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                schoolId = currentUser.getSchoolId();
            } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
                return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
            }
            map.put("schoolId",schoolId);
        }
        map.put("schemeId",schemeId);

        return classService.getClassList(map);
    }
}
