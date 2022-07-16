package com.anyview.exercise.service;

import com.anyview.entity.Teacher;
import com.anyview.service.BaseService;

public interface TeacherService extends BaseService<Long, Teacher> {

    /**
     * 教师数
     * @param collegeId 学院id
     * @return
     */
    int getCountInCollege(Long collegeId);
}
