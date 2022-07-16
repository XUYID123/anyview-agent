package com.anyview.user.service.impl;

import com.anyview.dao.PracticeExerciseDao;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.user.service.PracticeExerciseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author Makonike
 * @date 2022-06-06 21:04
 **/
@Service
public class PracticeExerciseServiceImpl implements PracticeExerciseService {

    @Autowired
    private PracticeExerciseDao practiceExerciseDao;

    @Override
    public void insertExercise(PracticeQuestionExercise pqe) {
        practiceExerciseDao.insertExercise(pqe);
    }
}
