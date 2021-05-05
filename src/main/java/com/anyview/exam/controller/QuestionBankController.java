package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.exam.service.QuestionBankService;
import com.anyview.utils.JwtUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.awt.image.ImageObserver;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author CZM
 * @create 2020/11/17
 */
@RestController
@RequestMapping("/questionBank")
public class QuestionBankController {

    @Autowired
    private QuestionBankService questionBankService;

    @RequestMapping("/list")
    public ResultDto<AnyviewPageInfo<QuestionBank>> list(AnyviewPageable pageable, String sortPropertyName, String sortRule,
                                                  @RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Map<String, Object> params = new HashMap<>(4);
        params.put("user", currentUser);
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        pageable.setParams(params);
        return ResultDto.buildSuccessData(new AnyviewPageInfo(questionBankService.findByPage(pageable).getList()));
    }
}
