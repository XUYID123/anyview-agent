package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 课程设计题和知识点关联的dao
 * @author hxj
 * @date 2023-10-23
 */
public interface CourseDesignQuestionAndKnowledgePointDao {

    /**
     * 根据课程设计题题id来删除关系
     * @param cId: 课程设计题id
     * @return : 删除的数量
     */
    int deleteByCourseDesignQuestionId(@Param("courseDesignQuestionId") Long cId);
    
    /**
     * 添加多个关系
     * @param cId: 课程设计题id
     * @param knowledgePoints: 多个知识点
     * @return : 增加数量
     */
    int insertList(@Param("courseDesignQuestionId") Long cId, @Param("knowledgePoints") List<KnowledgePoint> knowledgePoints);

    /**
     * 通过courseDesignId获取知识点集合
     * @param courseDesignQuestionId 课程设计题id
     * @return 知识点集合
     */
    List<KnowledgePoint> findKnowledgePointByCourseDesignQuestionId(Long courseDesignQuestionId);

    /**
     * 通过课程设计题id来获取该课程设计题关联的知识点名称集合
     * @param courseDesignQuestionId 课程设计题id
     * @return 知识点名称的集合
     */
    List<String> getKnowledgePointNameByCourseDesignQuestionId(Long courseDesignQuestionId);
}
