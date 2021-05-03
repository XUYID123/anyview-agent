package com.anyview.dao;


import com.anyview.entity.Course;

import java.util.List;

public interface CourseDao extends BaseDao<Long, Course> {
	String PARAM_ID = "id";

	String PARAM_NAME = "name";

	String PARAM_SCHOOL_ID = "schoolId";

	String PARAM_COLLEGE_ID = "collegeId";

	/**
     * 通过班级查出相关课程
     * @param classId
     * @return
     */
    List<Course> findByClassId(Long classId);
}
