package com.anyview.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author dada
 * @date 2020/11/21-9:54
 */
public interface SchemeAndSchoolDao {

    /**
     * 删除所有对应id的题库与大学的关系
     * @param VID
     */
    void deleteRelBetweenSchemeAndSchools(@Param("VID") Long VID);

    void insertRelBetweenSchemeAndSchools(@Param("VID") Long VID, @Param("ids") List<Long> ids);
}
