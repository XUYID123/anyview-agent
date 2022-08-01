package com.anyview.scheme.service.impl;

import com.anyview.dao.LabSchemeContentDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.LabSchemeContent;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.SchemeService;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-08-01 3:13
 **/
@Slf4j
public class LabSchemeContentServiceTest {

    @InjectMocks
    private LabSchemeContentServiceImpl labSchemeContentService;

    @Mock
    private LabSchemeContentDao labSchemeContentDao;

    @Mock
    private SchemeDao schemeDao;

    @Mock
    private SchemeService schemeService;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void updateTest() {
        List<LabSchemeContent> list = new ArrayList<>();
        LabSchemeContent lsc1 = new LabSchemeContent();
        lsc1.setSchemeContentId(7L);
        lsc1.setSchemeId(451L);
        lsc1.setScore(55.5F);
        lsc1.setFinishTime(new Date(new Date().getTime() + 5000L));
        list.add(lsc1);
        UserInfo user = new UserInfo();
        user.setId(1L);
        user.setRoleId(1L);
        Scheme scheme = new Scheme();
        scheme.setId(lsc1.getSchemeId());
        scheme.setUpdatedUserData(user);

        Mockito.when(labSchemeContentDao.update(lsc1)).thenReturn(1L);
        Mockito.when(schemeDao.findQuestionTypeById(lsc1.getSchemeId())).thenReturn(3);
        Mockito.when(schemeService.update(scheme)).thenReturn(1L);

        Integer integer = labSchemeContentService.updateSchemeContent(list, user);

        Assertions.assertEquals(1, integer);
    }

}
