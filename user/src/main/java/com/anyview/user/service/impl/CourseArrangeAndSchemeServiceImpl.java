package com.anyview.user.service.impl;

import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.ClassService;
import com.anyview.user.service.CourseArrangeAndSchemeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/11/18 23:11
 */
@Service
@Transactional
public class CourseArrangeAndSchemeServiceImpl extends BaseServiceImpl<Long, CourseArrangeAndScheme> implements CourseArrangeAndSchemeService {

	@Resource
	private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

	@Autowired
	private ClassService classService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseArrangeAndSchemeDao;
	}

	@Override
	public List<CourseArrangeAndScheme> findByClassId(Long classId) {
		return findList(CourseArrangeAndSchemeDao.PARAM_CLASS_ID, classId);
	}

	@Override
	public List<CourseArrangeAndScheme> findByStudentId(Long studentId) {
		List<ClassEntity> classEntityList = classService.findByStudentId(studentId);
		return findList(CourseArrangeAndSchemeDao.PARAM_CLASS_IDS, classEntityList.stream().map(ClassEntity::getId).collect(Collectors.toList()));
	}
}
