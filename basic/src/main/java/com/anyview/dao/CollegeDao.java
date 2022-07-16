package com.anyview.dao;

import com.anyview.entity.College;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CollegeDao extends BaseDao<Long, College> {

	String PARAM_NAME = "name";

	String PARAM_SCHOOL_ID = "schoolId";

	/**
	 * 查询指定学校下的全部学院
	 * @param schoolId 指定学校id
	 * @return
	 */
	List<College> findListBySchoolId(@Param("schoolId") Long schoolId);

	/**
	 * 查询指定学校下，名称含有关键字的学院
	 * @param schoolId 指定学校id
	 * @param collegeName 模糊查询：学院名
	 * @return
	 */
	List<College> findListBySchoolIdAndName(@Param("schoolId") Long schoolId, @Param("collegeName") String collegeName);
}
