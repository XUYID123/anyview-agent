package com.anyview.websocket.service;

import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;

import java.util.Map;

/**
 * @Author CZM
 * @create 2020/11/8
 */
public interface ExerciseService extends BaseService<Long, Exercise> {

    Exercise findForChangeTime(Long eid);

    void updateExerciseTime(Exercise exercise);
}
