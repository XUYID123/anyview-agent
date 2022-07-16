package com.anyview.scheme.service;

import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;

public interface CourseArrangeAndSchemeService extends BaseService<Long,CourseArrangeAndScheme> {

    List<CourseArrangeAndScheme> findBySchemeId(Long schemeId);

    List<CourseArrangeAndScheme> findByStudentId(Long studentId);

    List<CourseArrangeAndScheme> findByClassId(Long classId);

    /**
     * 根据班级id列表获取课程安排与作业表关系
     * @param classIdList 班级id列表
     * @return
     */
    List<CourseArrangeAndScheme> findByClassIdList(List<Long> classIdList);
}
