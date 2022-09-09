package com.anyview.exercise.service;

import com.anyview.entity.Question;
import com.anyview.service.BaseService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface QuestionService extends BaseService<Long, Question> {

    /**
     * 根据多个题目pid查询
     * @param pids pids
     */
    List<Question> simpleFindByPids(List<Long> pids);

    /**
     * 根据题目id获取实体
     * @param pId 题目id
     * @return
     */
    Question getById(Long pId);

    /**
     * 获取题目部分信息
     * @param problemId 题目id
     * @return 题目的内容、系统答案
     */
    Map<String, String> findByProblemId(Long problemId);
}
