package com.anyview.user.service.impl;

import com.anyview.dao.CourseDesignScoreDao;
import com.anyview.entity.CourseDesignScore;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CourseDesignScoreService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @author hjq
 * @date 2023/11/29 13:10
 */
@Service
public class CourseDesignScoreServiceImpl extends BaseServiceImpl<Long, CourseDesignScore> implements CourseDesignScoreService {
    @Resource
    private CourseDesignScoreDao courseDesignScoreDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignScoreDao;
    }

    @Override
    public List<CourseDesignScore> findByStudentId(Long studentId) {
        return courseDesignScoreDao.findByStudentId(studentId);
    }
}
