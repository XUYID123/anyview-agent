package com.anyview.dao;

import com.anyview.entity.LabPracticeContent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-10 14:17
 **/
public interface LabPracticeContentDao {

    /**
     * 批量插入
     * @param labPracticeContents 练习题内容
     */
    void insertBatch(@Param("labPracticeContents") List<LabPracticeContent> labPracticeContents);

    /**
     * 根据练习题id进行更新
     * @param labPracticeContent 练习题内容
     */
    void update(@Param("labPracticeContent") LabPracticeContent labPracticeContent);

    /**
     * 根据主键查找
     * @param id id
     * @return 练习题内容
     */
    LabPracticeContent find(@Param("id") Long id);

    /**
     * 查找实验练习题内容
     * @param practiceQuestionId 练习题id
     * @param labQuestionId      实验题题目id
     * @return 练习题内容
     */
    LabPracticeContent findByPracticeQuestionIdAndLabQuestionId(@Param("practiceQuestionId") Long practiceQuestionId,
                                                                @Param("labQuestionId") Long labQuestionId);

    /**
     * 查找一道实验题的所有练习题内容
     * @param labQuestionId 实验题题目id
     * @return 练习题内容集合
     */
    List<LabPracticeContent> findByLabQuestionId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 获取实验练习题内容
     * 调用此接口的前提是保证了practiceQuestion - labPracticeContent 是唯一关联的
     * @param practiceQuestionId 实验练习题id
     * @return 练习题内容
     */
    LabPracticeContent findByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 删除关系
     * @param labQuestionId 实验题id
     * @return 删除数目
     */
    Integer deleteByLabQuestionId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 根据实验题id和练习题id获取
     * @param labQuestionId 实验题id
     * @param practiceQuestionId 练习题id
     * @return 删除实验题和练习题关系
     */
    Integer deleteByLabQuestionIdAndPracticeQuestionId(@Param("labQuestionId") Long labQuestionId, @Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 检查是否包含该练习题
     * @param schemeIds  作业表id集合
     * @param questionId 练习题id
     * @return 0-否
     */
    Integer checkIfHasQuestion(@Param("schemeIds") List<Long> schemeIds, @Param("questionId") Long questionId);

}
