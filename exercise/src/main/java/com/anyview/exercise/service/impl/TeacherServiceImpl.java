package com.anyview.exercise.service.impl;

import com.anyview.dao.TeacherDao;
import com.anyview.entity.Teacher;
import com.anyview.exercise.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
@Service
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {
    @Autowired
    private  TeacherDao teacherDao;
    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = this.teacherDao;
    }

    @Override
    public int getCountInCollege(Long collegeId) {
        return teacherDao.getCountByCollegeId(collegeId);
    }
}
