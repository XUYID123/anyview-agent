package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Manager;
import com.anyview.service.BaseService;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface ManagerService extends BaseService<Long, Manager> {

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return
	 * @throws Exception
	 */
	ResultDto<?> resetPassword(Long[] ids) throws Exception;

	/**
	 * @param manager            管理员实体(一些基本信息)
	 * @param useDefaultPassword 是否使用初始密码
	 * @return
	 */
	ResultDto<?> insert(
			Manager manager,
			boolean useDefaultPassword
	) throws Exception;
}
