package com.anyview.scheme.service;

import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/7 22:41
 */
public interface StudentService extends BaseService<Long, Student> {

	List<Student> findByClassId(Long classId);

	String getStuNoByStudentId(Long studentId);

}
