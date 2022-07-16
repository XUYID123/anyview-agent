package com.anyview.user.service.impl;

import com.anyview.dao.CourseAndSystemCourseDao;
import com.anyview.entity.CourseAndSystemCourse;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CourseAndSystemCourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class CourseAndSystemCourseServiceImpl extends BaseServiceImpl<Long, CourseAndSystemCourse> implements CourseAndSystemCourseService {

	@Autowired
	private CourseAndSystemCourseDao courseAndSystemCourseDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseAndSystemCourseDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void deleteNotInScIds(
			Long courseId,
			Long[] saveSystemCourseIds
	) {
		courseAndSystemCourseDao.deleteNotInScIds(courseId, saveSystemCourseIds);
	}

	@Override
	public List<Long> findScIdsByCourseId(Long courseId) {
		return courseAndSystemCourseDao.findScIdsByCourseId(courseId);
	}
}
