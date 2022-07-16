package com.anyview.user.service;

import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface SchemeService extends BaseService<Long, Scheme> {

	List<Scheme> findByCourseId(Long courseId);
}
