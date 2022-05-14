package com.anyview.exam.service;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeExerciseScore;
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
     * 学生提交实验题练习
     * @param user 提交用户
     * @param pqe  练习答案
     * @return resultDto
     */
    ResultDto<?> submitForLab(UserInfo user, PracticeQuestionExercise pqe);

    /**
     * 获取一个实验题的所有练习题答案
     * 已批改的会返回正确答案
     * @param user           用户
     * @param labExerciseId  实验题答案id
     * @return resultDto
     */
    ResultDto<?> getLabPracticeExercises(UserInfo user, Long labExerciseId);

    /**
     * 获取一个实验题所有关联的练习题题目
     * @param user           指定获取用户
     * @param labQuestionId  实验题答案id
     * @return resultDto
     */
    ResultDto<?> getLabPracticeQuestions(UserInfo user, Long labQuestionId);

    Integer autoEvaluate(PracticeQuestionExercise pqe);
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
