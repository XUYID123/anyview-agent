package com.anyview.dao;

import com.anyview.entity.PracticeQuestionSolution;

/**
 * 练习题解析dao
 * @author fzw
 * @date 2021-11-02 19:40
 */
public interface PracticeQuestionSolutionDao extends BaseDao<Long, PracticeQuestionSolution> {

    /**
     * 根据练习题来删除该练习题所对应的答案
     * @param practiceQuestionId :
     * @return :
     */
    int deleteByPracticeQuestionId(Long practiceQuestionId);
}
