package com.anyview.dao;


import com.anyview.entity.Teacher;

import java.util.List;

public interface TeacherDao extends BaseDao<Long, Teacher> {

	String PARAM_ID = "id";

	String PARAM_USERNAME = "username";

	String PARAM_COLLEGE_ID = "collegeId";

	String PARAM_SCHOOL_ID = "schoolId";

}
