package com.anyview.websocket.service;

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

    /**
     * 查找所有超管id
     * @return 超管id集合
     */
    List<Long> findAllSuperAdminIds();

}
