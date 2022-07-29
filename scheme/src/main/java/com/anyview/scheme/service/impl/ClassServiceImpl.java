package com.anyview.scheme.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.College;
import com.anyview.entity.Major;
import com.anyview.entity.School;
import com.anyview.scheme.service.*;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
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

	@Resource
	private ClassDao classDao;

	@Resource
	private MajorService majorService;

	@Resource
	private CollegeService collegeService;

	@Resource
	private SchoolService schoolService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = classDao;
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
		return classDao.findTeachClassByTeacherIdAndTerm(teacherId, null);
	}

	@Override
	public Map<String, Object> getDataById(Long id) {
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

	@Override
	public List<Long> findBySchemeId(Long schemeId) {
		return classDao.findBySchemeId(schemeId);
	}
}
