package com.anyview.exercise.service;

import com.anyview.entity.LabQuestion;
import com.anyview.service.BaseService;

import java.util.Map;

/**
 * @author Makonike
 * @date 2022-08-07 22:16
 **/
public interface LabQuestionService extends BaseService<Long, LabQuestion> {

    /**
     * 获取题目部分信息
     * @param problemId 题目id
     * @return 题目的内容
     */
    Map<String, String> simpleFindByProblemId(Long problemId);

}
