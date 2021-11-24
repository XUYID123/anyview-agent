package com.anyview.dao;

import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestionExercise;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 学生练习dao
 * @author Makonike
 * @date 2021-11-21 11:26
 **/
public interface PracticeExerciseDao extends BaseDao<Long, Practice>{

    /**
     * 查找学生某个练习的答案
     * @param practiceId 练习id
     * @param studentId 学生id
     * @return 某个练习的答案
     */
    List<PracticeQuestionExercise> selectList(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 批量插入学生答案数据
     */
    Long insertExercise(@Param("practiceQuestionExercises") List<PracticeQuestionExercise> practiceQuestionExercises);

    /**
     * 删除某个练习的指定学生的所有答案
     * 用于再次提交时，直接覆盖原有答案
     * @param practiceId 练习Id
     */
    Long deleteAllExercise(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);
}
