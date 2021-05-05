package com.anyview.scheme.service.impl;

import com.anyview.dao.QuestionAndKnowledgePointDao;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.QuestionAndKnowledgePoint;
import com.anyview.scheme.service.QuestionAndKnowledgePointService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

@Service
public class QuestionAndKnowledgePointServiceImpl extends BaseServiceImpl<Long,QuestionAndKnowledgePoint> implements QuestionAndKnowledgePointService {

	@Autowired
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



//	@Override
//	public List<QuestionAndKnowledgePoint> findListByKid(Long kid) {
//		return questionAndKnowledgePointDao.findListByKid(kid);
//	}

}
