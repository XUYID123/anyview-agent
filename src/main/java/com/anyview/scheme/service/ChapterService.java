package com.anyview.scheme.service;


import com.anyview.entity.Chapter;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * 	章表 - Service
 * @author panyicheng
 */
public interface ChapterService extends BaseService<Long, Chapter> {

	List<Chapter> findBySystemCourseId(Long systemCourseId);

	List<Chapter> findByName(String name);

	int deleteByName(String name);
}
