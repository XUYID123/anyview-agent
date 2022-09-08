package com.anyview.scheme.service;

import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author wjh
 */
public interface ExerciseService extends BaseService<Long, Exercise> {

	Exercise getExercise(
            Long questionId,
            Long schemeId,
            Long sid
    );

	List<Exercise> findBySCV(
            Long studentId,
            Long classId,
            Long schemeId
    );

}
