package com.anyview.dao;


import com.anyview.dto.CourseSelectDto;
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


	/**
	 * 查询教师所属的课程列表
	 * @param teacherId 教师id
	 * @param term 当前学期
	 * @return 包含课程id和课程名的集合
	 */
	List<CourseSelectDto> findCourseIdNameByTeacherId(@Param("teacherId") Long teacherId, @Param("term") String term);

	/**
	 * 管理员查询本校所有课程列表
	 * @param schoolId 管理员所在学校
	 * @param term 当前学期
	 * @return 包含课程id和课程名的集合
	 */
	List<CourseSelectDto> findAllCourseIdName(@Param("schoolId") Integer schoolId, @Param("term") String term);


	/**
	 * 查询某学生已有课程的课程id
	 * @param studentId 学生id
	 * @param term		学期
	 * @return 包含课程id和课程名的集合
	 */
	List<Long> findCourseWithHasPractice(@Param("studentId") Long studentId, @Param("term") String term);

}
