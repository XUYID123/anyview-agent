package com.anyview.exam.service.Impl;

import com.anyview.dao.QuestionDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.WorktableQuestion;
import com.anyview.entity.Question;
import com.anyview.exam.service.QuestionService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/12
 */
@Service
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

    @Autowired
    private QuestionDao questionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionDao;
    }

    @Override
    public List<WorktableQuestion> findByWorkingTableVid(Long vId) {
        return questionDao.findByWorkingTableVid(vId);
    }

//    @Override
//    public PageInfo<Question> findByPage(AnyviewPageable pageable) {
//        if (pageable.isPageable()) {
//            PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
//        }
//        return new PageInfo<>(questionDao.findByParams(pageable.getParams()));
//    }

    @Override
    public List<Question> findBySchemeId(Long schemeId) {
        return questionDao.findBySchemeId(schemeId);
    }

}
