package com.anyview.gdb.service.impl;

import com.anyview.dao.LabQuestionDao;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.gdb.service.LabQuestIonService;

import javax.annotation.Resource;

/**
 * @author 欧家骏
 */
public class LabQuestionServiceImpl implements LabQuestIonService {

    @Resource
    LabQuestionDao labQuestionDao;

    @Override
    public String getQuestionContentById(Long questionId) {
        return labQuestionDao.getPContent(questionId.intValue());
    }

    @Override
    public LabQuestion getById(Long id) {
        return labQuestionDao.getById(id);
    }
}
