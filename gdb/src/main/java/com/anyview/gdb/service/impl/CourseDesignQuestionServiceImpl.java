package com.anyview.gdb.service.impl;

import com.anyview.dao.CourseDesignQuestionDao;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.gdb.service.CourseDesignQuestionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * @author 王子晴
 * @create 2023-10-23-13:16
 */
@Service
public class CourseDesignQuestionServiceImpl implements CourseDesignQuestionService {

    @Resource
    private CourseDesignQuestionDao courseDesignQuestionDao;

    @Override
    public CourseDesignQuestion getById(Integer id) {
        return courseDesignQuestionDao.findCourseDesignQuestionById(id);
    }
}
