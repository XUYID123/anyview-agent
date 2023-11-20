package com.anyview.dao;

import com.anyview.entity.PracticeExerciseScore;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 练习答案分数dao
 * @author Makonike
 * @date 2022-01-19 13:26
 **/
public interface PracticeExerciseScoreDao extends BaseDao<Long, PracticeExerciseScore> {

    /**
     * 批量插入分数表
     * @param practiceExerciseScores 分数表集合
     * @return 插入行数
     */
    Long insertBatchExerciseScore(@Param("practiceExerciseScores") List<PracticeExerciseScore> practiceExerciseScores);

    /**
     * 标记为已提交
     * @param id id
     * @return 成功 > 0
     */
    Long signSubmit(@Param("id") Long id);

    /**
     * 自增提交次数和修改最后提交时间
     * @param practiceExerciseScore 练习分数对象
     * @return 成功 > 0
     */
    Long increSubmitNumber(PracticeExerciseScore practiceExerciseScore);

    /**
     * 更新总分
     * @param practiceExerciseScore 练习分数对象
     * @return 成功 > 0
     */
    Long updateScore(PracticeExerciseScore practiceExerciseScore);

    /**
     * 根据练习id和学生id查找学生该练习的分数表
     * @param practiceId 练习id
     * @param studentId 学生id
     * @return 成功 != null
     */
    PracticeExerciseScore findByPracticeIdAndStudentId(@Param("practiceId") Long practiceId,
                                                       @Param("studentId") Long studentId);

    /**
     * 根据练习id和学生id删除分数表
     * @param practiceId 练习作业id
     * @param studentId  学生id
     */
    void deleteByStudentIdAndPracticeId(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 根据练习id和班级id查询学生练习分数情况
     * @param practiceId 练习id
     * @param classId 作业id
     */
    List<PracticeExerciseScore> findByPracticeIdAndCid(@Param("practiceId") Long practiceId, @Param("classId") Long classId);

}
