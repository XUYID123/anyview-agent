package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;

public interface SchemeService extends BaseService<Long, Scheme> {

    int findNumByVid(Long vid);

    Scheme simpleFind(Long vid);

    /**
     * 根据课程id获取作业表
     * @param courseId 课程id
     * @return
     */
    List<Scheme> getByCourseId(Long courseId);

    /**
     * 学生
     * 获取指定学期、课程下相关作业表
     * @param teaId 教师id
     * @param courseId
     * @param term
     * @return
     */
    List<Scheme> findByStu(Long stuId, Long courseId, String term);

    /**
     * 教师
     * 获取指定学期、课程下相关作业表
     * @param teaId 教师id
     * @param courseId
     * @param term
     * @return
     */
    List<Scheme> findByTea(Long teaId, Long courseId, String term);
}
