package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.service.SchemeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

}
