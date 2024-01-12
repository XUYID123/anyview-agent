package com.anyview.gdb.service.impl;

import com.anyview.dao.ExerciseVersionDao;
import com.anyview.entity.ExerciseVersion;
import com.anyview.gdb.service.ExerciseVersionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author: lintao
 * @date: 2024/1/12 16:50
 * @description:
 */
@Service
public class ExerciseVersionServiceImpl implements ExerciseVersionService {

    @Autowired
    private ExerciseVersionDao exerciseVersionDao;

    @Override
    public int insertExerciseVersion(ExerciseVersion exerciseVersion) {
       return Math.toIntExact(exerciseVersionDao.insert(exerciseVersion));
    }
}
