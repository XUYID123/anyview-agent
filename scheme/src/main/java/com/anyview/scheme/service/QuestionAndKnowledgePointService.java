package com.anyview.scheme.service;


import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.QuestionAndKnowledgePoint;
import com.anyview.service.BaseService;

import java.util.List;

public interface QuestionAndKnowledgePointService extends BaseService<Long, QuestionAndKnowledgePoint> {

	/**
	 * 	根据题目id主键删除掉所有关系
	 * @param pid
	 */
	void deleteByPid(long pid);

//	List<QuestionAndKnowledgePoint> findListByKid(Long kid);
}
