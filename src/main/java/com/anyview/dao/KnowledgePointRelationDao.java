package com.anyview.dao;

import com.anyview.entity.KnowledgePointRelation;
import java.util.List;

/**
 * 知识点关系dao
 * @author fzw
 * @date 2021-11-25 16:37
 */
public interface KnowledgePointRelationDao {

    /**
     * 根据id删除一个知识点关系
     * @param relation :
     * @return :
     */
    int delete(KnowledgePointRelation relation);


    /**
     *  添加一个练习题-知识点关系
     * @param relation:
     * @return :
     */
    int insert(KnowledgePointRelation relation);

    /**
     * 添加多个关系
     * @param relations:
     * @return :
     */
    int insertList(List<KnowledgePointRelation> relations);

    /**
     * 根据systemCourseId来获取所关联的所有知识点关系
     * @param systemCourseId:知识点集合id
     * @return ：
     */
    List<KnowledgePointRelation> findBySystemCourseId(Long systemCourseId);

    /**
     * 根据系统课程id来删除该系统课程id下所有知识点关系
     * @param systemCourseId:
     * @return :
     */
    int deleteBySystemCourseId(Long systemCourseId);

}
