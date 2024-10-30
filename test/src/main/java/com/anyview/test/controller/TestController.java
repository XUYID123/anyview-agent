package com.anyview.test.controller;

import com.anyview.test.dto.TestDto;
import com.anyview.test.entity.Test;
import com.anyview.test.service.TestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import cn.hutool.core.bean.BeanUtil;

import java.util.List;

/**
 * @author suyiiyii
 */
@RestController
@RequestMapping("/test")
public class TestController {

    @Autowired
    private TestService testService;

    @GetMapping("")
    public List<Test> test() {
        List<Test> tests = testService.list();
        return  tests;
//        return BeanUtil.copyToList(tests, TestDto.class);
    }
}
