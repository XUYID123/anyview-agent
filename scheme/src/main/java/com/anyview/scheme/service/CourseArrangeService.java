package com.anyview.scheme.service;

import com.anyview.entity.CourseArrange;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.service.BaseService;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface CourseArrangeService extends BaseService<Long, CourseArrange> {

	/**
	 * 查询该班级的课程编排
	 * @param classId
	 * @return
	 */
	List<CourseArrange> findByClassId(Long classId);

	/**
	 * 查询该教师的课程编排
	 * @param teacherId
	 * @return
	 */
	List<CourseArrange> findByTeacherId(Long teacherId);

	/**
	 * 查询该课程的课程编排
	 * @param courseId
	 * @return
	 */
	List<CourseArrange> findByCourseId(Long courseId);

	/**
	 * 通过唯一索引(classId,teacherId,courseId) , 可以拿到唯一的一个课程编排
	 * @param classId
	 * @param courseId
	 * @return
	 */
	CourseArrange findByUniqueKey(
            @Param("classId") Long classId,
            @Param("courseId") Long courseId
    );

	/**
	 * 获取详细的数据
	 * @param id
	 * @return
	 */
	Map<String, Object> getDataById(Long id);

	/**
	 * 插入业务
	 * @param courseArrangeList
	 * @param schemeIds
	 */
	void insert(
            List<CourseArrange> courseArrangeList,
            Set<Long> schemeIds
    );

}
