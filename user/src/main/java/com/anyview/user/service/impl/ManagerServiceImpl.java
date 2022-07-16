package com.anyview.user.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.ManagerDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Manager;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.ManagerService;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.provider.PropertyProvider;
import com.anyview.user.utils.RedisUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.Objects;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class ManagerServiceImpl extends BaseServiceImpl<Long, Manager> implements ManagerService {

	@Autowired
	private ManagerDao managerDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = managerDao;
	}

	@Override
	public Long insert(Manager entity) {
		// 先插入 , 生成自增主键
		Long insert = super.insert(entity);
		// 设置初始密码
		entity.setPasswordByEncryption(PropertyProvider.managerDefaultPassword);
		// 更新
		update(entity);

		return insert;
	}

	@Override
	public ResultDto<?> resetPassword(Long[] ids) throws Exception {
		return ApplicationHelper.resetPassword(ids, EnumConstants.authorityEnum.superManager.getValue());
	}

	@Override
	public ResultDto<?> insert(
			Manager manager,
			boolean useDefaultPassword
	) throws Exception {

		return insert(manager) > 0 ? ApplicationHelper.resetManagerPassword(Objects.requireNonNull(manager.getId()), useDefaultPassword) : ResultDto.buildSimpleErrorMessage("添加失败");
	}
}
