package com.anyview.exercise.service;

public interface ExerciseComplexityService {

    /**
     * 计算学生代码的复杂度
     * @param eid 学生练习id
     */
    void calculateComplexity(Long eid);


}
