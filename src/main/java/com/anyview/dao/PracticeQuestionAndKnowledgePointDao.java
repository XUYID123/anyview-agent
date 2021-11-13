package com.anyview.dao;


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
    int delete(Long practiceQuestionId, Long knowledgePointId);


    /**
     *  添加一个练习题-知识点关系
     * @param practiceQuestionId:
     * @param knowledgePointId:
     * @return :
     */
    int insert(Long practiceQuestionId, Long knowledgePointId);
}
