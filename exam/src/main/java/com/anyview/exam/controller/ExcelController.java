package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.ExcelService;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.utils.JwtUtil;
import com.netflix.ribbon.proxy.annotation.Http;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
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
    public ResultDto getExcelByDoAlready(@Param("vidList") List<Integer> list, @RequestHeader("token") String token,
                                         HttpServletRequest request, HttpServletResponse response){

        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        List<ExcelData> excelByDoAlready = excelService.getExcelByDoAlready(list, Math.toIntExact(userInfo.getId()));
        ExcelUtils.excelMakeByDoAlready(excelByDoAlready);

        String fileName = "mytest.xlsx";
        ExcelUtils.downLoadToClient(fileName,request,response);
        return ResultDto.buildSuccessResult();
    }

    @PostMapping("/byScore")
    @ExamControllerLog(description = "导出学生excel成绩 通过是否做题为标准作为得分依据")
    public ResultDto getExcelByScore(@Param("vidList") List<Integer> list, @RequestHeader("token") String token,
                                         HttpServletRequest request, HttpServletResponse response){

        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        List<ExcelData> excelByScore = excelService.getExcelByScore(list, Math.toIntExact(userInfo.getId()));
        ExcelUtils.excelMakeByScore(excelByScore);
        String fileName = "mytest.xlsx";
        ExcelUtils.downLoadToClient(fileName,request,response);
        return ResultDto.buildSuccessResult();

    }



}
