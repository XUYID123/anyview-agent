package com.anyview.dao;

import com.anyview.entity.AccessControl;

import java.util.List;
import java.util.Set;

/**
 * @Author CZM
 * @create 2020/10/20 15:52
 * 权限控制dao
 */
public interface AccessControlDao extends BaseDao<Long, AccessControl> {

    /**
     * 根据角色id获取对应数据库的url权限
     *
     * @param roleId 角色id
     * @return 返回数据库的url权限
     */
    Set<String> findUrlByRoleId(Long roleId);

    /**
     * 添加一个权限到权限表
     *
     * @param url         权限
     * @param description 权限描述
     * @return 返回数据库数据改变行数
     */
    Long addUrl(String url, String description);

    /**
     * 赋予某个角色某种权限
     *
     * @param roleId   角色id
     * @param accessId 权限id
     * @return 返回数据库数据改变行数
     */
    Long addUrlToRole(Long roleId, Long accessId);

    /**
     * 通过权限url查询权限id
     *
     * @param url 权限url
     * @return 返回权限id
     */
    Long findUrlId(String url);

    /**
     * 查询access_control表的全部数据
     *
     * @return AccessControl对象集合
     */
    List<AccessControl> listAccess();
}
