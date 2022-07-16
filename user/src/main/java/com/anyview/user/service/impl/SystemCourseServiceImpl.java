package com.anyview.user.service.impl;

import com.anyview.dao.SystemCourseDao;
import com.anyview.entity.SystemCourse;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.SystemCourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * 只用了findByCourseId
 * @author pyc
 * @date 2020/11/5 21:17
 */
@Service
@Transactional
public class SystemCourseServiceImpl extends BaseServiceImpl<Long, SystemCourse> implements SystemCourseService {

	@Autowired
	private SystemCourseDao systemCourseDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = systemCourseDao;
	}

	@Override
	public List<SystemCourse> findByCourseId(Long courseId) {
		return findList(SystemCourseDao.PARAM_COURSE_ID, courseId);
	}
}
