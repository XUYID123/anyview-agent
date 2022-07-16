package com.anyview.exam.service.Impl;

import com.anyview.dao.QuestionBankDao;
import com.anyview.entity.QuestionBank;
import com.anyview.exam.service.QuestionBankService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/17
 */
@Service
public class QuestionBankServiceImpl extends BaseServiceImpl<Long, QuestionBank> implements QuestionBankService {

    @Autowired
    private QuestionBankDao questionBankDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionBankDao;
    }

}
