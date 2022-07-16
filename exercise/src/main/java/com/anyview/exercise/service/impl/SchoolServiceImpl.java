package com.anyview.exercise.service.impl;

import com.anyview.dao.SchoolDao;
import com.anyview.entity.School;
import com.anyview.exercise.service.SchoolService;
import com.anyview.service.BaseService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
@Service
public class SchoolServiceImpl extends BaseServiceImpl<Long, School> implements SchoolService {

    @Autowired
    private SchoolDao schoolDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = schoolDao;
    }

}
