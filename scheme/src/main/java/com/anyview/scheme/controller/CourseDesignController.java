package com.anyview.scheme.controller;

import com.anyview.dto.ResultDto;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.scheme.service.CourseDesignService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;

/**
 * 课程设计题Controller
 * @author cjm
 * @date 2023-10-17
 * */
@Slf4j
@RestController
@RequestMapping("/courseDesign")
public class CourseDesignController {

    @Resource
    private CourseDesignService courseDesignService;

    /**
     * 从excel文件中获取题目对象
     * @param excel excel文件
     * @param language excel文件中的语言
     */
    @PostMapping("/getFromExcel")
    public ResultDto<CourseDesignDto> getLabQuestionFromExcel(@RequestParam("excel") MultipartFile excel,
                                                              Integer language) {
        return ResultDto.buildSuccessData(courseDesignService.getCourseDesignFromExcel(excel, language));
    }

    /**
     * 根据题目id获取题目信息
     * @param id 课程设计题id
     */
    @GetMapping("/get")
    public ResultDto<CourseDesignDto> getCourseDesignById(@RequestParam("id") Long id) {
        return ResultDto.buildSuccessData(courseDesignService.findCourseDesignDto(id));
    }

}
