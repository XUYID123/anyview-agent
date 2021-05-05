package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.entity.School;
import com.anyview.exercise.service.SchoolService;
import com.anyview.exercise.utils.SortComparator;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * @author xql
 * @date 2021.4.23
 */
@RestController()
@RequestMapping("/school")
public class SchoolController {

    @Autowired
    private SchoolService schoolService;

    /**
     * 学校列表
     * @param token
     * @return
     */
    @GetMapping("/list")
    public ResultDto<?> getSchools(@RequestHeader("token") String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        // 只允许超管调用
        if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
        List<School> schools = schoolService.findAll();
        schools.sort(Comparator.comparing(School::getName));
        return ResultDto.buildSuccessData(schools);
    }

}
