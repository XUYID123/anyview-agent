package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.ExcelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author: lintao
 * @date: 2024/2/27 19:33
 * @description:
 */
@RestController
@RequestMapping("/exam")
@Slf4j
public class ExcelController {


    @Resource
    private ExcelService excelService;



    @PostMapping("/byDoAlready")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByDoAlready(){

        return excelService.getExcelByDoAlready();

    }

}
