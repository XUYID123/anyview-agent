package com.anyview.user.service.impl;

import com.anyview.dao.ClassAndStudentDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.Student;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.ClassAndStudentService;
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
public class ClassAndStudentServiceImpl extends BaseServiceImpl<Long, ClassAndStudent> implements ClassAndStudentService {

	@Autowired
	private ClassAndStudentDao classAndStudentDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = classAndStudentDao;
	}

	@Override
	public List<ClassAndStudent> findByClassId(Long classId) {
		return findList(ClassAndStudentDao.PARAM_CLASS_ID, classId);
	}

	@Override
	public List<ClassAndStudent> findByStudentId(Long studentId) {
		return findList(ClassAndStudentDao.PARAM_STUDENT_ID, studentId);
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void insert(
			Student student,
			List<Long> classIds
	) {
		classIds.forEach(classId -> {
			ClassAndStudent classAndStudent = new ClassAndStudent();
			classAndStudent.setSid(student.getId());
			classAndStudent.setCid(classId);
			// 使用insert ignore
			insert(classAndStudent);
		});
	}
}
