package com.anyview.dao;

import com.anyview.entity.CourseDesignExercise;

import java.util.List;


/**
 * @author: lintao
 * @date: 2024/5/12 12:34
 * @description:
 */

public interface CourseDesignExerciseNewDao extends BaseDao<Long, CourseDesignExercise>{


    void saveCode(List<CourseDesignExercise> list);


}
