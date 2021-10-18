package com.anyview.dao;


import com.anyview.entity.Course;
import org.apache.ibatis.annotations.Param;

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

	/**
	 * 列表
	 * @param courseIds 课程id
	 * @param enabled 是否有效
	 * @return
	 */
    List<Course> findListByCourseIDs(@Param("courseIds") List<Long> courseIds, @Param("enabled") boolean enabled);

	/**
	 * 列表
	 * @param collegeId 学院id
	 * @param courseName 模糊查询: 课程名
	 * @param enabled 是否有效
	 * @return
	 */
    List<Course> findListByCeID(@Param("collegeId") Long collegeId,
								@Param("courseName") String courseName,
								@Param("enabled") boolean enabled);

	/**
	 * 教师
	 * 获取相关带有作业表的课程
	 * @param teacherId
	 * @param term 学期
	 * @return
	 */
	List<Course> findHasHomeworksByTea(@Param("teacherId") Long teacherId, @Param("term") String term);
}
