package com.anyview.exercise.service;

import com.anyview.entity.ClassEntity;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface CourseArrangeAndSchemeService extends BaseService<Long, CourseArrangeAndScheme> {

    String ALL_TERM = "全部学期";

    List<CourseArrangeAndScheme> findByTidAndVid(Long teacherId, Long schemeId);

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

    /** 重构↓ **/

    /**
     * 教师获取学期列表
     * @param teacherId
     * @return
     */
    List<String> termListOfTeacher(Long teacherId);

    /**
     * 指定教师、作业表下、学期下的全部相关班级列表
     * @param teacherId 教师id
     * @param schemeId 作业表id
     * @param term 学期。null：全部学期；其他：指定学期
     * @return 班级列表
     */
    List<ClassEntity> classListOfScheme(Long teacherId, Long courseId, Long schemeId, String term);

    /**
     * 根据教师、学期获取有作业表的相关课程
     * @param teacherId 教师id
     * @param term 学期
     * @return 课程名列表
     */
    Map<String, Object> chooseOfScore(Long teacherId, String term);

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
