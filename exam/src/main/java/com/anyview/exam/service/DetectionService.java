package com.anyview.exam.service;

import com.anyview.entity.PracticeQuestionExercise;

/**
 * @author HONOR
 * @date 2023/2/8 18:08
 */
public interface DetectionService {
    /**
     * 学生答案合理性检验
     * 检验规则是：获取到题目中的函数头，看学生答案是否包含这个函数头
     * @param pqe
     * @return 有效或无效
     */
    Boolean isValidDetection(PracticeQuestionExercise pqe);

    /**
     * 实验题旁边练习题的代码检测
     * @param
     */
    void detectPracticeQuestion(PracticeQuestionExercise pqe,Long id);
}
