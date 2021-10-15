package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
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
        List<CourseArrangeAndScheme> csList = courseArrangeAndSchemeService.findByCIds(cIds);
        Set<Long> vIdSet = new HashSet<>();
        for (CourseArrangeAndScheme cs : csList) {
            vIdSet.add(cs.getSchemeId());
        }
        List<Scheme> schemeList = schemeService.getByCourseId(courseId);
        List<Scheme> result = new ArrayList<>();
        for (Scheme scheme : schemeList) {
            if (vIdSet.contains(scheme.getId())){
                result.add(scheme);
            }
        }
        return ResultDto.buildSuccessData(result);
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
