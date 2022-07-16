package com.anyview.user.service.impl;

import com.anyview.dao.SystemSchoolDao;
import com.anyview.entity.SystemSchool;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.SystemSchoolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;

/**
 * @author pyc
 * @date 2020/10/26 13:52
 */
@Service
@Transactional
public class SystemSchoolServiceImpl extends BaseServiceImpl<Long, SystemSchool> implements SystemSchoolService {

	@Autowired
	private SystemSchoolDao systemSchoolDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = systemSchoolDao;
	}
}
