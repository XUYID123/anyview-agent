package com.anyview.exercise.service;

import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface CourseArrangeAndSchemeService extends BaseService<Long, CourseArrangeAndScheme> {

    String ALL_TERM = "全部学期";

    Map<String, Object> findByTidAndTerm(Integer pageNumber
            , Integer pageSize
            , Map<String,Object> map
            , String term
            , String schemeName
            , String updatedBy
            , String sortPropertyName
            , String sortRule
    );

    /**
     * 获取作业表  --超管和校级管理调用
     * @param param
     * @return List<Scheme>和term
     */
    Map<String, Object> findSchemeBySchoolIdAndTermAndCourseId(Map<String,Object> param);

    List<CourseArrangeAndScheme> findByTidAndVid(Long teacherId,Long schemeId);


    /**
     * 根据教师id获取课程安排（包括作业表）
     * @param teacherId
     * @param term 学期，格式如"2021春"。null：查全部学期的
     * @return
     */
    List<CourseArrangeAndScheme> findByTid(Long teacherId,String term);

    /**
     *
     * @param vid
     * @param schoolId
     * @return
     */
    List<Long> findAllClassIdsBySchemeIdAndSchoolId(Long vid, Long schoolId);

    /**
     * 根据班级id获取
     * @param cId 班级id
     * @return
     */
    List<CourseArrangeAndScheme> findByCId(Long cId);

    /**
     * 获取作业编排
     * @param teaId 教师id
     * @param term
     * @param courseId
     * @param schemeId
     * @return
     */
    List<CourseArrangeAndScheme> findHomeworkArrange(Long teaId, String term, Long courseId, Long schemeId);

    /**
     * 获取作业编排
     * @param stuId 学生id
     * @return
     */
    List<CourseArrangeAndScheme> findHomeworkArrangeByStu(Long stuId);
}
