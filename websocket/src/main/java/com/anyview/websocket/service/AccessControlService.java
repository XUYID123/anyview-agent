package com.anyview.websocket.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.service.BaseService;

/**
 * @Author CZM
 * @create 2020/10/20 16:32
 */
public interface AccessControlService extends BaseService<Long, AccessControl> {


    /**
     * 通过对比lastLoginTime和缓存在redis里用户最后登陆时间来判断token是否失效
     * @param user 获取缓存在redis里用户最后登陆时间
     * @param lastLoginTime 从token中换取的最后登陆时间（签名时间）
     * @return
     */
    boolean isCurrentUser(UserInfo user, Long lastLoginTime);
}
