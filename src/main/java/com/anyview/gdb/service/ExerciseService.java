package com.anyview.gdb.service;

import com.anyview.entity.Exercise;

import java.util.List;
import java.util.Map;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:51
 */
public interface ExerciseService {

//    Integer getStuExerciseNum(Integer sid);
//
//    Exercise getExercise(Integer questionId, Integer schemeId, Integer sid);
//
//    Exercise getById(Long id);

    Exercise getExercise(int eid);

    int updateExercise(Exercise exercise1);

    void saveRandom(Exercise exercise);

    void savePastCode(Exercise exercise);

    void savePoints(Exercise exercise);

    /**
     * 获取作业答案中的观测点
     * @param exercise 做题数据
     * @return 观测点集合
     */
    List<String> getExerciseWatchPoints(Exercise exercise);

    /**
     * 根据问题更新时间决定是否重置做题数据
     * @param exercise 做题数据
     */
    void resetExerciseWorkDataAccordingToQuestionUpdateTime(Exercise exercise);
//    void updateStatus(int sid);
//
//    void saveExam(int eid);
}
