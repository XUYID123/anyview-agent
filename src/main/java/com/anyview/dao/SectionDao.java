package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;

import java.util.List;

/**
 * 节表 - Dao
 *
 * @author panyicheng
 */
public interface SectionDao extends BaseDao<Long,Section>{

	List<Section> findByChapterId(Long systemCourseId);

    List<Section> findBySystemCourseId(Long courseId);

    List<KnowledgePoint> findKpByNumber(List<String> numbers);

    List<Section> findKpById(Long id);

}
