package com.anyview.websocket.service.Impl;

import com.anyview.dao.SchemeContentTableDao;
import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.QuestionService;
import com.anyview.websocket.service.SchemeContentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/11
 */
@Service
public class SchemeContentServiceImpl extends BaseServiceImpl<Long, SchemeContentTable> implements SchemeContentService {

    @Resource
    private SchemeContentTableDao schemeContentTableDao;

    @Autowired
    private QuestionService questionService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeContentTableDao;
    }

    @Override
    public List<SchemeContentTable> getContentBySchemeId(Long schemeId) {
        return schemeContentTableDao.getContentBySchemeId(schemeId);
    }
}
