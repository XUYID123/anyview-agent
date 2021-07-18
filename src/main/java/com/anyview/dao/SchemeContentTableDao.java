package com.anyview.dao;

import com.anyview.entity.SchemeContentTable;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SchemeContentTableDao extends BaseDao<Long, SchemeContentTable> {

	List<SchemeContentTable> findContent(SchemeContentTable schemeContentTable);

	void deleteContent(Long VID);
	void deleteSchemeContentTableByVidAndPid(Long schemeId,Long questionId);
	List<SchemeContentTable> getSchemeContentList(
			@Param("Vid") int Vid,
			@Param("Pid") int Pid
	);

	List<SchemeContentTable> findByVID(
			@Param("VID") long VID,
			@Param("sortPropertyName") String s,
			@Param("sortRule") String r
	);

	int updateScoreById(
			@Param("id") int id,
			@Param("score") float score
	);

	List<Long> findPIDListByVID(long VID);

	List<SchemeContentTable> findByVidClean(@Param("VID") long VID);

	void deleteSchemeContentTableByVid(long vId);

	/**
	 * 查询已经删除了的题目的id
	 *
	 * @param parseLong
	 *
	 * @return
	 */
	List<Long> findDeletedPIDListByVID(long parseLong);

	//根据vid获取作业表内容表
	List<SchemeContentTable> getContentBySchemeId(@Param("vid") Long schemeId);

	Long updateByVidAndPid(
			Long pid,
			Long vid,
			Float score
	);

	/**
	 * 根据题目id或题库id查询测试数量
	 * @param questionId 题目id
	 * @param bankId 题库id
	 * @return
	 */
	Integer countSchemeByQuestionIdOrBankId(@Param("questionId") Long questionId,
										   @Param("bankId") Long bankId);

	/**
	 * 获取指定作业表的题数
	 * @param schemeId 作业表id
	 * @return
	 */
	int getCountBySchemeId(@Param("schemeId") Long schemeId);
}
