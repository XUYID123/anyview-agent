package com.anyview.websocket.service.Impl;

import com.anyview.constants.RedisKeys;
import com.anyview.dao.AccessControlDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.AccessControlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Objects;

/**
 * @Author CZM
 * @create 2020/10/20 16:35
 */
@Service
public class AccessControlServiceImpl extends BaseServiceImpl<Long, AccessControl> implements AccessControlService {

    @Resource
    private AccessControlDao accessControlDao;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = accessControlDao;
    }

    /**
     * 通过对比lastLoginTime和缓存在redis里用户最后登陆时间来判断token是否失效
     * @param user 获取缓存在redis里用户最后登陆时间
     * @param lastLoginTime 从token中换取的最后登陆时间（签名时间）
     * @return
     */
    @Override
    public boolean isCurrentUser(UserInfo user, Long lastLoginTime) {
        return Objects.equals(lastLoginTime, redisTemplate.opsForHash().get(RedisKeys.LOGIN_DATE_HASH_KEY, RedisKeys.getRedisHashKey(user)));
    }
}
