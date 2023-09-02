package com.anyview.user.dao;

import com.anyview.entity.AccessControl;
import com.anyview.user.dto.AccessControlDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AccessControlRoleDao {

    List<AccessControlDto> findAccess(@Param("url") String url, @Param("roleId") Long roleId);

    Integer deteleAccessControl(@Param("id") Long id);

    Integer deteleAccessControlRoleId(@Param("id") Long id);

    Integer updateAccessControl(@Param("id") Long id, @Param("url") String url, @Param("description") String description);

    List<AccessControlDto> findAccessById(@Param("accessId") Long accessId);

    Long exitAccessRoleId(@Param("accessId") Long accessId, @Param("roleId") Long roleId);

}
