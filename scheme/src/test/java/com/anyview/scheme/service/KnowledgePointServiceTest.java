package com.anyview.scheme.service;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * @author nbzw
 * @date 2021-10-21 22:05
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class KnowledgePointServiceTest {

    @Autowired
    private KnowledgePointService knowledgePointService;

    @Test
    public void testGetKnowledgePointTree() {
        List<Map<String, Object>> map = knowledgePointService.getKnowledgePointTree();
        System.out.println(map);
    }
}
