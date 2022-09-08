package com.anyview.user.service.impl;

import com.anyview.dao.PracticeQuestionDao;
import com.anyview.entity.PracticeQuestion;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.PracticeQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-06-06 20:18
 **/
@Service
public class PracticeQuestionServiceImpl extends BaseServiceImpl<Long, PracticeQuestion> implements PracticeQuestionService {

    @Autowired
    private PracticeQuestionDao practiceQuestionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceQuestionDao;
    }

    @Override
    public List<PracticeQuestion> findByLabQuestionId(Long lqId) {
        return practiceQuestionDao.findByLabLqId(lqId);
    }
}
