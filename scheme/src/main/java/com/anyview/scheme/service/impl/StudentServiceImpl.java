package com.anyview.scheme.service.impl;

import com.anyview.dao.StudentDao;
import com.anyview.entity.Student;
import com.anyview.scheme.service.StudentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

@Service
@Transactional
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {

	@Resource
	private StudentDao studentDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = studentDao;
	}

	@Override
	public List<Student> findByClassId(Long classId) {
		return studentDao.findByClassId(classId);
	}

	@Override
	public String getStuNoByStudentId(Long studentId) {
		return studentDao.getStuNoByStudentId(studentId);
	}

}
