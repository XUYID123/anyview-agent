package com.anyview.dao;

import com.anyview.entity.SchemeContentTable;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 编程题作业表内容
 * @author fzw
 */
public interface SchemeContentTableDao extends BaseDao<Long, SchemeContentTable> {
    /**
     * todo:是否还有用
     * 根据schemeName和schemeId获取作业表内容
     * @param schemeContentTable scheme
     * @return
     */
	List<SchemeContentTable> findContent(SchemeContentTable schemeContentTable);

    /**
     * 根据vid获取作业表内容表
     * @param schemeId 作业表id
     * @return 作业表内容列表
     */
    List<SchemeContentTable> getContentBySchemeId(@Param("vid") Long schemeId);

    /**
     * 根据作业表id删除编程题作业表内容
     * @param VID 作业表id
     */
	void deleteContent(Long VID);

    /**
     * 根据schemeId和编程题目id，删除schemeContent
     * @param schemeId ：
     * @param questionId ：
     */
	void deleteSchemeContentTableByVidAndPid(Long schemeId, Long questionId);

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
	 * @param parseLong
	 * @return
	 */
	List<Long> findDeletedPIDListByVID(long parseLong);


    /**
     * 更新scheme中的题目的分值
     * @param pid：题目id
     * @param vid： 作业表id
     * @param score 分值
     * @return 更新条数
     */
	Long updateByVidAndPid(
            Long pid,
            Long vid,
            Float score
    );

	/**
	 * 根据题目id或题库id查询测试数量
	 * @param questionId 题目id
	 * @param bankId 题库id
	 * @return ：
	 */
	Integer countSchemeByQuestionIdOrBankId(@Param("questionId") Long questionId,
                                            @Param("bankId") Long bankId);

	/**
	 * 获取指定作业表的题数
	 * @param schemeId 作业表id
	 * @return ：
	 */
	int getCountBySchemeId(@Param("schemeId") Long schemeId);

	/**
	 * 获取指定课程设计作业表的题数
	 * @param schemeId 作业表id
	 * @return ：
	 */
	int getCourseDesignCountBySchemeId(@Param("schemeId") Long schemeId);

	/**
	 * 获取指定学校的全部题目数目
	 * @param schoolId 指定学校id
	 * @param type 类型：0作业表题目，1测验表题目，null：全部题目
	 * @return 题目的数目
	 */
    int getCountBySchoolId(@Param("schoolId") Long schoolId, @Param("type") Integer type);

	/**
	 * 获取指定学院下的全部有课程安排的题目的题目数目
	 * @param collegeId 指定学院id
	 * @param type 类型：0作业表题目，1测验表题目，null，全部题目
	 * @return 题目的数目
	 */
	int getCountByCollegeId(@Param("collegeId") Long collegeId, @Param("type") Integer type);

	/**
	 * 获取指定实验题作业表的题数
	 * @param vid
	 * @return
	 */
	int getLabCountBySchemeId(Long vid);
}
