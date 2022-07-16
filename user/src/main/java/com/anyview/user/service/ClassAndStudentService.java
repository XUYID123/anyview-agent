package com.anyview.user.service;

import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface ClassAndStudentService extends BaseService<Long, ClassAndStudent> {

	/**
	 * 查询该班级对应的List&lt;ClassAndStudent&gt;
	 * @param classId
	 * @return
	 */
	List<ClassAndStudent> findByClassId(Long classId);

	/**
	 * 查询该学生对应的List<ClassAndStudent>
	 * @param studentId
	 * @return
	 */
	List<ClassAndStudent> findByStudentId(Long studentId);

	/**
	 * 插入业务
	 * @param student
	 * @param classIds
	 */
	void insert(
			Student student,
			List<Long> classIds
	);
}
