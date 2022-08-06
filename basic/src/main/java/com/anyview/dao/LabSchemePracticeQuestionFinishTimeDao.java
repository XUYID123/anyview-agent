package com.anyview.dao;

import com.anyview.entity.LabSchemePracticeQuestionFinishTime;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * @author fzw
 * labScheme和练习题的关联表
 * 用于添加实验题作业表中练习题的截至时间
 * 只有含有截至时间时才会有记录
 * @date 2022-08-05 21:40
 */
public interface LabSchemePracticeQuestionFinishTimeDao {

    /**
     * 批量插入
     * @param labSchemePracticeQuestionFinishTime ：
     * 给某个作业表中的实验题添加上截止时间
     */
    void insertBatch(@Param("labSchemeContentPracticeQuestions") List<LabSchemePracticeQuestionFinishTime> labSchemePracticeQuestionFinishTime);

    /**
     * 根据schemeContentId获取实验题中练习题截至时间
     * @param schemeContentId ：
     * @return ：
     */
    List<LabSchemePracticeQuestionFinishTime> findBySchemeContentId(@Param("schemeContentId") Long schemeContentId);

    /**
     * 根据练习题id删除该练习题所有截至时间
     * @param practiceQuestionId 练习题id
     * @return 删除数目
     */
    Long deleteByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据练习题id删除该练习题所有截至时间
     * @param schemeContentId 练习题id
     * @return 删除数目
     */
    Long deleteBySchemeContentId(@Param("schemeContentId") Long schemeContentId);

}
