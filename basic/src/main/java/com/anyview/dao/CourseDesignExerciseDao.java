package com.anyview.dao;

import com.anyview.entity.CourseDesignExercise;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author 王子晴
 * @create 2023-10-16-19:20
 */
public interface CourseDesignExerciseDao extends BaseDao<Long, CourseDesignExercise> {

    /**
     * 根据id查询课程设计题
     * @param courseDesignExerciseId 课程设计题id
     * @return
     */
    CourseDesignExercise getExerciseByEid(@Param("id") Long courseDesignExerciseId);

    /**
     * 保存watchpoints
     * @param courseDesignExercise 里面的id和watchpoints不能为空
     * @return
     */
    Integer saveWatchPoints(CourseDesignExercise courseDesignExercise);

    /**
     * 通过insert ignore添加数据, 唯一联合约束为 `student_id`, `class_id`, `question_id`, `scheme_id`, `Enabled`
     * @return 影响行数
     */
    Integer insertIgnore(CourseDesignExercise courseDesignExercise);

    /**
     * 只获取CourseDesignExercise相关字段
     *
     * @param params 相关参数
     * @return CourseDesignExercise列表
     */
    List<CourseDesignExercise> simpleFindList(Map<String, ?> params);

    /**
     * 根据作业表id，课程设计题id，学生id查询Exercise数据
     * @param schemeId 作业表id
     * @param courseDesignQuestionId 课程设计题id
     * @param studentId 学生id
     * @return Exercise数据
     */
    CourseDesignExercise findByCourseDesignQuestionIdAndStudentId(@Param("schemeId") Long schemeId, @Param("courseDesignQuestionId") Long courseDesignQuestionId, @Param("studentId") Long studentId);

    /**
     * 批改课程设计题分数
     * @param courseDesignExercise 课程设计题exercise
     * @return 修改的结果
     */
    boolean updateCourseDesignScore(CourseDesignExercise courseDesignExercise);
}
