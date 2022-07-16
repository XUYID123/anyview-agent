package com.anyview.user.service.impl;

import com.anyview.dao.QuestionDao;
import com.anyview.entity.Question;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author pyc
 * @date 2020/11/18 22:30
 */
@Service
@Transactional
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

	@Autowired
	private QuestionDao questionDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = questionDao;
	}

	@Override
	public List<Question> findBySchemeId(Long schemeId) {
		return questionDao.findBySchemeId(schemeId);
	}
}
