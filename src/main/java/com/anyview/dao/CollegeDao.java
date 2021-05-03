package com.anyview.dao;

import com.anyview.entity.College;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CollegeDao extends BaseDao<Long, College> {

	String PARAM_NAME = "name";

	String PARAM_SCHOOL_ID = "schoolId";

}
