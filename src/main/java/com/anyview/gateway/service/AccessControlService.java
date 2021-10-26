package com.anyview.gateway.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.service.BaseService;

import java.util.Date;
import java.util.Set;

/**
 * @Author CZM
 * @create 2020/10/20 16:32
 */
public interface AccessControlService extends BaseService<Long, AccessControl> {

    Set<String>  findUrlByRoleId(Long roleId);

    boolean hadAccess(Long roleId, String path);

    boolean isCurrentUser(UserInfo user,  Long lastLoginTime);

}
