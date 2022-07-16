package com.anyview.user.service;

import com.anyview.entity.Exercise;
import com.anyview.entity.LabExercise;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-06-01 16:55
 **/
public interface LabExerciseService extends BaseService<Long, LabExercise> {

    void insertWithNotCheck(LabExercise labExercise);

    List<LabExercise> findBySCV(Long studentId, Long classId, Long schemeId);
}
