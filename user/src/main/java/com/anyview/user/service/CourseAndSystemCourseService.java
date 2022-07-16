package com.anyview.user.service;

import com.anyview.entity.CourseAndSystemCourse;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface CourseAndSystemCourseService extends BaseService<Long, CourseAndSystemCourse> {

	/**
	 * 英文较渣,"删除 cid = courseId 但 scid NOT IN scids 的关系"
	 * (也就是删除掉用户取消了的知识点集合)
	 * @param courseId            用于查找cid为courseId的关系
	 * @param saveSystemCourseIds 需要保存的systemCourse的id的List
	 */
	void deleteNotInScIds(
			Long courseId,
			Long[] saveSystemCourseIds
	);

	/**
	 * @param courseId
	 * @return
	 */
	List<Long> findScIdsByCourseId(Long courseId);
}
