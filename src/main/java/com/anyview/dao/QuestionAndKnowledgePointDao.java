package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.QuestionAndKnowledgePoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题目-知识点关系表dao
 *
 * @author panyicheng
 */
public interface QuestionAndKnowledgePointDao extends BaseDao<Long,QuestionAndKnowledgePoint>{

	String PROBLEM_ID = "problemId";

	/**
	 * 使用replace into语句进行插入
	 *
	 * @param qakp
	 */
//	void replaceInto(QuestionAndKnowledgePoint qakp);


	List<Long> findByPidExcludeSelectedKids(
			@Param("pid") Long pid,
			@Param("selectedKpList") List<KnowledgePoint> selectedKnowledgePonitList
	);

	/**
	 * 删除掉题目pid关联的所有知识点
	 *
	 * @param pid
	 */
	void deleteByPid(long pid);
}
