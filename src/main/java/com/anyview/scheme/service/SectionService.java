package com.anyview.scheme.service;


import com.anyview.entity.Section;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * 节表 - Service
 * @author panyicheng
 */
public interface SectionService extends BaseService<Long, Section> {

    /**
     * 根据ChapterId来获取该chapter下所有section
     * @param systemCourseId systemCourseId
     * @return list
     */
    List<Section> findByChapterId(Long systemCourseId);

    List<Section> findBySystemCourseId(Long courseId);
}
