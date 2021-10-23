package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.QuestionAndKnowledgePoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题目-知识点关系表dao
 * @author panyicheng fzw
 */
public interface QuestionAndKnowledgePointDao extends BaseDao<Long,QuestionAndKnowledgePoint>{


    /**
     * 获取知识点的引用数量
     * 这个一般用于统计知识点所关联的题目数目
     * @param knowledgePointId knowledgePoint
     * @return 该知识点所关联的题目数目
     */
    Integer countRelationNum(Long knowledgePointId);

	/**
	 * 删除掉题目pid关联的所有知识点
	 * @param pid pid
	 */
	void deleteByPid(long pid);

    /**
     * 通过questionId来获取知识点id
     * @param questionId questionId
     */
	void findKnowledgePointIdByQuestionId(Long questionId);
}
