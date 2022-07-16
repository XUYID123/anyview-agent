package com.anyview.scheme.service.impl;
import com.anyview.dto.UserInfo;
import com.anyview.scheme.service.CatalogService;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
/**
 * catalog测试
 * @author fzw
 * @date 2022-07-08 9:56
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class CatalogServiceImplTest {
    @Autowired
    private CatalogService catalogService;

    private static UserInfo studentUser;

    @BeforeClass
    public static void insertBefore() {
        studentUser = new UserInfo();
        studentUser.setRoleId(3L);
        studentUser.setId(2379L);
    }


    @Test
    public void getCatalogTest() {
        System.out.println(catalogService.getCatalogs(451L,studentUser.getId(),118L));
    }
}
