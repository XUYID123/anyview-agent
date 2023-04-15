package com.anyview.websocket.service.Impl;

import com.anyview.dao.QuestionDao;
import com.anyview.entity.Question;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.QuestionService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * @Author CZM
 * @create 2020/11/12
 */
@Service
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

    @Resource
    private QuestionDao questionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionDao;
    }
}
