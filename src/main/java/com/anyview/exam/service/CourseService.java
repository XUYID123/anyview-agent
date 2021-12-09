package com.anyview.exam.service;

import com.anyview.entity.Course;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public interface CourseService extends BaseService<Long, Course> {

    List<Course> findByClassId(Long classId);
}
