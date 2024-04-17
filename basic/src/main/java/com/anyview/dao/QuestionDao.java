package com.anyview.dao;

import com.anyview.dto.UserInfo;
import com.anyview.dto.WorktableQuestion;
import com.anyview.entity.Question;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 题目管理 - Dao
 *
 * @author pyc
 */
public interface QuestionDao extends BaseDao<Long, Question>{

	/**
	 * 根据题库id获取题目的基本信息
	 * @param bankId 题库id
	 * @return
	 */
	List<Question> findSimpleQuestionByBankId(@Param("bankId") Long bankId);
	/**
	 * 根据题库id删除题目
	 * @param bankId 题库id
	 * @return 删除数量
	 */
	Long deleteByBankId(@Param("bankId") Long bankId);

	/**
	 * 根据题库id找题目List
	 * @param bankId :
	 * @return :
	 */
	List<Question> findByBankId(Long bankId);

	/**
	 * 根据作业表id找题目List
	 * @param schemeId :
	 * @return :
	 */
	List<Question> findBySchemeId(Long schemeId);

    /**
     * 获取某个作业表关联的所有题目的数目
     * 这里的problemtable的Enabled = 0；
     * @param schemeId 作业表id
     * @return 题目数量
     */
    Long findQuestionCountBySchemeId(Long schemeId);

	/**
	 * 根据主键pk找content字段
	 * @param pk :题目id
	 * @return 返回content字段内容
	 */
	String findContentById(Long pk);

	/**
	 * 根据主键pk找subject字段
	 * @param pk :题目id
	 * @return 返回subject字段内容
	 */
	String findSubjectById(Long pk);

	/**
	 * 只查出 题目ID，题目名称 ，简介，分数，
	 * 目前用于测验状态页面题目
	 * @param vId
	 * @return
	 */
	List<WorktableQuestion> findByWorkingTableVid(Long vId);

    /**
     * 根据知识点id来获取该知识点所关联的题目的列表
     * @param user user用于题目是否对用户公开
     * @param knowledgePointId :知识点id
     * @return :
     */
	List<Question> listByKnowledgePointId(@Param("user") UserInfo user, @Param("knowledgePointId") Long knowledgePointId);

    /**
     * 添加题目进去作业表时，题目列表查询
     * 只需要获取指定数目信息：
     *  题目id，题目名称，章节，难度，简介，题库名称
     * @param params: 作业表名称或题库名称
     * @return : 题目列表
     */
	List<Question> findByPageAnother(Map<String, Object> params);

    /**
     * 根据题目id获取pContent
     * @param pid 题目id
     * @return pcontent为xml
     */
	String getPContent(Integer pid);

	String selectPContentById(int pid);

	Question getById(Long id);

    List<Question> simpleFindByIds(List<Long> ids);

    /**
     * 根据作业表名称和题目名称获取题目列表
     * 在获取编程作业表的题目列表中用到
     * @param params schemeId 和 questionName
     * @return :
     */
	List<Question> findBySchemeIdAndQuestionName(Map<String, Object> params);

	/**
	 * 根据作业表id和关键字模糊查询
	 * @param schemeId 作业表id
	 * @param search 模糊查询：题目编号，题目简介
	 * @return 题目列表
	 */
	List<Question> findListBySchemeId(@Param("schemeId") Long schemeId, @Param("search") String search);


	/**
	 * 获取题目所属的题库
	 * @param pid
	 * @return
	 */
	Integer getLidByPid(Integer pid);

	Integer getLidByPidMaster(Integer pid);

	/**
	 * 获取所有的题目
	 * @return
	 */
	List<Integer> getAllPid();

	/**
	 * 获去exercise对应的pid所属的题目类型;0编程，1填空，2改错，3例题，4简单题
	 * @param pid
	 * @return
	 */
	int getProblemKind(@Param("pid") Long pid);

	int getProblemKindMaster(@Param("pid") Long pid);

    /**
     * 通过学生做题信息id获取该题目的原始模板
     * @param exerciseId 学生做题信息id
     * @return :
     */
	String getStudentAnswerTemplateByExerciseId(@Param("exerciseId") Long exerciseId);

	/**
	 * 获取学生做题信息的题目语言
	 * @param exerciseId exerciseId
	 * @return 语言类型
	 */
	int getQuestionLanguageByExerciseId(@Param("exerciseId") int exerciseId);


	/**
	 *
	 * @param Lid
	 * @param chapter
	 * @return
	 */
    List<String> getQuestionName(@Param("Lid")Integer Lid, @Param("chapter") Integer chapter );

	/**
	 *
	 * @param Lid
	 * @return
	 */
	String getOneQuestionName(@Param("Lid")Integer Lid);

}
