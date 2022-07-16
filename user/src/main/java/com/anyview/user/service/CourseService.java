package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Course;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface CourseService extends BaseService<Long, Course> {

	ResultDto<?> update(
			Course course,
			Long[] systemCourseIds
	);

	ResultDto<?> insert(
			Course course,
			Long[] systemCourseIds
	);

	Object getDataById(Long id);

	List<Course> findByCollegeId(Long collegeId);
}
