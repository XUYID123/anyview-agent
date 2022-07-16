package com.anyview.user.service.impl;

import com.anyview.dao.SchemeDao;
import com.anyview.entity.Scheme;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.SchemeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * 只用了findByCourseId
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

	@Autowired
	private SchemeDao schemeDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = schemeDao;
	}

	@Override
	public List<Scheme> findByCourseId(Long courseId) {
		return findList(SchemeDao.PARAM_COURSE_ID, courseId);
	}
}
