package com.anyview.dao;

import com.anyview.entity.Scheme;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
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
	 * @param classId ：
	 * @return ：
	 */
	List<Scheme> findByClassId(Long classId);

	/**
	 * 根据课程编排id找作业表List
	 * @param courseArrangeId ：
	 * @return ：
	 */
	List<Scheme> findSchemesOfHomeworkByCourseArrangeId(@Param("courseArrangeId") Long courseArrangeId);

	Scheme simpleFind(Long vid);

	int findNumOfVid(Long vid);

	/**
	 * 根据学生id获取编程题作业表
	 * @param studentId 学生id
	 * @return ：
	 */
	List<Scheme> findCodeSchemesOfHomeworkByStudentId(@Param("studentId") Long studentId);

    /**
     * 根据学生id获取实验题作业表
     * @param studentId 学生id
     * @return :
     */
	List<Scheme> findLabSchemesOfHomeworkByStudentId(@Param("studentId") Long studentId);

	/**
	 * 根据学校id、学期、课程id、公开方式获取作业表
	 * @param param ：
 	 * @return ：
	 */
	List<Scheme> findSchemeByUnIdAndCourseIdAndTerm(Map<String, Object> param);

	/**
	 * 列表
	 * @param schemeIds 作业表id
	 * @param schemeName 模糊查询: 作业表名
	 * @param enabled 是否有效
	 * @return ：
	 */
    List<Scheme> findListBySchemeIdsAndSchemeName(@Param("schemeIds") List<Long> schemeIds,
                                                  @Param("schemeName") String schemeName,
                                                  @Param("enabled") boolean enabled);

	/**
	 * 获取学院全部的作业表
	 * @param collegeId ：
	 * @return ：
	 */
	List<Scheme> findSchemesOfHomeWorkByCollegeId(@Param("collegeId") Long collegeId);

	/**
	 * 获取指定学校下全部有课程安排的作业表数目
	 * @param schoolId 指定学校id
	 * @param type 类型：0作业表，1测验表，null：全部类型
	 * @return 作业表的数目
	 */
    int getCountBySchoolId(@Param("schoolId") Long schoolId, @Param("type") Integer type);

	/**
	 * 获取指定学院下的全部有课程安排的作业表数目
	 * @param collegeId 指定学院
	 * @param type 类型：0作业表，1测验表，null：全部类型
	 * @return 作业表的数目
	 */
	int getCountByCollegeId(@Param("collegeId") Long collegeId, @Param("type") Integer type);

    /**
     * 根据schemeid获取作业表题目类型
     * @param id :schemeId
     * @return 题目类型
     */
	int findQuestionTypeById(@Param("id") Long id);

	/**
	 * 指定教师下，有课程编排的、不超过当前学期的全部作业表列表
	 * @param teacherId 教师id
	 * @param thisTerm 当前学期
	 * @param search 模糊查询：课程名，作业表名
	 * @return 作业表列表
	 */
    List<Scheme> findHomeworkListAtMostThisTermByTeacher(@Param("teacherId") Long teacherId, @Param("thisTerm") String thisTerm, @Param("search") String search);

	/**
	 * 指定教师、学期下，有课程编排的全部作业列表
	 * @param teacherId 教师id
	 * @param term 当前学期
	 * @param search 模糊查询：课程名，作业表名
	 * @return 作业表列表
	 */
	List<Scheme> findHomeworkListByTeacher(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("search") String search);

	/**
	 * 根据学生id获取课程设计题作业表
	 * @param studentId 学生id
	 * @return :
	 */
	List<Scheme> findCourseDesignSchemesOfHomeworkByStudentId(Long studentId);

	/**
	 * 根据作业表id获取其下所有题目
	 * @param schemeId
	 * @return
	 */
    List<Long> findAllQuestionBySchemeId(Long schemeId);
}
