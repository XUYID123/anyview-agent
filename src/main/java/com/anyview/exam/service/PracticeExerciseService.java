package com.anyview.exam.service;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeExerciseScore;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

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
     * 封装分页查询结果列表
     * @param pageable 分页数据
     * @return 查询结果列表
     */
    PageInfo<?> findStudentPracticeList(AnyviewPageable pageable);

    /**
     * 获取学生练习的答案
     * @param practiceId 练习id
     * @param studentId 学生id
     * @return 获取学生练习的答案
     */
    List<PracticeQuestionExercise> getList(Long practiceId, Long studentId);

    /**
     * 获取自己的分数表
     * @param practiceId 练习id
     * @return 分数表
     */
    ResultDto<PracticeExerciseScore> getScoreInfo(Long practiceId);

    /**
     * 获取练习状态
     * @param practiceId 练习id
     * @return 状态码
     */
    ResultDto<?> getPracticeStatus(Long practiceId);
}
