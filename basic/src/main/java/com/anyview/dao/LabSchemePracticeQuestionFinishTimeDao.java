package com.anyview.dao;

import com.anyview.entity.LabSchemePracticeQuestionFinishTime;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author fzw
 * labScheme和练习题的关联表
 * 用于添加实验题作业表中练习题的截止时间
 * 只有含有截止时间时才会有记录
 * @date 2022-08-05 21:40
 */
public interface LabSchemePracticeQuestionFinishTimeDao {

    /**
     * 批量插入
     *
     * @param labSchemePracticeQuestionFinishTimes 给某个作业表中的实验题添加上截止时间
     */
    void insertBatch(@Param("labSchemePracticeQuestionFinishTimes") List<LabSchemePracticeQuestionFinishTime> labSchemePracticeQuestionFinishTimes);

    /**
     * 给一个练习题设置截止时间
     *
     * @param labSchemePracticeQuestionFinishTime 截止时间
     */
     Integer insert(@Param("labSchemePracticeQuestionFinishTime") LabSchemePracticeQuestionFinishTime labSchemePracticeQuestionFinishTime);

    /**
     * 根据练习题id删除该练习题所有截止时间
     *
     * @param practiceQuestionId 练习题id
     * @return 删除数目
     */
    Long deleteByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 获取一个实验题所有练习题的截止时间
     *
     * @param schemeId      作业表id
     * @param labQuestionId 实验题题目id
     * @return 截止时间数组
     */
    List<LabSchemePracticeQuestionFinishTime> findBySchemeIdAndLabQuestionId(@Param("schemeId") Long schemeId,
                                                                             @Param("labQuestionId") Long labQuestionId);

    /**
     * 获取一个练习题的截止时间
     *
     * @param schemeId           作业表id
     * @param practiceQuestionId 练习题题目id
     * @return 截止时间
     */
    LabSchemePracticeQuestionFinishTime findBySchemeIdAndPracticeQuestionId(@Param("schemeId") Long schemeId,
                                                                            @Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据练习题id删除该练习题所有截止时间
     *
     * @param schemeId      作业表id
     * @param labQuestionId 实验题题目id
     * @return 删除数目
     */
    Long deleteBySchemeIdAndLabQuestionId(@Param("schemeId") Long schemeId, @Param("labQuestionId") Long labQuestionId);


    /**
     * 删除某一个实验题在莫一个作业表中的所有练习题的截止时间
     *
     * @param schemeId           作业表id
     * @param practiceQuestionId 练习题id
     */
    Integer deleteBySchemeIdAndPracticeQuestionId(@Param("schemeId") Long schemeId,
                                               @Param("practiceQuestionId") Long practiceQuestionId);

}
