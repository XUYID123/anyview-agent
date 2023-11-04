package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;

import java.util.List;

/**
 * @author cjm
 * @date 2023-10-21 21:38
 */
public interface CourseDesignAndKnowledgePointDao {
    /**
     * 通过courseDesignId获取知识点集合
     * @param courseDesignId 课程设计题id
     * @return 知识点集合
     */
    List<KnowledgePoint> findKnowledgePointByCourseDesignId(Long courseDesignId);


}
