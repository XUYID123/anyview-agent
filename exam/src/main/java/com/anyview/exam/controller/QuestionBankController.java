package com.anyview.exam.controller;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.QuestionBankService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * @author CZM
 * @date 2020/11/17
 */
@RestController
@RequestMapping("/questionBank")
public class QuestionBankController {

    @Autowired
    private QuestionBankService questionBankService;

    @RequestMapping("/list")
    @ExamControllerLog(description = "获取可用的题库列表")
    public ResultDto<?> list(AnyviewPageable pageable, String sortPropertyName, String sortRule,
                                                  @RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Map<String, Object> params = new HashMap<>(4);
        params.put("user", currentUser);
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        pageable.setParams(params);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(questionBankService.findByPage(pageable).getList()));
    }
}
