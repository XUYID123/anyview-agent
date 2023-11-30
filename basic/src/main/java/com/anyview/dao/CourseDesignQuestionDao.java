package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestion;
import org.apache.ibatis.annotations.Param;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author 王子晴 cjm
 * @create 2023-10-16-19:20
 */
public interface CourseDesignQuestionDao extends BaseDao<Long, CourseDesignQuestion>{

    /**
     * 根据eid查询对应题目的语言类型
     * 需要t_course_design_question与t_course_design_exercise连表查
     * @param eid 课设题目id
     * @return language对应题目的语言类型
     */
    Integer findLanguageByExerciseId(@Param("eid") Long eid);

    /**
     * 根据id查询题目
     * @param courseDesignQuestionId 题目id
     * @return id对应的课程设计题
     */
    CourseDesignQuestion findCourseDesignQuestionById(@Param("id") Integer courseDesignQuestionId);

    /**
     * 进入作业表中添加题目时对题目列表查询
     * 只需要获取指定数目信息：
     *  题目id，题目名称，章节，难度，简介，题库名称
     * @param params: 作业表名称或题库名称
     * @return : 题目列表
     */
    List<CourseDesignQuestion> findByPageAnother(Map<String, Object> params);

    /**
     * 根据schemeId获取scheme关联的题目
     * @param schemeId 作业表id
     * @return 课程设计题id集合
     */
    Set<Long> findIdBySchemeId(Long schemeId);

    /**
     * 简单获取题库中课程设计题列表
     * @param params : 查询参数
     * @return 课程设计题集合
     */
    List<CourseDesignQuestion> findSimpleCourseDesignQuestionByPage(HashMap<String, Object> params);

    /**
     * 根据题库id获取题目的基本信息
     * @param bankId 题库id
     * @return 课程设计题集合
     */
    List<CourseDesignQuestion> findSimpleCourseDesignQuestionByBankId(Long bankId);

    /**
     * 通过schemeid获取改作业表内的课程设计题目
     * @param schemeId  :
     * @return 该schemeId关联的课程设计题目
     */
    List<CourseDesignQuestion> findBySchemeId(@Param("schemeId") Long schemeId);

    /**
     * 根据作业表名称和题目名称获取题目列表
     * @param params schemeId 和 questionName
     * @return :
     */
    List<CourseDesignQuestion> findBySchemeIdAndQuestionName(Map<String, Object> params);
}
