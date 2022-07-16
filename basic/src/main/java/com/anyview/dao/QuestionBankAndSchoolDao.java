package com.anyview.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author dada
 * @date 2020/11/21-9:54
 */
public interface QuestionBankAndSchoolDao {

    /**
     * 删除所有对应id的题库与大学的关系
     * @param bankId
     */
    void deleteRelBetweenBankAndSchools(@Param("bankId") Long bankId);

    void insertRelBetweenBankAndSchools(@Param("bankId") Long bankId, @Param("ids") List<Long> ids);
}
