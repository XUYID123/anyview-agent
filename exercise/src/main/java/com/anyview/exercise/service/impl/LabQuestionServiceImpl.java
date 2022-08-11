package com.anyview.exercise.service.impl;

import com.anyview.dao.LabQuestionDao;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.exercise.service.LabQuestionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Makonike
 * @date 2022-08-07 22:18
 **/
@Service
public class LabQuestionServiceImpl extends BaseServiceImpl<Long, LabQuestion> implements LabQuestionService {

    @Resource
    private LabQuestionDao labQuestionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labQuestionDao;
    }

    @Override
    public Map<String, String> simpleFindByProblemId(Long problemId) {
        LabQuestion question = labQuestionDao.find(problemId);
        Map<String, String> map = new HashMap<>(2);
        map.put("questionSubject", question.getSubject());
        return map;
    }
}
