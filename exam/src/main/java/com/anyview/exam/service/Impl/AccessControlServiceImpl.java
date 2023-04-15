package com.anyview.exam.service.Impl;

import com.anyview.constants.RedisKeys;
import com.anyview.dao.AccessControlDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.AccessControl;
import com.anyview.exam.service.AccessControlService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * @Author CZM
 * @create 2020/10/20 16:35
 */
@Service
public class AccessControlServiceImpl extends BaseServiceImpl<Long, AccessControl> implements AccessControlService {

    @Autowired
    private AccessControlDao accessControlDao;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = accessControlDao;
    }

    @Override
    public Set<String> findUrlByRoleId(Long roleId) {

        Set<String> accessSet = null;
        Object object = redisTemplate.opsForValue().get("access_" + roleId);
        if (object == null){
            accessSet = accessControlDao.findUrlByRoleId(roleId);
            redisTemplate.opsForValue().set("access_"+roleId, accessSet);
        } else {
            accessSet = (Set<String>)object;
        }
        return accessSet;
    }

    @Override
    public boolean hadAccess(Long roleId, String path) {
        Set<String> urlByRoleId = this.findUrlByRoleId(roleId);
        for(String url: urlByRoleId) {
            if(Pattern.matches(url, path)) {
                return true;
            }
        }
        return false;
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
