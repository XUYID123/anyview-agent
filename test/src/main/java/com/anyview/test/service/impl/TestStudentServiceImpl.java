package com.anyview.test.service.impl;

import com.anyview.dao.StudentDao;
import com.anyview.entity.Student;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.test.service.TestStudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * @author 郭程朗
 */
@Service
public class TestStudentServiceImpl extends BaseServiceImpl<Long, Student> implements TestStudentService {
    @Autowired
    private StudentDao studentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = studentDao;
    }
}
