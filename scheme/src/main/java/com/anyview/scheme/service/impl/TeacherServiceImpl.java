package com.anyview.scheme.service.impl;

import com.anyview.dao.TeacherDao;
import com.anyview.entity.Teacher;
import com.anyview.scheme.service.CollegeService;
import com.anyview.scheme.service.CourseArrangeService;
import com.anyview.scheme.service.SchoolService;
import com.anyview.scheme.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

@Service
@Transactional
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

	@Autowired
	private TeacherDao teacherDao;

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = teacherDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (courseArrangeService.findByTeacherId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "的所有课程编排！");
		}
	}

	@Override
	public List<Teacher> findByCollegeId(Long collegeId) {
		return findList(TeacherDao.PARAM_COLLEGE_ID, collegeId);
	}
}
