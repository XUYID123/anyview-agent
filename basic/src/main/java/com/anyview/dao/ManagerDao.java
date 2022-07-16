package com.anyview.dao;

import com.anyview.entity.Manager;
import org.apache.ibatis.annotations.Param;

import java.util.List;


public interface ManagerDao extends BaseDao<Long, Manager> {

    /**
     * 根据班级id查询管理员id集合
     * @param classId 班级id
     * @param term 当前学期
     * @return 管理员id集合
     */
    List<Long> findByClassId(@Param("classId") Long classId, @Param("term") String term);

    /**
     * 查找所有超管id集合
     * @return 超管id集合
     */
    List<Long> findSuperAdminIds();

    /**
     * 根据校级管理员id来获取它所关联的学校
     * @param managerId :
     * @return ：
     */
    Long findSchoolIdByManagerId(Long managerId);
}
