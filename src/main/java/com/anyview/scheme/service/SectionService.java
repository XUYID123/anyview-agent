package com.anyview.scheme.service;


import com.anyview.entity.Section;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * 节表 - Service
 * @author panyicheng
 */
public interface SectionService extends BaseService<Long, Section> {

  List<Section> findByChapterId(Long systemCourseId);

  List<Section> findKpById(Long id);

  List<Section> findBySystemCourseId(Long courseId);
}
