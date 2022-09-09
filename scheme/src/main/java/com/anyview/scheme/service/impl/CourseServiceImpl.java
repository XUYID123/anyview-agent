package com.anyview.scheme.service.impl;

import com.anyview.dao.CourseDao;
import com.anyview.entity.Course;
import com.anyview.scheme.service.CourseService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * @author dada
 * @date 2020/11/20-15:02
 */
@Service
public class CourseServiceImpl extends BaseServiceImpl<Long, Course> implements CourseService {

    @Resource
    private CourseDao courseDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDao;
    }
}
