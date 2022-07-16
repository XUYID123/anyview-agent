package com.anyview.scheme.service.impl;

import com.anyview.dao.SchoolDao;
import com.anyview.entity.School;
import com.anyview.scheme.service.SchoolService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * @author dada
 * @date 2020/11/20-14:13
 */
@Service
public class SchoolServiceImpl extends BaseServiceImpl<Long, School> implements SchoolService {

    @Autowired
    private SchoolDao schoolDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schoolDao;
    }

    @Override
    public Long findSchoolIdbyCourseId(Long courseId) {
        return schoolDao.findSchoolIdbyCourseId(courseId);
    }
}
