package com.anyview.user.service.impl;

import com.anyview.dao.CollegeDao;
import com.anyview.entity.College;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 14:35
 */
@Service
@Transactional
public class CollegeServiceImpl extends BaseServiceImpl<Long, College> implements CollegeService {

	@Autowired
	private CollegeDao collegeDao;

	@Autowired
	private ClassService classService;

	@Autowired
	private MajorService majorService;

	@Autowired
	private CourseService courseService;

	@Autowired
	private TeacherService teacherService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = collegeDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (majorService.findByCollegeId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "下的所有专业");
		} else if (courseService.findByCollegeId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "下的所有课程");
		} else if (teacherService.findByCollegeId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "下的所有教师");
		}
	}

	@Override
	public List<College> findBySchoolId(Long schoolId) {
		return findList("schoolId", schoolId);
	}

}
