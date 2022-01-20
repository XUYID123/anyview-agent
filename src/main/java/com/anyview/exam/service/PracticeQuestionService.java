package com.anyview.exam.service;

import com.anyview.dto.PracticeQuestionListDto;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-01-20 11:27
 **/
public interface PracticeQuestionService {

    /**
     * 获取某一练习下的所有题目
     * @param practiceId 练习id
     * @return 某一练习下的所有题目
     */
    List<PracticeQuestionListDto> getById(Long practiceId);
}
