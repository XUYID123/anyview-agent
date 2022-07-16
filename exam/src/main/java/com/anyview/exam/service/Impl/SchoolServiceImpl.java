package com.anyview.exam.service.Impl;

import com.anyview.dao.SchoolDao;
import com.anyview.entity.School;
import com.anyview.exam.service.SchoolService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;

import javax.annotation.PostConstruct;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public class SchoolServiceImpl extends BaseServiceImpl<Long, School> implements SchoolService {

    @Autowired
    private SchoolDao schoolDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schoolDao;
    }
}
