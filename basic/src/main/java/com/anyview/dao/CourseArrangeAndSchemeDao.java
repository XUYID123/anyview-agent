package com.anyview.dao;


import com.anyview.entity.CourseArrangeAndScheme;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 课程编排与作业表关系表dao层
 */
public interface CourseArrangeAndSchemeDao extends BaseDao<Long,CourseArrangeAndScheme>{

	String PARAM_ID =  "id";

	String PARAM_CLASS_ID = "classId";

	String PARAM_CLASS_IDS = "classIds";

	String PARAM_SCHEME_ID = "schemeId";

	String PARAM_CTC_ID = "courseArrangeId";

	List<CourseArrangeAndScheme> findByTidAndTerm(Map<String, Object> map);

	/**
	 * 列表
	 * @param schemeId 作业表id
	 * @return
	 */
	List<CourseArrangeAndScheme> findBySchemeId(Long schemeId);

	List<CourseArrangeAndScheme> findByTidAndVid(Map<String, Object> map);

    List<CourseArrangeAndScheme> findByTid(@Param("teacherId") Long teacherId, @Param("term") String term);

	/**
	 * 根据作业表id获取全部相关班级id
	 * @param schemeId
	 * @param schoolId
	 * @return
	 */
	List<Long> findAllClassIdsBySchemeIdAndSchoolId(@Param("schemeId") Long schemeId, @Param("schoolId") Long schoolId);

	/**
	 * 列表
	 * @param courseArrangeIds 课程安排id集合
	 * @return
	 */
    List<CourseArrangeAndScheme> findListByCourseArrangeIds(List<Long> courseArrangeIds);

	/**
	 * 指定学院下全部的CourseArrangeAndScheme
	 * @param collegeId 指定学院id
	 * @return
	 */
	List<CourseArrangeAndScheme> findListByCollegeId(@Param("collegeId") Long collegeId);

	/**
	 * 获取指定学期区间内，指定学校的所有作业表课程安排
	 * @param schoolId 学校
	 * @param startTerm 开始学期。null则第一学期
	 * @param endTerm 结束学期。null则最后学期
	 * @return
	 */
	List<CourseArrangeAndScheme> findListOfHomeworkBySchoolIdAndTermInterval(@Param("schoolId") Long schoolId,
                                                                             @Param("startTerm") String startTerm,
                                                                             @Param("endTerm") String endTerm);

	/**
	 * 获取指定学期区间内，指定学院的所有作业表课程安排
	 * @param collegeId 学院
	 * @param startTerm 开始学期。null则第一学期
	 * @param endTerm 结束学期。null则最后学期
	 * @return
	 */
    List<CourseArrangeAndScheme> findListOfHomeworkByCollegeIdAndTermInterval(@Param("collegeId") Long collegeId,
                                                                              @Param("startTerm") String startTerm,
                                                                              @Param("endTerm") String endTerm);

	/**
	 * 教师
	 * 获取指定学期、课程、作业表下的相关作业编排
	 * @param teacherId
	 * @param term
	 * @param courseId
	 * @param schemeId
	 * @return
	 */
    List<CourseArrangeAndScheme> findByCourseArrangeAndScheme(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId);

	/**
	 * 获取作业编排
	 * @param teacherId
	 * @param term
	 * @param courseId
	 * @param schemeId
	 * @return
	 */
    List<CourseArrangeAndScheme> findHomeworkArrange(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId);

	/**
	 * 学生获取相关作业表列表
	 * @param studentId
	 * @return
	 */
	List<CourseArrangeAndScheme> findListByStuId(@Param("studentId") Long studentId);
}
