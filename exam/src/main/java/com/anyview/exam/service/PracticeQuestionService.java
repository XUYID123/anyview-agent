package com.anyview.exam.service;

import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestionExercise;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-01-20 11:27
 **/
public interface PracticeQuestionService {

    /**
     * 获取某一练习下的所有题目
     * @param practiceId     练习id
     * @param isAutoEvaluate 是否是自动批改
     * @return 某一练习下的所有题目
     */
    PracticeQuestionInfo getById(Long practiceId, Boolean isAutoEvaluate);

    /**
     * 根据练习内容初始化一道题目
     * @param e         练习内容
     * @param studentId 学生id
     * @return 初始化完成的练习答案
     */
    PracticeQuestionExercise initSingle(PracticeContent e, Long studentId);

    /**
     * 添加题目解析
     * @param practiceQuestionListDto 传输数据dto
     * @param pqId 练习题id
     */
    void addSolution(PracticeQuestionListDto practiceQuestionListDto, Long pqId);
}
