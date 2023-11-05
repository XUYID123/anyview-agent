package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestion;
import org.apache.ibatis.annotations.Param;

/**
 * @author 王子晴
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



}
