package com.anyview.exam.service;

import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author Makonike
 * @date 2021-11-21 11:16
 **/
public interface PracticeExerciseService extends BaseService<Long, Practice> {

    /**
     * 学生提交练习
     * @param practiceId 练习id
     * @param practiceQuestionExercises 学生答案
     * @param studentId 学生id
     * @return resultDto
     */
    ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId);

    /**
     * 获取学生练习的答案
     * @param practiceId 练习id
     * @param studentId 学生id
     * @return 获取学生练习的答案
     */
    List<PracticeQuestionExercise> getList(Long practiceId, Long studentId);

    /**
     * 获取某一练习下的所有题目
     * @param practiceId 练习id
     * @return 某一练习下的所有题目
     */
    List<PracticeQuestionListDto> getById(Long practiceId);

    /**
     * 自动批改练习
     * @param practiceId 练习id
     * @return 是否成功
     */
    boolean autoEvaluatePractice(Long practiceId);
}
