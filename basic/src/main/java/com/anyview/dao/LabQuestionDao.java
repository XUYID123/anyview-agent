package com.anyview.dao;

import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * 实验题目dao
 * @author fzw
 * @date 2022-05-09 16:47
 */
public interface LabQuestionDao extends BaseDao<Long, LabQuestion> {

    /**
     * 根据题库id获取题目的基本信息
     * @param bankId 题库id
     * @return
     */
    List<LabQuestion> findSimpleLabQuestionByBankId(@Param("bankId") Long bankId);

    /**
     * 添加题目进去作业表时，题目列表查询
     * 只需要获取指定数目信息：
     *  题目id，题目名称，章节，难度，简介，题库名称
     * @param params: 作业表名称或题库名称
     * @return : 题目列表
     */
    List<LabQuestion> findByPageAnother(Map<String, Object> params);

    /**
     * 通过schemeid获取改作业表内的实验题目
     * @param schemeId  :
     * @return 该schemeId关联的实验题
     */
    List<LabQuestion> findBySchemeId(Long schemeId);

    /**
     * 根据schemeId获取scheme关联的题目
     * @param schemeId  schemeId
     * @return 实验题id
     */
    Set<Long> findIdBySchemeId(Long schemeId);

    /**
     * 获取简单实验题列表
     * @param params  :
     * @return ids
     */
    List<LabQuestion> findSimpleLabQuestionByPage(Map<String, Object> params);

    /**
     * 通过实验题id获取公开级别
     * @param id ：实验题id
     * @return :公开级别
     */
    Integer findPublicLevelById(Long id);


    /**
     * 根据作业表名称和题目名称获取题目列表
     * 在获取编程作业表的题目列表中用到
     * @param params schemeId 和 questionName
     * @return :
     */
    List<LabQuestion> findBySchemeIdAndQuestionName(Map<String, Object> params);


    /**
     * 获取某个作业表关联的所有题目的数目
     * 这里的problemtable的Enabled = 0；
     * @param schemeId 作业表id
     * @return 题目数量
     */
    Long findQuestionCountBySchemeId(Long schemeId);

    /**
     * 根据学生做题数据id获取题目文件内容xml
     * @param exerciseId exerciseId
     * @return 题目文件的xml
     */
    String findQuestionContentByExerciseId(Long exerciseId);

    /**
     * 根据学生做题数据id获取题目类型
     * @param exerciseId exerciseId
     * @return 题目类型
     */
    Integer findLanguageByExerciseId(Long exerciseId);

    /**
     * 根据题库id获取该题库广联的所有题目
     * @param questionBankId 题库id
     * @return 所有题目id
     */
    List<Long> findIdByBankId(Long questionBankId);

    /**
     * 获取学生做题信息的题目语言
     * @param labExerciseId labExerciseId
     * @return 语言类型
     */
    int getQuestionLanguageByExerciseId(@Param("exerciseId") long labExerciseId);
}
