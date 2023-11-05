package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.CourseDesignQuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;

/**
 * @author cjm
 * @date 2023-10-17
 */
@Slf4j
@RestController
@RequestMapping("/courseDesignQuestion")
public class CourseDesignQuestionController {

    @Resource
    private CourseDesignQuestionService courseDesignQuestionService;

    /**
     * 从excel文件中获取题目对象
     * @param excel excel文件
     * @param language excel文件中的语言
     */
    @PostMapping("/getFromExcel")
    public ResultDto<CourseDesignQuestionDto> getCourseDesignQuestionFromExcel(@RequestParam("excel") MultipartFile excel,
                                                                           Integer language) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.getCourseDesignQuestionFromExcel(excel, language));
    }

    /**
     * 根据题目id获取题目信息
     * @param id 课程设计题id
     */
    @GetMapping("/get")
    public ResultDto<CourseDesignQuestionDto> getCourseDesignQuestionById(@RequestParam("id") Long id) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.findCourseDesignQuestionDto(id));
    }

    /**
     * 添加或更新课程设计题
     * @param courseDesignQuestionDto 要添加或更新的课程设计题
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto insertCourseDesignQuestion(@RequestBody CourseDesignQuestionDto courseDesignQuestionDto) {
        // 保存课程设计题
        courseDesignQuestionService.saveQuestion(courseDesignQuestionDto);
        return ResultDto.buildSuccessData("操作完毕");
    }

}
