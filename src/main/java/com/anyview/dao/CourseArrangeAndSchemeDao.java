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

	List<CourseArrangeAndScheme> findByTidAndTerm(Map<String,Object> map);

	List<CourseArrangeAndScheme> findBySchemeId(Long schemeId);

	List<CourseArrangeAndScheme> findByTidAndVid(Map<String,Object> map);

    List<CourseArrangeAndScheme> findByTid(@Param("teacherId") Long teacherId, @Param("term") String term);

	/**
	 * 根据作业表id获取全部相关班级id
	 * @param schemeId
	 * @param schoolId
	 * @return
	 */
	List<Long> findAllClassIdsBySchemeIdAndSchoolId(@Param("schemeId") Long schemeId, @Param("schoolId") Long schoolId);
}
