package com.anyview.gateway.service.impl;

import com.anyview.constants.RedisKeys;
import com.anyview.dao.AccessControlDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.gateway.service.AccessControlService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * @Author CZM
 * @create 2020/10/20 16:35
 */
@Service
public class AccessControlServiceImpl extends BaseServiceImpl<Long, AccessControl> implements AccessControlService {
    @Resource
    private AccessControlDao accessControlDao;

    @Resource
    private RedisTemplate<Object, Object> redisTemplate;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = accessControlDao;
    }

    @Override
    public Set<String> findUrlByRoleId(Long roleId) {

        Set<String> accessSet;
        Object object = redisTemplate.opsForValue().get("access_" + roleId);
        if (object == null) {
        // 直接修改权限在这 if (true){
            accessSet = accessControlDao.findUrlByRoleId(roleId);
            redisTemplate.opsForValue().set("access_" + roleId, accessSet,5L, TimeUnit.MINUTES); //设置过期时间为五分钟
        } else {
            accessSet = (Set<String>) object;
        }
        return accessSet;
    }

    @Override
    public boolean hadAccess(Long roleId, String path) {
        Set<String> urlByRoleId = this.findUrlByRoleId(roleId);
        for (String url : urlByRoleId) {
            if (Pattern.matches(url, path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hadApiAccess(Long roleId, String path) {
        Set<String> apiAccessSet = this.findUrlByRoleId(roleId);
        for (String apiAccess : apiAccessSet) {
            if (path.startsWith(apiAccess)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isCurrentUser(UserInfo user, Long lastLoginTime) {
        return Objects.equals(lastLoginTime, redisTemplate.opsForHash().get(RedisKeys.LOGIN_DATE_HASH_KEY, RedisKeys.getRedisHashKey(user)));
    }
}
