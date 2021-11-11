package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.service.SchemeService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author hwy
 * @Date 2021/4/3
 */

@RestController
@RequestMapping("/scheme")
public class SchemeController {

    @Autowired
    private SchemeService schemeService;
    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;
    @Autowired
    private CommonService commonService;

    /**
     * 代码检测下拉框根据所选班级和课程获取作业表
     * @param courseId
     * @return
     */
    @GetMapping("/list")
    public ResultDto<List<Scheme>> getSchemeFromCourseId(@RequestParam("cIds")List<Long> cIds,
                                                         @RequestParam("courseId") Long courseId) {
        List<Long> vIdList = schemeService.getByCourseId(courseId).stream().map(Scheme::getId).collect(Collectors.toList());
        for (Long cId : cIds) {
            List<Long> listByCId = courseArrangeAndSchemeService.findByCId(cId).stream().map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toList());
            //循环取交集
            vIdList = vIdList.stream().filter(listByCId::contains).collect(Collectors.toList());
        }

        List<Scheme> schemeList = new ArrayList<>();
        for (Long vId : vIdList) {
            schemeList.add(schemeService.simpleFind(vId));
        }
        return ResultDto.buildSuccessData(schemeList);
    }

    /**
     * 学生
     * 获取作业表
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/stu/list")
    public ResultDto<?> schemesListByStu(String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        UserInfo userInfo = CurrentUserInfo.get();
        if (!AnyviewRole.as(userInfo.getRoleId()).isStudent()) {
            throw new RuntimeException("不是学生");
        }
        return ResultDto.buildSuccessData(schemeService.getListByStu(userInfo.getId(), sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 教师
     * 获取指定学期、课程下相关的作业表
     * @param token
     * @param courseId
     * @param term 学期：null：当前学期； ”全部学期“：全部学期
     * @return
     */
    @GetMapping("/tea/list")
    public ResultDto<?> findByTea(@RequestHeader("token") String token, @RequestParam Long courseId, String term) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!AnyviewRole.as(currentUser.getRoleId()).isTeacher()) {
            throw new RuntimeException("不是教师");
        }
        term = commonService.getTerm(term);
        return ResultDto.buildSuccessData(schemeService.findByTea(currentUser.getId(), courseId, term));
    }
}
