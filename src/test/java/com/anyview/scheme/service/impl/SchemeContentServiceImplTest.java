package com.anyview.scheme.service.impl;

import com.anyview.dto.UserInfo;
import com.anyview.scheme.controller.CatalogController;
import com.anyview.scheme.controller.SchemeContentController;
import com.anyview.scheme.controller.SchemeController;
import com.anyview.scheme.controller.SchemeStudentController;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author labSchemeContentService.addLabQuestionToScheme(schemeId,questionIds,scores);
 * @date 2022-07-07 20:23
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class SchemeContentServiceImplTest {

    @Resource
    private SchemeContentController schemeContentController;
    @Resource
    private SchemeController schemeController;
    @Resource
    private SchemeStudentController schemeStudentController;
    @Resource
    private CatalogController catalogController;


    @Test
    public void testParseWord() throws IOException {
        UserInfo userInfo = new UserInfo();
        userInfo.setRoleId(-1L);
        userInfo.setId(1L);
        SchemeApplicationHelper.setCurrentUserInfo(userInfo);
        List<Long> questionIds = new ArrayList<>();
        questionIds.add(2L);
        List<Float> scores = new ArrayList<>();
        scores.add(10F);
        System.out.println(schemeContentController.labContentInsert(451L,questionIds,scores));

   }

    @Test
    public void testList() throws IOException {
        UserInfo userInfo = new UserInfo();
        userInfo.setRoleId(3L);
        userInfo.setId(2379L);
        SchemeApplicationHelper.setCurrentUserInfo(userInfo);
        System.out.println(catalogController.getCatalogInfo(451L,118L));
    }

}
