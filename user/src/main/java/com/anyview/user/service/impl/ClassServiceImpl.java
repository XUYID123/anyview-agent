package com.anyview.user.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.College;
import com.anyview.entity.Major;
import com.anyview.entity.School;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.*;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class ClassServiceImpl extends BaseServiceImpl<Long, ClassEntity> implements ClassService {

	@Autowired
	private ClassDao classDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = classDao;
	}

	@Autowired
	private ClassAndStudentService classAndStudentService;

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Autowired
	private MajorService majorService;

	@Autowired
	private CollegeService collegeService;

	@Autowired
	private SchoolService schoolService;

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (classAndStudentService.findByClassId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "的所有学生！");
		}
	}

	@Override
	public List<ClassEntity> findByMajorId(Long majorId) {
		return findList(ClassDao.PARAM_MAJOR_ID, majorId);
	}

	@Override
	public List<ClassEntity> findByCollegeId(Long collegeId) {
		return findList(ClassDao.PARAM_COLLEGE_ID, collegeId);
	}

	@Override
	public List<ClassEntity> findBySchoolId(Long schoolId) {
		return findList(ClassDao.PARAM_SCHOOL_ID, schoolId);
	}

	@Override
	public List<ClassEntity> findByStudentId(Long studentId) {
		return classDao.findByStudentId(studentId);
	}

	@Override
	public List<ClassEntity> findByTeacherId(Long teacherId) {
		return findByTeacherId(teacherId, null);
	}

	@Override
	public List<ClassEntity> findByTeacherId(
			Long teacherId,
			Boolean showThisTerm
	) {
		return classDao.findTeachClassByTeacherIdAndTerm(teacherId, showThisTerm != null && showThisTerm ? AnyviewSystemUtil.getThisTerm() : null);
	}

	@Override
	public Object getDataById(Long id) {
		ClassEntity classEntity = find(id);
		Major major = majorService.find(classEntity.getMajorId());
		College college = collegeService.find(major.getCollegeId());
		School school = schoolService.find(college.getSchoolId());

		Map<String, Object> data = new HashMap<>();
		data.put("class", classEntity);
		data.put("major", major);
		data.put("college", college);
		data.put("school", school);
		return data;
	}
}
