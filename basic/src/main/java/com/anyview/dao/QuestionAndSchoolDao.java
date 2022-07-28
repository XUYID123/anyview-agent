package com.anyview.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author dada
 * @date 2020/11/22-10:49
 */
public interface QuestionAndSchoolDao {

    /**
     * 添加中间表内容
     * @param questionId 题目id
     * @param schoolIds 学校id
     */
    void insertRelBetweenQuestionAndSchool(@Param("questionId") Long questionId, @Param("schoolIds") List<Long> schoolIds);

    /**
     * 根据题目id删除中间表内容
     * @param questionId 题目id
     */
    void delRelBetweenQuestionAndSchoolByQid(@Param("questionId") Long questionId);
}
