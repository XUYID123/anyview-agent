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

}
