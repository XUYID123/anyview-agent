package com.anyview.user.service;

import com.anyview.entity.CourseDesignScore;
import com.anyview.service.BaseService;

import java.util.Arrays;
import java.util.List;

/**
 * @author hjq
 * @date 2023/11/29 13:07
 */
public interface CourseDesignScoreService extends BaseService<Long, CourseDesignScore> {
    List<CourseDesignScore> findByStudentId(Long studentId);
}
