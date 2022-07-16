package com.anyview.scheme.service;

import com.anyview.entity.School;
import com.anyview.service.BaseService;

/**
 * @author dada
 * @date 2020/11/20-14:13
 */
public interface SchoolService extends BaseService<Long, School> {

    Long findSchoolIdbyCourseId(Long courseId);
}
