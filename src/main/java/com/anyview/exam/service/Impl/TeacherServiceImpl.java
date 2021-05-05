package com.anyview.exam.service.Impl;

import com.anyview.dao.TeacherDao;
import com.anyview.entity.Teacher;
import com.anyview.exam.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

    @Autowired
    private TeacherDao teacherDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = teacherDao;
    }
}
