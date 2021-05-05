package com.anyview.gdb.service.impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.gdb.service.ExerciseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:52
 */
@Service
public class ExerciseServiceImpl implements ExerciseService {

    private final ExerciseDao exerciseDao;

    @Autowired
    public ExerciseServiceImpl(ExerciseDao exerciseDao) {
        this.exerciseDao = exerciseDao;
    }

//    @Override
//    public Integer getStuExerciseNum(Integer sid) {
//        return exerciseDao.getStuExerciseCount(sid);
//    }

//    @Override
//    public Exercise getExercise(Integer questionId, Integer schemeId, Integer sid) {
//        List<Exercise> exercises = exerciseDao.getExercise(questionId, schemeId, sid);
//        if (exercises.size() == 0) {
//            return null;
//        } else {
//            return exercises.get(0);
//        }
//    }

//    @Override
//    public Exercise getById(Long id) {
//        return exerciseDao.getExerciseContent(id);
//    }

    @Override
    public int updateExercise(Exercise exercise1) {
        return exerciseDao.saveExercise1(exercise1);
    }

    @Override
    public Exercise getExercise(int eid) {
        return exerciseDao.getExerciseByEid(eid);
    }

    @Override
    public void saveRandom(Exercise exercise) {
        exerciseDao.saveRandom(exercise);
    }

    @Override
    public void savePastCode(Exercise exercise) {
        exerciseDao.savePastCode(exercise);
    }

    @Override
    public void savePoints(Exercise exercise) {
        exerciseDao.savePoints(exercise);
    }

//    @Override
//    public void updateStatus(int sid) {
//        exerciseDao.updateStatus(sid);
//    }
//
//    @Override
//    public void saveExam(int eid) {
//        exerciseDao.saveExam(eid);
//    }
}
