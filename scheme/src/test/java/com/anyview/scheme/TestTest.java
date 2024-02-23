package com.anyview.scheme;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.impl.CatalogServiceImpl;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author nbzw
 * @date 2021-10-26 19:31
 */


@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class TestTest {

    @Resource
    private SchemeDao schemeDao;

    @Resource
    private CatalogServiceImpl catalogServiceImpl;

    @Test
    public void test() {
        Long schemeId = 329L ;
         Long studentId = 6909L; Long classId=194L;
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        //根据不同类型获取不同目录
        List<CatalogInfo> catalogInfoList ;
        if (QuestionEnum.questionKind.CODE_QUESTION.getValue().equals(type)) {
            catalogInfoList = catalogServiceImpl.getCodeCatalogs(schemeId,studentId, classId);
        } else if (QuestionEnum.questionKind.LAB_QUESTION.getValue().equals(type)) {
            catalogInfoList = catalogServiceImpl.getLabCatalogs(schemeId, studentId, classId);
        } else if (QuestionEnum.questionKind.Course_Design_QUESTION.getValue().equals(type)) {
            catalogInfoList = catalogServiceImpl.getLabCatalogs(schemeId, studentId, classId);
        }  else {
            throw new RuntimeException("系统错误");
        }
        System.out.println(catalogInfoList.get(0));
    }

    @Resource
    private QuestionDao questionDao;


    @Resource
    private QuestionService questionService;

    @Test
    public void test1(){
        System.out.println(questionService.getQuestionName(495,1));

    }


}
