package com.anyview.dao;


import com.anyview.entity.School;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SchoolDao extends BaseDao<Long, School> {
    /**
     * 通过题库id获取公开的学校
     * @param questionBankId 题库id
     * @return 学校列表 只获取id和学校名称
     */
    List<String> findSchoolsNameByQuestionBankId(@Param("questionBankId") Long questionBankId);

    /**
     * 通过题库id获取公开的学校
     * @param questionId 题目id
     * @return 学校列表 只获取id和学校名称
     */
    List<String> findSchoolsNameByQuestionId(@Param("questionId") Long questionId);


    /**
     * 获取学校总个数
     * @return
     */
    Integer countAllSchools();

    /**
     * 根据课程id查询学校id
     * @param courseId
     * @return
     */
    Long findSchoolIdbyCourseId(Long courseId);
}
