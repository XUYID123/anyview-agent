package com.anyview.scheme.service.impl;

import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.CourseArrangeAndSchemeService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Transactional
public class CourseArrangeAndSchemeServiceImpl extends BaseServiceImpl<Long, CourseArrangeAndScheme> implements CourseArrangeAndSchemeService {

	@Autowired
	private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

	@Autowired
	private ClassService classService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseArrangeAndSchemeDao;
	}

	@Override
	public List<CourseArrangeAndScheme> findBySchemeId(Long schemeId) {
		return courseArrangeAndSchemeDao.findBySchemeId(schemeId);
	}

	@Override
	public List<CourseArrangeAndScheme> findByStudentId(Long studentId) {
		List<CourseArrangeAndScheme> list = new ArrayList<>();
		classService.findByStudentId(studentId).forEach(classEntity -> list.addAll(findByClassId(classEntity.getId())));
		return list;
	}

	@Override
	public List<CourseArrangeAndScheme> findByClassId(Long classId) {
		return findByClassIdList(Collections.singletonList(classId));
	}

	@Override
	public List<CourseArrangeAndScheme> findByClassIdList(List<Long> classIdList) {
		return findList(CourseArrangeAndSchemeDao.PARAM_CLASS_IDS, classIdList);
	}
}
