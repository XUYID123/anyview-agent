package com.anyview.scheme.service;

import com.anyview.entity.Teacher;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/7 22:41
 */
public interface TeacherService extends BaseService<Long, Teacher> {

	List<Teacher> findByCollegeId(Long collegeId);
}
