package com.anyview.user.service.impl;

import com.anyview.dao.AccessControlDao;
import com.anyview.user.service.AccessControlService;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * @author junfu
 * @description
 * @date 2021/5/28 20:26
 */
@Service
@Transactional
public class AccessControlServiceImpl implements AccessControlService {
    @Autowired
    private AccessControlDao accessControlDao;

    @Override
    public Long addUrl(String url) {
        return accessControlDao.addUrl(url);
    }

    @Override
    public Long addUrlToRole(Long roleId, Long accessId) {
        return accessControlDao.addUrlToRole(roleId,accessId);
    }

    @Override
    public void updateRedis(Long roleId) {
        Set<String> urls = accessControlDao.findUrlByRoleId(roleId);
        RedisStrongUtil.sSet("access_" + roleId,urls);
    }

    @Override
    public Long findUrlId(String url) {
        return accessControlDao.findUrlId(url);
    }
}
