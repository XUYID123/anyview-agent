package com.anyview.exercise.service.impl;

import com.anyview.dao.QuestionDao;
import com.anyview.entity.Question;
import com.anyview.exercise.service.QuestionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

    @Autowired
    private QuestionDao questionDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao =questionDao;
    }

    @Override
    public List<Question> simpleFindByPids(List<Long> pids) {
        return questionDao.simpleFindByIds(pids);
    }

    @Override
    public Question getById(Long pId) {
        return questionDao.getById(pId);
    }

    @Override
    public Map<String, String> findByProblemId(Long problemId) {
        Question question = questionDao.find(problemId);
        Map<String, String> map = new HashMap<>(2);
        map.put("questionSubject", question.getSubject());
        map.put("questionStdAnswer", question.getStdAnswer());
        return map;
    }
}
