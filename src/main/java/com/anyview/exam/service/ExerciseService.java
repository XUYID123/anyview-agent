package com.anyview.exam.service;

import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * @Author CZM
 * @create 2020/11/8
 */
public interface ExerciseService extends BaseService<Long, Exercise> {

    Map<String, String> getAnswerByExerciseId(Long exerciseId);

    Exercise findForChangeTime(Long eid);

    void updateExerciseTime(Exercise exercise);
}
