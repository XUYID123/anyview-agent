package com.anyview.gdb.service;

import com.anyview.entity.Exercise;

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

//    void updateStatus(int sid);
//
//    void saveExam(int eid);
}
