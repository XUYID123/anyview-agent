package com.anyview.gateway.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.service.BaseService;

import java.util.Set;

/**
 * @Author CZM
 * @create 2020/10/20 16:32
 */
public interface AccessControlService extends BaseService<Long, AccessControl> {
    /**
     * 通过roleId获取这个角色具有的接口权限列表
     *
     * @param roleId 角色id
     * @return 返回权限列表
     */
    Set<String> findUrlByRoleId(Long roleId);

    /**
     * 判断角色是否满足正则匹配的权限权限
     *
     * @param roleId 角色id
     * @param path   权限路径
     * @return 返回判断结果
     */
    boolean hadAccess(Long roleId, String path);

    /**
     * 判断角色是否具有具体到某个接口的权限
     *
     * @param roleId 角色id
     * @param path   权限路径
     * @return 返回判断结果
     */
    boolean hadApiAccess(Long roleId, String path);

    /**
     * 判断是否为当前用户
     *
     * @param user          user
     * @param lastLoginTime 最后登录时间
     * @return 返回判断结果
     */
    boolean isCurrentUser(UserInfo user, Long lastLoginTime);

}
