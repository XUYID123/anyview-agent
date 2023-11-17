package com.anyview.user.service.impl;

import com.anyview.dao.CourseDesignQuestionDao;
import com.anyview.dao.LabQuestionDao;
import com.anyview.dao.QuestionDao;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @author pyc
 * @date 2020/11/18 22:30
 */
@Service
@Transactional
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

	@Resource
	private QuestionDao questionDao;

	@Resource
	private LabQuestionDao labQuestionDao;

	@Resource
	private CourseDesignQuestionDao courseDesignQuestionDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = questionDao;
	}

	@Override
	public List<Question> findBySchemeId(Long schemeId) {
		return questionDao.findBySchemeId(schemeId);
	}

	@Override
	public List<LabQuestion> findLabBySchemeId(Long schemeId) {
		return labQuestionDao.findBySchemeId(schemeId);
	}

    @Override
    public List<CourseDesignQuestion> findCourseDesignBySchemeId(Long schemeId) {
        return courseDesignQuestionDao.findBySchemeId(schemeId);
    }
}
