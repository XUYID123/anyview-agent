package com.anyview.dao;


import com.anyview.entity.CourseArrange;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO - 课程编排表dao层
 */
public interface CourseArrangeDao extends BaseDao<Long, CourseArrange> {

	String PARAM_COURSE_ID = "courseId";

	String PARAM_CLASS_ID = "classId";

	String PARAM_TEACHER_ID = "teacherId";

	String PARAM_TERM = "term";

	/**
	 * 根据条件获取课程编排的学期列表
	 * @param param 条件集合
	 * @return 学期列表
	 */
    List<String> termList(Map<String,Object> param);

	/**
	 * 根据学期和学校id获取课程编排
	 * @param param
	 * @return
	 */
	List<CourseArrange> findListBySchoolIdAndTerm(Map<String,Object> param);

	/**
	 * 根据学生id获取课程编排
	 * @param studentId 学生id
	 * @return 课程编排列表
	 */
	List<CourseArrange> listCourseArrangeByStudentId(Long studentId);
}
