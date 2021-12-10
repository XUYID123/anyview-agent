package com.anyview.dao;


import com.anyview.entity.KnowledgePoint;

import java.util.List;

/**
 * 练习题和知识关联的dao
 * @author fzw
 * @date 2021-11-02 19:25
 */
public interface PracticeQuestionAndKnowledgePointDao {


    /**
     * 删除一个练习题-知识点关系
     * @param practiceQuestionId :
     * @param knowledgePointId :
     * @return :
     */
    int delete(Long practiceQuestionId, Long knowledgePointId, Float weight);

    /**
     * 根据练习题id来删除关系
     * @param practiceQuestionId:
     * @return :
     */
    int deleteByPracticeQuestionId(Long practiceQuestionId);

    /**
     *  添加一个练习题-知识点关系
     * @param practiceQuestionId:
     * @param knowledgePointId:
     * @return :
     */
    int insert(Long practiceQuestionId, Long knowledgePointId);

    /**
     * 添加多个关系
     * @param practiceQuestionId:
     * @param knowledgePoints:
     * @return :
     */
    int insertList(Long practiceQuestionId, List<KnowledgePoint> knowledgePoints);


}
