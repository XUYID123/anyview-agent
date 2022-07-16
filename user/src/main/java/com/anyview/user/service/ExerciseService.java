package com.anyview.user.service;

import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/12 15:52
 */
public interface ExerciseService extends BaseService<Long, Exercise> {

	/**
	 * 主要是查找"这个学生"在"这个班级"是否加载了"这个作业表"的所有题目
	 * @param studentId
	 * @param classId
	 * @param schemeId
	 * @return
	 */
	List<Exercise> findBySCV(
			Long studentId,
			Long classId,
			Long schemeId
	);
}
