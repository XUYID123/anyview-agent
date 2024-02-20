package com.anyview.exam.controller;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.QuestionService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * @author CZM
 * @date 2020/11/17
 */
@RestController
@RequestMapping("/question")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    @GetMapping("/list")
    @ExamControllerLog(description = "根据题库id获取题目列表")
    public ResultDto<?> list(@RequestParam("bankId") Long bankId,
                                                     AnyviewPageable anyviewPageable, String name,
                                                     String sortPropertyName,
                                                     String sortRule,
                                                     @RequestHeader("token") String token) {
        Map<String, Object> params = new HashMap<>(4);
        params.put("bankId", bankId);
        params.put("name", name);
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        params.put("user", currentUser);
        anyviewPageable.setParams(params);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(questionService.findByPage(anyviewPageable).getList()));
    }


    @PostMapping("/updateQuestion")
    @ExamControllerLog(description = "根据题库id获取题目列表")
    public ResultDto updateQuestion(Question question){

        questionService.update(question);
        return null;
    }



}
