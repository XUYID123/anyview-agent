package com.anyview.dao;


import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;

import java.util.List;

/**
 * 章表 - Dao
 *
 * @author panyicheng
 */
public interface ChapterDao extends BaseDao<Long, Chapter> {
   //Chapter findByNumberAndCourse(String number, Long courseId);
   List<Chapter> findBySystemCourseId(Long systemCourseId);

   List<KnowledgePoint> findKpByNumber(List<String> numbers);

   List<Chapter> findByName(String name);

   int deleteByName(String name);
}
