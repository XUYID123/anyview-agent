package com.anyview.dao;


import com.anyview.entity.CourseArrange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Component;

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
	 * 根据条件获取具有作业表的课程编排的学期列表
	 * @param teacherId 教师id，null时不使用
	 * @param schoolId 学校id，null时不使用
	 * @return 学期列表
	 */
    List<String> termList(@Param("teacherId") Long teacherId, @Param("schoolId") Long schoolId, @Param("studentId") Long studentId);


	Integer isSaveMultipleVersionCode(@Param("sid")Long studentId,@Param("eid")Long exerciseId );


	/**
	 * 所有学期列表
	 * @return
	 */
	List<String> allTermList();

	/**
	 * 根据学期和学校id获取课程编排
	 * @param param
	 * @return
	 */
	List<CourseArrange> findListBySchoolIdAndTerm(Map<String, Object> param);

	/**
	 * 根据学生id获取课程编排
	 * @param studentId 学生id
	 * @return 课程编排列表
	 */
	List<CourseArrange> listCourseArrangeByStudentId(Long studentId);

	/**
	 * 课程安排列表
	 * @param teacherId 教师id
	 * @param search 模糊查询，课程名，班级名
	 * @param startTerm 开始学期
	 * @param endTerm 结束学期
	 * @return
	 */
	List<CourseArrange> findList(@Param(PARAM_TEACHER_ID) Long teacherId,
                                 @Param("search") String search,
                                 @Param("startTerm") String startTerm,
                                 @Param("endTerm") String endTerm);

	/**
	 * 课程安排列表
	 * @param collegeId
	 * @param courseName
	 * @param startTerm
	 * @param endTerm
	 * @return
	 */
    List<CourseArrange> findListByCollegeId(@Param("collegeId") Long collegeId,
                                            @Param("search") String courseName,
                                            @Param("startTerm") String startTerm,
                                            @Param("endTerm") String endTerm);

	/**
	 * 列表
	 * @param caIds 课程安排id集合
	 * @param term 模糊查询: 学期
	 * @param enabled 是否有效
	 * @return
	 */
    List<CourseArrange> findListByCourseArrangeIdsAndTerm(@Param("caIds") List<Long> caIds,
                                                          @Param("term") String term,
                                                          @Param("enabled") boolean enabled);

	/**
	 * 列表
	 * @param courseId 课程id
	 * @param term 模糊查询: 学期
	 * @param enabled 是否有效
	 * @return
	 */
    List<CourseArrange> findListByCourseIdAndTerm(@Param("courseId") Long courseId,
                                                  @Param("term") String term,
                                                  @Param("enabled") boolean enabled);

	/**
	 * 列表
	 * @param teacherId 教师id
	 * @param term 模糊查询: 学期
	 * @param enabled 是否有效
	 * @return
	 */
	List<CourseArrange> findListByTeacherIdAndTerm(@Param("teacherId") Long teacherId,
                                                   @Param("term") String term,
                                                   @Param("enabled") boolean enabled);

	/**
	 * 获取数量。指定学院下全部被安排的课程的数量
	 * @param collegeId 指定学院
	 * @return
	 */
    int countAllCourseByCollegeId(Long collegeId);

	/**
	 * 获取数量。指定学校下全部被安排的课程的数量
	 * @param schoolId 指定学校
	 * @return
	 */
	int countAllCourseBySchoolId(Long schoolId);

	/**
	 * 获取指定学院下具有作业表的课程编排的学期列表
	 * @param collegeId 指定学院id
	 * @return
	 */
    List<String> termListByCollegeId(@Param("collegeId") Long collegeId);

	/**
	 * 指定教师下，有作业表的课程安排的学期列表
	 * @param teacherId 教师id
	 * @param thisTerm 当前学期。为null时查询全部学期，不为null时查询不超过本学期
	 * @return 升序的学期列表
	 */
    List<String> termListOfHomeworkByTeacher(@Param("teacherId") Long teacherId, @Param("thisTerm") String thisTerm);

    /**
	 * 学生获取作业表相关班级
	 * @param term 学期
	 * @param courseId 课程
	 * @param schemeId 作业表
	 * @param studentId 学生
	 * @return 班级id
	 */
    Long findCidByStuCourseArrange(@Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId, @Param("studentId") Long studentId);

	/**
	 * 获取指定学生、课程、学期下的课程编排
	 * @param stuId
	 * @param courseId
	 * @param term
	 * @return
	 */
    List<CourseArrange> findListBySidCourseIdTerm(@Param("studentId") Long stuId, @Param("courseId") Long courseId, @Param("term") String term);
}
