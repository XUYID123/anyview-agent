package com.anyview.user.service;

import com.anyview.entity.Question;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/18 22:30
 */
public interface QuestionService extends BaseService<Long, Question> {

	/**
	 * 根据作业表id , 找Enabled = 1 的题目List
	 * @param schemeId
	 * @return
	 */
	List<Question> findBySchemeId(Long schemeId);
}
