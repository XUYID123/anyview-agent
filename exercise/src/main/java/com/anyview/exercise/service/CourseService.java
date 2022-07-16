package com.anyview.exercise.service;

import com.anyview.entity.Course;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.service.BaseService;

import java.util.List;

public interface CourseService extends BaseService<Long, Course> {

    /**
     * 教师
     * 获取课程编排上相关有作业表的课程
     * @param teaId 教师id
     * @param term 学期：null：当前学期
     * @return
     */
    List<Course> findHasHomeworksByTea(Long teaId, String term);

    /**
     * 学生
     * 获取课程编排上相关有作业表的课程
     * @param stuId 学生id
     * @param term 学期：null：当前学期
     * @return
     */
    List<Course> findHasHomeworksByStu(Long stuId, String term);
}
