package com.anyview.exam.service.Impl;

import com.anyview.dao.SchemeContentTableDao;
import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.service.SchemeContentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.sql.SQLException;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/11
 */
@Service
public class SchemeContentServiceImpl extends BaseServiceImpl<Long, SchemeContentTable> implements SchemeContentService {

    @Autowired
    private SchemeContentTableDao schemeContentTableDao;

    @Autowired
    private QuestionService questionService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeContentTableDao;
    }

    @Override
    public void insert(Long schemeId, Long[] questionIds, Float[] questionScores) {
        SchemeContentTable schemeContentTable = new SchemeContentTable();
        schemeContentTable.setVid(schemeId);
        schemeContentTable.setEnabled(true);
        int length = questionIds.length;
        for(int i = 0; i < length; i++) {
            Question question = questionService.find(questionIds[i]);
            schemeContentTable.setPid(question.getId());
            schemeContentTable.setScore(questionScores[i]);
            schemeContentTableDao.insert(schemeContentTable);
        }
    }

    @Override
    @Transactional(rollbackFor = {Exception.class})
    public void update(Long schemeId, Long[] questionIds, Float[] questionScores) {
        //删除旧关系
        schemeContentTableDao.deleteContent(schemeId);
        //新增新关系
        insert(schemeId, questionIds, questionScores);
    }


    @Override
    public List<SchemeContentTable> getContentBySchemeId(Long schemeId) {
        return schemeContentTableDao.getContentBySchemeId(schemeId);
    }
}
