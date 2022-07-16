package com.anyview.exercise.service;

import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

public interface StudentService extends BaseService<Long, Student> {
    Student simpleFind(Long sid);

    /**
     * 学生列表
     * @param classId 班级id
     * @return
     */
    List<Student> findListByClassId(Long classId);

}
