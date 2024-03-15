package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.ExcelService;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.utils.JwtUtil;

import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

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
    private ExcelService excelService;



    @PostMapping("/byDoAlready")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByDoAlready(@RequestParam("vidList") List<Integer> list, @RequestHeader("token") String token,
                                         HttpServletRequest request, HttpServletResponse response){

        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        if (userInfo.isStudent()) return ResultDto.buildSimpleErrorMessage("没有权限");
        List<ExcelData> excelByDoAlready = excelService.getExcelByDoAlready(list, Math.toIntExact(userInfo.getId()));
        ExcelUtils.excelMakeByDoAlready(excelByDoAlready);

        String fileName = "mytest.xlsx";
        ExcelUtils.downLoadToClient(fileName,request,response);

        return null;
    }

    @PostMapping("/byScore")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByScore(@RequestParam("vidList") ArrayList<Integer> list, @RequestHeader("token") String token,
                                     HttpServletRequest request, HttpServletResponse response){


        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        if (userInfo.isStudent()) return ResultDto.buildSimpleErrorMessage("没有权限");
        List<ExcelData> excelByScore = excelService.getExcelByScore(list, Math.toIntExact(userInfo.getId()));
        ExcelUtils.excelMakeByScore(excelByScore);
        String fileName = "mytest.xlsx";
        ExcelUtils.downLoadToClient(fileName,request,response);

        return null;

    }






}
