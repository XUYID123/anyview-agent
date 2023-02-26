package com.anyview.dao;

import com.anyview.entity.LabExercise;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2022-05-09 21:43
 **/
public interface LabExerciseDao extends BaseDao<Long, LabExercise> {

    /**
     * 通过insert ignore添加数据, 唯一联合约束为 `student_id`, `class_id`, `question_id`, `scheme_id`, `Enabled`
     * @return 影响行数
     */
    Integer insertIgnore(LabExercise labExercise);

    LabExercise getExerciseByEid(Long labExerciseId);

    /**
     * 通过练习题题目id和学生id来查找该学生该实验题答案
     *
     * @param practiceQuestionId 实验题中的练习题id
     * @param studentId          学生id
     * @return 实验题答案
     */
    LabExercise findByPracticeQuestionAndStudentId(@Param("practiceQuestionId") Long practiceQuestionId, @Param("studentId") Long studentId);

    /**
     * 通过练习题题目id和学生id来查找该学生该实验题答案id
     *
     * @param practiceQuestionId 实验题中的练习题id
     * @param studentId          学生id
     * @return 实验题答案id
     */
    Long findIdByPracticeQuestionAndStudentId(@Param("practiceQuestionId") Long practiceQuestionId, @Param("studentId") Long studentId);

    /**
     * 获取该实验题对应的实验题id
     *
     * @param labExerciseId labExercise
     * @return 实验题id
     */
    Long findQuestionIdByLabExerciseId(@Param("labExerciseId") Long labExerciseId);

    /**
     * 只获取LabExercise相关字段
     *
     * @param params 相关参数
     * @return labExercise列表
     */
    List<LabExercise> simpleFindList(Map<String, ?> params);

    /**
     * 根据作业表id和学生id统计该作业表新评语数量，即：
     *
     * @param vId 作业表id
     * @param sId 学生id
     * @return 作业表新评语数量
     */
    Integer countNewCommentByVs(@Param("vId") Long vId,
                                @Param("sId") Long sId);

    /**
     * 保存观察点
     *
     * @param labExercise labExercise信息
     * @return 改变行数
     */
    int saveWatchPoints(LabExercise labExercise);

    /**
     * 根据实验题题目id和学生id获取实验题答案
     *
     * @param schemeId      作业表id
     * @param labQuestionId 实验题id
     * @param studentId     学生id
     * @return 实验题和学生id
     */
    LabExercise findByLabQuestionIdAndStudentId(@Param("schemeId") Long schemeId, @Param("labQuestionId") Long labQuestionId, @Param("studentId") Long studentId);
}
