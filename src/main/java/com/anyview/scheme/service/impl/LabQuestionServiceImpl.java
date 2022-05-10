package com.anyview.scheme.service.impl;

import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.service.impl.BaseServiceImpl;

/**
 * 实验题的service
 * @author fzw
 * @date 2022-05-10 14:48
 */
public class LabQuestionServiceImpl  extends BaseServiceImpl<Long, LabQuestion> implements LabQuestionService {
    @Override
    protected void setBaseDao() {

    }
}
