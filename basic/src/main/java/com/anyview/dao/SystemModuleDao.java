package com.anyview.dao;

import com.anyview.entity.SystemModule;

import java.util.List;

public interface SystemModuleDao{

	/**
	 * 	根据用户角色权限,查找能够使用的模块
	 * @param roleId
	 * @return
	 */
	List<SystemModule> findByRoleId(Long roleId);

}
