package com.anyview.user.service.impl;

import com.anyview.dao.AccessControlDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.AccessControl;
import com.anyview.user.bo.AddAccessBo;
import com.anyview.user.service.AccessControlService;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author junfu
 * @description
 * @date 2021/5/28 20:26
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class AccessControlServiceImpl implements AccessControlService {
    @Resource
    private AccessControlDao accessControlDao;

    @Override
    public Long addUrl(String url, String description) {
        return accessControlDao.addUrl(url, description);
    }

    @Override
    public Long addUrlToRole(Long roleId, Long accessId) {
        return accessControlDao.addUrlToRole(roleId, accessId);
    }

    @Override
    public Long findUrlId(String url) {
        return accessControlDao.findUrlId(url);
    }

    @Override
    public ResultDto<?> addAccessToRoles(AddAccessBo addAccessBo) {
        //新权限已经存在数据库，不能在添加了
        if (findUrlId(addAccessBo.getUrl()) != null) {
            return ResultDto.buildSimpleErrorMessage("该权限已经存在数据库，无法重复添加");
        }
        //添加新权限到access_controller表
        addUrl(addAccessBo.getUrl(), addAccessBo.getDescription());
        //找到刚刚添加的权限id
        Long accessId = findUrlId(addAccessBo.getUrl());
        addAccessBo.getRoleIds().forEach(roleId -> {
            //赋予这些角色新权限
            if (addUrlToRole(roleId, accessId) > 0) {
                RedisStrongUtil.del("access_" + roleId);
            }
        });
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<List<AccessControl>> listAccess() {
        return ResultDto.buildSuccessData(accessControlDao.listAccess());
    }
}
