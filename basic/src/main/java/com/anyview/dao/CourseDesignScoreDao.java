package com.anyview.dao;

import com.anyview.entity.CourseDesignScore;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author hjq
 * @date 2023/11/28 22:25
 */
public interface CourseDesignScoreDao extends BaseDao<Long, CourseDesignScore>{

    List<CourseDesignScore> findByStudentId(@Param("studentId") Long studentId);
}
