package com.anyview.dao;

import com.anyview.entity.AccessControl;

import java.util.Set;

/**
 * @Author CZM
 * @create 2020/10/20 15:52
 *  权限控制dao
 */
public interface AccessControlDao extends BaseDao<Long, AccessControl>{

    /**
     * 根据角色id获取对应url权限
     * @param roleId
     * @return
     */
    Set<String> findUrlByRoleId(Long roleId);

    Long addUrl(String url);

    Long addUrlToRole(Long roleId, Long accessId);

    Long findUrlId(String url);
}
