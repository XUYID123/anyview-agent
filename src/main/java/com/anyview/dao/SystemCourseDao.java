package com.anyview.dao;


import com.anyview.entity.SystemCourse;

import java.util.HashMap;

public interface SystemCourseDao extends BaseDao<Long, SystemCourse>{

	String PARAM_COURSE_ID = "courseId";

	int check(HashMap<String,Object> map);
}