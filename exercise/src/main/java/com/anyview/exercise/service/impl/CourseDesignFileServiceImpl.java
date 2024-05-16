package com.anyview.exercise.service.impl;

import com.anyview.dao.FileCourseDesignExerciseDao;
import com.anyview.entity.FileStoreInformation;
import com.anyview.exercise.service.CourseDesignFileService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class CourseDesignFileServiceImpl implements CourseDesignFileService {

    @Resource
    private FileCourseDesignExerciseDao fileCourseDesignExerciseDao;

    @Override
    public FileStoreInformation getFileInformation(Long studentId, Long exerciseId) {
        return fileCourseDesignExerciseDao.getFileInformationByStudentIdAndExerciseId(studentId, exerciseId);
    }
}
