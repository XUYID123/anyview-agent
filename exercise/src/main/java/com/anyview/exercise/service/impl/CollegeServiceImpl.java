package com.anyview.exercise.service.impl;

import com.anyview.dao.CollegeDao;
import com.anyview.entity.College;
import com.anyview.exercise.service.CollegeService;
import com.anyview.exercise.service.SchoolService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
@Service
public class CollegeServiceImpl extends BaseServiceImpl<Long,College> implements CollegeService {
    @Autowired
    CollegeDao collegeDao;

    @Autowired
    SchoolService schoolService;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = collegeDao;
    }

    @Override
    public College find(Long collegeId){
        College college = super.find(collegeId);
        college.setSchoolName(schoolService.find(college.getSchoolId()).getName());
        return college;
    }
}
