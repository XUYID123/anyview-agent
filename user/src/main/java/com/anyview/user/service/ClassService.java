package com.anyview.user.service;

import com.anyview.entity.ClassEntity;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface ClassService extends BaseService<Long, ClassEntity> {

	List<ClassEntity> findByMajorId(Long majorId);

	List<ClassEntity> findByCollegeId(Long collegeId);

	List<ClassEntity> findBySchoolId(Long schoolId);

	List<ClassEntity> findByStudentId(Long studentId);

	List<ClassEntity> findByTeacherId(Long teacherId);

	List<ClassEntity> findByTeacherId(Long teacherId, Boolean showThisTerm);

	Object getDataById(Long id);
}
