package com.anyview.dao;

import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.LabExercise;
import org.apache.ibatis.annotations.Param;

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
}
