package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.Impl.ExamPlanExcelServiceImpl;
import com.anyview.utils.JwtUtil;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @author: lintao
 * @date: 2024/2/27 19:33
 * @description:
 */
@RestController
@RequestMapping("/excel")
@Slf4j
public class ExcelController {


    @Resource
    private ExamPlanExcelServiceImpl excelService;



    @PostMapping("/byDoAlready")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByDoAlready(@RequestParam("courseId") Integer courseId, @RequestParam("time") String time, @RequestHeader("token") String token,
                                         HttpServletRequest request, HttpServletResponse response){


        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        if (userInfo.isStudent()) return ResultDto.buildSimpleErrorMessage("没有权限");
        if (courseId==null) return ResultDto.buildSimpleErrorMessage("参数输入不合理");
        byte[] excelByDoAlready = excelService.getExcelByDoAlready(courseId, Math.toIntExact(userInfo.getId()), time, response);
        return ResultDto.buildSuccessData(excelByDoAlready);
    }

    @PostMapping("/byScore")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByScore(@RequestParam("courseId") Integer courseId, @RequestParam("time") String time, @RequestHeader("token") String token,
                                     HttpServletRequest request, HttpServletResponse response){


        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        if (userInfo.isStudent()) return ResultDto.buildSimpleErrorMessage("没有权限");
        if (courseId==null) return ResultDto.buildSimpleErrorMessage("参数输入不合理");

        byte[] excelByScore = excelService.getExcelByScore(courseId, Math.toIntExact(userInfo.getId()), time, response);
        return ResultDto.buildSuccessData(excelByScore);

    }






}
