package com.anyview.dao;


import com.anyview.entity.Teacher;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TeacherDao extends BaseDao<Long, Teacher> {

	String PARAM_ID = "id";

	String PARAM_USERNAME = "username";

	String PARAM_COLLEGE_ID = "collegeId";

	String PARAM_SCHOOL_ID = "schoolId";


	/**
	 * 教师数
	 * @param collegeId 学院id
	 * @return
	 */
	Integer getCountByCollegeId(Long collegeId);

	/**
	 * 查询指定学院下的全部教师
	 * @param collegeId
	 * @return
	 */
    List<Teacher> findListByCollegeId(@Param("collegeId") Long collegeId);

	/**
	 * 查询指定学校下全部教师的数量
	 * @param schoolId 指定学校id
	 * @return 教师数量
	 */
	int getCountBySchoolId(@Param("schoolId") Long schoolId);
}
