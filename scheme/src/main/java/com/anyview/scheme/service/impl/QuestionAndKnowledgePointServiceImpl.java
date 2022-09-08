package com.anyview.scheme.service.impl;

import com.anyview.dao.QuestionAndKnowledgePointDao;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.QuestionAndKnowledgePoint;
import com.anyview.scheme.service.QuestionAndKnowledgePointService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

@Transactional
@Service
public class QuestionAndKnowledgePointServiceImpl extends BaseServiceImpl<Long,QuestionAndKnowledgePoint> implements QuestionAndKnowledgePointService {

	@Resource
	private QuestionAndKnowledgePointDao questionAndKnowledgePointDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = questionAndKnowledgePointDao;
	}
	
	@Override
	public void deleteByPid(long pid) {
		questionAndKnowledgePointDao.deleteByPid(pid);
	}

}
