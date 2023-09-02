package com.anyview.user.service.impl;

import com.anyview.dao.AccessControlDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.AccessControl;
import com.anyview.user.bo.AddAccessBo;
import com.anyview.user.dao.AccessControlRoleDao;
import com.anyview.user.dto.AccessControlDto;
import com.anyview.user.service.AccessControlService;
import com.anyview.user.utils.RedisStrongUtil;
import lombok.val;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    @Resource
    private AccessControlRoleDao accessControlRoleDao;

    @Override
    public Long addUrl(String url, String description) {
        return accessControlDao.addUrl(url, description);
    }

    @Override
    public Long addUrlToRole(Long roleId, Long accessId) {
        if (accessControlRoleDao.exitAccessRoleId(accessId,roleId) == null) {
            return accessControlDao.addUrlToRole(roleId, accessId);
        }else {
            return 0L;
        }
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

    @Override
    public List<AddAccessBo> listAccessControlRole(String url, Long roleId) {
        List<AccessControlDto> accessList = accessControlRoleDao.findAccess(url, null);
        Map<Long, List<AccessControlDto>> accessMap = accessList.stream().collect(Collectors.groupingBy(AccessControlDto::getAccessId));
        Set<Long> accessIdList;
        if (roleId!=null){
            accessIdList = accessList.stream().filter(accessControlDto -> roleId.equals(accessControlDto.getRoleId())).map(AccessControlDto::getAccessId).collect(Collectors.toSet());
        }else {
            accessIdList = accessMap.keySet();
        }
        List<AddAccessBo> resultList = new ArrayList<>();
        for (Long accessId :
                accessIdList) {
            List<AccessControlDto> accessControlDtos = accessMap.get(accessId);
            List<Long> roleIds = new ArrayList<>();
            if (accessControlDtos.get(0).getAccessControlRoleId() != null) {
                for (AccessControlDto accessControlDto :
                        accessControlDtos) {
                    roleIds.add(accessControlDto.getRoleId());
                }
            }
            resultList.add(new AddAccessBo(accessId, accessControlDtos.get(0).getUrl(), accessControlDtos.get(0).getDescription(), roleIds));
        }
        return resultList;
    }

    @Override
    public Integer deleteAccess(Long accessId, Long roleId) {
        List<AccessControlDto> accessList = accessControlRoleDao.findAccessById(accessId);
        if (accessList.size() == 0) {
            return 0;
        }
        if (accessList.get(0).getAccessControlRoleId() != null) {
            accessList.forEach(accessControlDto -> {
                if (roleId == null || roleId.equals(accessControlDto.getRoleId())) {
                    accessControlRoleDao.deteleAccessControlRoleId(accessControlDto.getAccessControlRoleId());
                    RedisStrongUtil.del("access_" + accessControlDto.getRoleId());
                }
            });
        }
        if (roleId == null) {
            accessControlRoleDao.deteleAccessControl(accessId);
        }
        return 1;
    }

    @Override
    public Integer updateAccess(AddAccessBo addAccessBo) {
        List<AccessControlDto> accessList = accessControlRoleDao.findAccessById(addAccessBo.getAccessId());
        accessControlRoleDao.updateAccessControl(addAccessBo.getAccessId(), addAccessBo.getUrl(), addAccessBo.getDescription());
        List<Long> roleIds = addAccessBo.getRoleIds();
        List<Long> exitRoleIds = new ArrayList<>();
        accessList.forEach(access->{
            exitRoleIds.add(access.getRoleId());
            if (!roleIds.contains(access.getRoleId())){
                accessControlRoleDao.deteleAccessControlRoleId(access.getAccessControlRoleId());
            }
        });
        roleIds.forEach(id->{
            if (!exitRoleIds.contains(id)){
                accessControlDao.addUrlToRole(id,addAccessBo.getAccessId());
            }
        });
        return 1;
    }
}
