package com.anyview.scheme.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.anyview.scheme.GetUserInfo;
import com.github.pagehelper.PageRowBounds;
import org.checkerframework.checker.units.qual.A;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * @author dada
 * @date 2020/11/19-0:53
 */
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class QuestionBankServiceTest {
    @Autowired
    private QuestionBankService questionBankService;

    private final Map<String,Object> map = new HashMap<>();

    @Test
    public void testFindByPage() {
        map.put("user",GetUserInfo.getAdminUser());
        map.put("name","测试数据");

        System.out.println(JSON.toJSONString(questionBankService.findByPage(1, 5, map)));
    }

    @Autowired
    private KnowledgePointService knowledgePointService;

    @Test
    public void testKnowledge() {
        System.out.println(JSONArray.toJSONString(knowledgePointService.getKnowledgePointTree()));
    }

}
