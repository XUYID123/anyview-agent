package com.anyview.exercise.service.impl;

import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeContentTableDao;
import com.anyview.entity.Question;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.exercise.service.SchemeContentTableService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SchemeContentTableServiceImpl extends BaseServiceImpl<Long, SchemeContentTable> implements SchemeContentTableService{

    @Autowired
    SchemeContentTableDao schemeContentTableDao;

    @Autowired
    QuestionDao questionDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = schemeContentTableDao;
    }

    @Override
    public List<SchemeContentTable> findList(Long schemeId){
        List<SchemeContentTable> list = super.findList("VID",schemeId);
        for(SchemeContentTable s : list){
            s.setQuestion(questionDao.find(s.getPid()));
        }
        return list;
    }

    @Override
    public List<SchemeContentTable> findByVidClean(Long vid) {
        return schemeContentTableDao.findByVidClean(vid);
    }

    @Override
    public int getCountByVid(Long vid) {
        return schemeContentTableDao.getCountBySchemeId(vid);
    }

    @Override
    public int getLabCountByVid(Long vid) {
        return schemeContentTableDao.getLabCountBySchemeId(vid);
    }

    @Override
    public int getCourseDesignCountBySchemeId(Long vid) {
        return schemeContentTableDao.getCourseDesignCountBySchemeId(vid);
    }

    @Override
    public List<SchemeContentTable> getContentByvId(Long vId) {
        return schemeContentTableDao.getContentBySchemeId(vId);
    }
}
