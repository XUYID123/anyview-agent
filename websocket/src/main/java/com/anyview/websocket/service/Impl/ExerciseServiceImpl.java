package com.anyview.websocket.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.ExerciseService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * @Author CZM
 * @create 2020/11/8
 */
@Service
public class ExerciseServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExerciseService {
    @Resource
    private ExerciseDao exerciseDao;
    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = exerciseDao;
    }

    @Override
    public Exercise findForChangeTime(Long eid) {
        return exerciseDao.findForChangeTime(eid);
    }
    @Override
    public void updateExerciseTime(Exercise exercise) {
        exerciseDao.updateExerciseTime(exercise);
    }

}
