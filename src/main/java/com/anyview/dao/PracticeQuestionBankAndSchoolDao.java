package com.anyview.dao;


import java.util.List;

/**
 * 题库和学校的联表
 *  @author fzw
 * @date 2021-11-02 19:13
 */
public interface PracticeQuestionBankAndSchoolDao {


    /**
     * 删除一个练习题库-学校关系
     * @param practiceQuestionBankId:
     * @param schoolId:
     * @return :
     */
    int delete(Long practiceQuestionBankId, Long schoolId);


    /**
     * 根据练习题库id删除与之相关的练习题库-学校关系
     * @param practiceQuestionBankId:
     * @return :
     */
    int deleteByPracticeQuestionBankId(Long practiceQuestionBankId);

    /**
     * 添加一个练习题库-学校关系
     * @param practiceQuestionBankId:
     * @param schoolId:
     * @return :
     */
    int insert(Long practiceQuestionBankId, Long schoolId);

    /**
     * 添加多个练习题库-学校关系
     * @param practiceQuestionBankId :
     * @param schoolIds :
     * @return :
     */
    int inserts(Long practiceQuestionBankId, List<Long> schoolIds);

    /**
     * 根据练习题id来获取对该练习题公开的学校名称
     * @param practiceQuestionBankId :
     * @return :
     */
    List<String> getNameByPracticeQuestionBankId(Long practiceQuestionBankId);
}
