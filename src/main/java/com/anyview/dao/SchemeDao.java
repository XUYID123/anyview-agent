package com.anyview.dao;

import com.anyview.entity.Scheme;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/7 19:52
 */
public interface SchemeDao extends BaseDao<Long, Scheme> {

	String PARAM_IDS = "ids";

	String PARAM_NAME = "name";

	String PARAM_TYPE = "type";

	String PARAM_COURSE_ID = "courseId";

	String PARAM_PUBLIC_LEVEL = "publicLevel";

	String PARAM_STATUS = "status";

	String PARAM_COLLEGE_ID = "collegeId";

	String PARAM_SCHOOL_ID = "schoolId";

	String PARAM_USER = "user";

	/**
	 * 根据班级id
	 * @param classId
	 * @return
	 */
	List<Scheme> findByClassId(Long classId);

	/**
	 * 根据课程编排id找作业表List
	 * @param courseArrangeId
	 * @return
	 */
	List<Scheme> findByCourseArrangeId(Long courseArrangeId);

	Scheme simpleFind(Long vid);

	int findNumOfVid(Long vid);

	/**
	 * 根据学生id获取作业表
	 * @param studentId 学生id
	 * @return
	 */
	List<Scheme> findSchemesOfHomeworkBySchemeIds(@Param("studentId") Long studentId);

	/**
	 * 根据学校id、学期、课程id、公开方式获取作业表
	 * @param param
	 * @return
	 */
	List<Scheme> findSchemeByUnIdAndCourseIdAndTerm(Map<String,Object> param);
}
