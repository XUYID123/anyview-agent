package com.anyview.user.service.impl;

import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.CourseArrange;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CourseArrangeService;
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
public class CourseArrangeServiceImpl extends BaseServiceImpl<Long, CourseArrange> implements CourseArrangeService {

	@Autowired
	private CourseArrangeDao courseArrangeDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseArrangeDao;
	}

	@Override
	public List<CourseArrange> findByClassId(Long classId) {
		return findList(CourseArrangeDao.PARAM_CLASS_ID, classId);
	}

	@Override
	public List<CourseArrange> findByTeacherId(Long teacherId) {
		return findList(CourseArrangeDao.PARAM_TEACHER_ID, teacherId);
	}

	@Override
	public List<CourseArrange> findByCourseId(Long courseId) {
		return findList(CourseArrangeDao.PARAM_COURSE_ID, courseId);
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

}
