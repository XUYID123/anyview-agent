package com.anyview.gdb.service;

import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;

/**
 * @author ojj
 */
public interface LabQuestIonService {

    String getQuestionContentById(Long questionId);

    LabQuestion getById(Long id);
}
