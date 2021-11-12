package com.anyview.scheme.service;


import com.anyview.entity.Chapter;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * 	章表 - Service
 * @author panyicheng
 */
public interface ChapterService extends BaseService<Long, Chapter> {

    /**
     * 根据系统课程id来获取该系统课程下的所有章
     * @param systemCourseId systemCourseId
     * @return List
     */
	List<Chapter> findBySystemCourseId(Long systemCourseId);

    /**
     * 通过章名称来获取章
     * @param name name
     * @return list
     */
	List<Chapter> findByName(String name);


}
