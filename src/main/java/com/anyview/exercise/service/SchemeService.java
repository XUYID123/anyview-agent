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
     * 根据token里教师id, 获取其相关的有课程安排的作业表列表
     * @param teacherId 教师id
     * @param term 学期. null: 全部学期；其他: 指定学期
     * @param search 模糊查询: 作业表名, 课程
     * @param pageNumber 页码
     * @param pageSize 分页大小
     * @param sortPropertyName 排序名
     * @param sortRule 排序规则
     * @return 作业表列表
     */
    AnyviewPageInfo<Scheme> homeworkListOfTeacher(Long teacherId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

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
