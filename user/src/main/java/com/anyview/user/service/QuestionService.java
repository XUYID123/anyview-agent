package com.anyview.user.service;

import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc & zxd
 * @date 2020/11/18 22:30
 */
public interface QuestionService extends BaseService<Long, Question> {

	/**
	 * 根据作业表id , 找Enabled = 1 的题目List
	 * @param schemeId 作业表id
	 * @return 题目list
	 */
	List<Question> findBySchemeId(Long schemeId);

	/**
	 * 根据作业表id , 找Enabled = 1 的实验题题目List
	 * @param schemeId 作业表id
	 * @return 实验题题目list
	 */
	List<LabQuestion> findLabBySchemeId(Long schemeId);

	/**
	 * 根据作业表id , 找Enabled = 1 的实验题题目List
	 * @param schemeId 作业表id
	 * @return 实验题题目list
	 */
	List<CourseDesignQuestion> findCourseDesignBySchemeId(Long schemeId);
}
