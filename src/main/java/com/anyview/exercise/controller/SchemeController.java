package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Scheme;
import com.anyview.exercise.service.SchemeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/3
 */

@RestController
@RequestMapping("/scheme")
public class SchemeController {

    @Autowired
    private SchemeService schemeService;

    /**
     * 代码检测下拉框根据所选课程获取作业表
     * @param courseId
     * @return
     */
    @GetMapping("/list")
    public ResultDto<List<Scheme>> getSchemeFromCourseId(@RequestParam("courseId") Long courseId) {
        List<Scheme> schemeList = schemeService.getByCourseId(courseId);
        return ResultDto.buildSuccessData(schemeList);
    }

}
