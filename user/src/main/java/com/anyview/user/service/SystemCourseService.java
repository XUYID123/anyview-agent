package com.anyview.user.service;

import com.anyview.entity.SystemCourse;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/11/5 21:16
 */
public interface SystemCourseService extends BaseService<Long, SystemCourse> {

	List<SystemCourse> findByCourseId(Long courseId);
}
