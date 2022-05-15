package com.anyview.gdb.service;

import com.anyview.entity.Exercise;

/**
 * @author 欧家骏
 */
public interface LabExerciseService {
    /**
     * 获取做题数据
     * @param eid 做题数据id
     * @return 做题数据
     */
    Exercise getExercise(int eid);

}
