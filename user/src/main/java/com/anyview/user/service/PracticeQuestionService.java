package com.anyview.user.service;

import com.anyview.entity.PracticeQuestion;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-06-06 20:17
 **/
public interface PracticeQuestionService extends BaseService<Long, PracticeQuestion> {

    /**
     * 根据实验题找到其中附带的练习题列表
     * @param lqId 实验题id
     * @return 实验题练习题目list
     */
    List<PracticeQuestion> findByLabQuestionId(Long lqId);
}
