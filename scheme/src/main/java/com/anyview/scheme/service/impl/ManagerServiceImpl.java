package com.anyview.scheme.service.impl;

import com.anyview.dao.ManagerDao;
import com.anyview.entity.Manager;
import com.anyview.scheme.service.ManagerService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

@Service
@Transactional
public class ManagerServiceImpl extends BaseServiceImpl<Long, Manager> implements ManagerService {

	@Resource
	private ManagerDao managerDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = managerDao;
	}
}
