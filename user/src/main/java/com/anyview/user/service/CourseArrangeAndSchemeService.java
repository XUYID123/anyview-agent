package com.anyview.user.service;

import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/18 23:11
 */
public interface CourseArrangeAndSchemeService extends BaseService<Long, CourseArrangeAndScheme> {

	/**
	 * 根据班级id找CourseArrangeAndScheme的List
	 * @param classId
	 * @return
	 */
	List<CourseArrangeAndScheme> findByClassId(Long classId);

	/**
	 * 根据学生id找CourseArrangeAndScheme的List
	 * @param studentId
	 * @return
	 */
	List<CourseArrangeAndScheme> findByStudentId(Long studentId);
}
