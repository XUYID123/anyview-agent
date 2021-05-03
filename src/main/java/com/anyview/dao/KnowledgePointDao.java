package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface KnowledgePointDao extends BaseDao<Long, KnowledgePoint>{

	/**
	 * 	检查数据库中是否存在这个number
	 * @param number
	 * @return
	 */
	KnowledgePoint findByNumber(String number);

	List<KnowledgePoint> findKnowledgePointListByQuestionId(Long questionId);

	List<KnowledgePoint> findBySectionId(Long SectionId);

	List<KnowledgePoint> findListLikeName(Map<String,Object> map);

	Integer countRelationNum(KnowledgePoint knowledgePoint);
}
