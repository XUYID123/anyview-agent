package com.anyview.scheme;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.CatalogInfo;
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
    @Test
    public void test1(){
        Integer bankId = 183;
        Integer chapter = 2;
        List<String> questionNameList = questionDao.getQuestionName(bankId, chapter);
        List<Integer> list = new ArrayList<>(5);
        List<Integer> numList = new ArrayList<>();

        String str = questionNameList.get(0).substring(0,6);
        System.out.println(str);
        //获取名字数字
        for (int i = 0; i < questionNameList.size(); i++) {
            String questionName = questionNameList.get(i);
            questionName.replaceAll("e","");
            String numStr = questionName.substring(6);
            int nameNum = Integer.parseInt(numStr);
            numList.add(nameNum);
        }
        Collections.sort(numList);
        int num = 1;
        while ( list.size() != 5 ){
            if (!numList.contains(num)) list.add(num);
            num++;
        }
        System.out.println(numList);
        for (int i = 0; i < list.size(); i++) {
            Integer integer = list.get(i);
            if (integer<10) System.out.println(str +"00" +  list.get(i));
            else if (integer<100) {
                System.out.println(str +"0" +  list.get(i));
            }else if (integer<1000){
                System.out.println(str +"0" +  list.get(i));
            }else break;


        }
        System.out.println(list);

    }


}
