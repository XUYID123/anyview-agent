package com.anyview.dao;


/**
 * 题库和学校的联表
 *  @author fzw
 * @date 2021-11-02 19:13
 */
public interface PracticeQuestionBankAndSchoolDao {


    /**
     * 删除一个练习题库-学校关系
     * @param practiceQuestionId:
     * @param schoolId:
     * @return :
     */
    int delete(Long practiceQuestionId, Long schoolId);


    /**
     * 根据练习题id删除与之相关的练习题-学校关系
     * @param practiceQuestionId:
     * @return :
     */
    int deleteByPracticeQuestionId(Long practiceQuestionId);

    /**
     * 添加一个练习题库-学校关系
     * @param practiceQuestionId:
     * @param schoolId:
     * @return :
     */
    int insert(Long practiceQuestionId, Long schoolId);
}
