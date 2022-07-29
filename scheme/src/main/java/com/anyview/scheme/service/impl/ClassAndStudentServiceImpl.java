package com.anyview.scheme.service.impl;

import com.anyview.dao.ClassAndStudentDao;
import com.anyview.dao.ClassDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.ClassEntity;
import com.anyview.scheme.service.ClassAndStudentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

@Service
@Transactional
public class ClassAndStudentServiceImpl extends BaseServiceImpl<Long, ClassAndStudent> implements ClassAndStudentService {
    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = classAndStudentDao;
    }
}
