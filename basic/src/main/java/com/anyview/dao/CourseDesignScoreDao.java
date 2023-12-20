package com.anyview.dao;

import com.anyview.entity.CourseDesignScore;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author hjq
 * @date 2023/11/28 22:25
 */
public interface CourseDesignScoreDao extends BaseDao<Long, CourseDesignScore>{

    List<CourseDesignScore> findByStudentId(@Param("studentId") Long studentId);

    /**
     * 通过班级id和课程设计题题目id查找学生的课程设计题统计数据
     *
     * @param classId       班级id
     * @param courseDesignQuestionId 课程设计题题目id
     * @return 统计数据
     */
    List<CourseDesignScore> findByClassIdAndCourseDesignQuestionId(@Param("classId") Long classId, @Param("courseDesignQuestionId") Long courseDesignQuestionId);

    CourseDesignScore findByCourseDesignExerciseIdAndStudentId(@Param("CourseDesignExerciseId")Long eid, @Param("studentId") Long studentId);
}
