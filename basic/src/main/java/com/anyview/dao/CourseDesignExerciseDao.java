package com.anyview.dao;

import com.anyview.entity.CourseDesignExercise;
import org.apache.ibatis.annotations.Param;

/**
 * @author 王子晴
 * @create 2023-10-16-19:20
 */
public interface CourseDesignExerciseDao {

    /**
     * 根据id查询课程设计题
     * @param courseDesignExerciseId 课程设计题id
     * @return
     */
    CourseDesignExercise findCourseDesignExerciseById(@Param("id") Long courseDesignExerciseId);

    /**
     * 更像watchpoints
     * @param courseDesignExercise 里面的id和watchpoints不能为空
     * @return
     */
    Integer updateWatchpoints(CourseDesignExercise courseDesignExercise);
}
