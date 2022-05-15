package com.anyview.gdb.service.impl;

import com.anyview.dao.LabQuestionDao;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.gdb.service.LabQuestIonService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * @author 欧家骏
 */
@Service
public class LabQuestionServiceImpl implements LabQuestIonService {

    @Resource
    LabQuestionDao labQuestionDao;

    @Override
    public LabQuestion getById(Long id) {
        return labQuestionDao.find(id);
    }
}
