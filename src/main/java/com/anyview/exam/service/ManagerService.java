package com.anyview.exam.service;

import com.anyview.entity.Manager;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author CZM
 * @create 2021/1/23
 */
public interface ManagerService extends BaseService<Long, Manager> {

    /**
     * 根据班级id查询管理员id
     * @param classId 班级id集合
     * @return 管理员id
     */
    List<Long> findByClassId(Long classId);

}
