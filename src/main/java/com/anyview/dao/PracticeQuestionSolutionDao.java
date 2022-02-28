package com.anyview.dao;

import com.anyview.entity.PracticeQuestionSolution;
import org.apache.ibatis.annotations.Param;

/**
 * 练习题解析dao
 * @author fzw
 * @date 2021-11-02 19:40
 */
public interface PracticeQuestionSolutionDao extends BaseDao<Long, PracticeQuestionSolution> {

    /**
     * 通过练习题id获取该练习题关联的解析
     * @param practiceQuestionId 练习题id
     * @return 解析id
     */
    Long findIdByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);
}
