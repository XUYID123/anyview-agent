package com.anyview.dao;

import com.anyview.entity.SystemCourse;

/**
 * 系统课程id
 * @author nbzw
 */
public interface SystemCourseDao extends BaseDao<Long, SystemCourse>{

	String PARAM_COURSE_ID = "courseId";
}