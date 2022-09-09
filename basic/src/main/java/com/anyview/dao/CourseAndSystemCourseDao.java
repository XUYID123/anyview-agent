package com.anyview.dao;


import com.anyview.entity.CourseAndSystemCourse;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author fzw
 */
public interface CourseAndSystemCourseDao extends BaseDao<Long, CourseAndSystemCourse> {

	/**
	 * 英文较渣,"删除 cid = courseId 但 scid NOT IN scids 的关系"
	 * (也就是删除掉用户取消了的知识点集合)
	 *
	 * @param courseId            用于查找cid为courseId的关系
	 * @param saveSystemCourseIds 需要保存的systemCourse的id的List
	 */
	void deleteNotInScIds(
            @Param("courseId") Long courseId,
            @Param("wantToSaveSystemCourseIds") Long[] saveSystemCourseIds
    );

	/**
	 * 根据课程id来获取系统课程id
     * @param courseId 课程id
	 * @return 课程id
	 */
	List<Long> findScIdsByCourseId(Long courseId);

    /**
     * 获取知识点集合被课程引用的次数
     * @param systemCourseId systemCourseId;
     * @return 引用这些知识点集合的课程数
     */
    int numOfCitedForCourse(Long systemCourseId);
}
