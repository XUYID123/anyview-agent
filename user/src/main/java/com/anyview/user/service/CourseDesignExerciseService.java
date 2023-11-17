package com.anyview.user.service;

import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.LabExercise;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author hxj
 * @date 2023-11-17
 **/
public interface CourseDesignExerciseService extends BaseService<Long, CourseDesignExercise> {

    void insertWithNotCheck(CourseDesignExercise courseDesignExercise);

    List<CourseDesignExercise> findBySCV(Long studentId, Long classId, Long schemeId);
}
