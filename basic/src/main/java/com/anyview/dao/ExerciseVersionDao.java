package com.anyview.dao;

import com.anyview.entity.ExerciseVersion;

/**
 * @author: lintao
 * @date: 2024/1/12 14:00
 * @description:
 */
public interface ExerciseVersionDao extends BaseDao<Long, ExerciseVersion>{

   Long insert(ExerciseVersion exerciseVersion);


}
