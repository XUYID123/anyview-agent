package com.anyview.exercise.service.impl;

import com.anyview.dao.CourseDao;
import com.anyview.dao.SchemeDao;
import com.anyview.entity.Scheme;
import com.anyview.exercise.service.CourseService;
import com.anyview.exercise.service.SchemeService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
@Service
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

    @Autowired
    private SchemeDao schemeDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = schemeDao;
    }

    @Override
    public int findNumByVid(Long vid){
        return schemeDao.findNumOfVid(vid);
    }

    @Override
    public Scheme simpleFind(Long vid) {
        return schemeDao.simpleFind(vid);
    }

}
