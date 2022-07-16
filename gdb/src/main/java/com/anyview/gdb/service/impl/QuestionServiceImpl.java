package com.anyview.gdb.service.impl;

import com.anyview.dao.QuestionDao;
import com.anyview.entity.Question;
import com.anyview.gdb.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-19 13:14
 */
@Service
public class QuestionServiceImpl implements QuestionService {

    private final QuestionDao questionDao;

    @Autowired
    public QuestionServiceImpl(QuestionDao questionDao) {
        this.questionDao = questionDao;
    }

    @Override
    public String getPContentById(Long questionId) {
        return questionDao.getPContent(questionId.intValue());
    }

    @Override
    public Question getById(Long id) {
        return questionDao.getById(id);
    }




}
