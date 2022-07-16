package com.anyview.user.service;

import com.anyview.entity.CourseArrange;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface CourseArrangeService extends BaseService<Long, CourseArrange> {

	/**
	 * 查询该班级的课程编排
	 * @param classId
	 * @return
	 */
	List<CourseArrange> findByClassId(Long classId);

	/**
	 * 查询该教师的课程编排
	 * @param teacherId
	 * @return
	 */
	List<CourseArrange> findByTeacherId(Long teacherId);

	/**
	 * 查询该课程的课程编排
	 * @param courseId
	 * @return
	 */
	List<CourseArrange> findByCourseId(Long courseId);

}
