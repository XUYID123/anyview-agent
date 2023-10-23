package com.anyview.gdb.service.impl;

import com.anyview.dao.LabQuestionDao;
import com.anyview.entity.LabQuestion;
import com.anyview.gdb.service.LabQuestionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * @author 欧家骏
 */
@Service
public class LabQuestionServiceImpl implements LabQuestionService {

    @Resource
    LabQuestionDao labQuestionDao;

    @Override
    public LabQuestion getById(Long id) {
        return labQuestionDao.find(id);
    }
}
