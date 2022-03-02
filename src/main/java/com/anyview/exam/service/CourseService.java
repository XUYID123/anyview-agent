package com.anyview.exam.service;

import com.anyview.dto.CourseSelectDto;
import com.anyview.entity.Course;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public interface CourseService extends BaseService<Long, Course> {

    List<Course> findByClassId(Long classId);

    /**
     * 获取练习可选课程列表
     * @return 可选课程列表
     */
    List<CourseSelectDto> getSelect(String term);

    /**
     * 获取某个同学含有的练习的课程
     * @param term 学期
     * @return 课程id&课程名
     */
    List<Long> getWithHasPractice(String term);
}
