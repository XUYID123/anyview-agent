package com.anyview.dao;

import com.anyview.entity.KnowledgePointRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识点关系dao
 * @author fzw
 * @date 2021-11-25 16:37
 */
public interface KnowledgePointRelationDao {

    /**
     * 通过知识点id获取该知识点的先修知识点名称集合
     * @param knowledgePointId 知识点id
     * @return 先修知识点名称
     */
    List<String> findBeforeLearnKnowledgePointNames(Long knowledgePointId);

    /**
     * 计算该知识点关系的个数
     * @param relation :
     * @return ：
     */
    int count(KnowledgePointRelation relation);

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
     * @param systemCourseIds:知识点集合id
     * @return ：
     */
    List<KnowledgePointRelation> findBySystemCourseIds(List<Long> systemCourseIds);

    /**
     * 根据系统课程id来删除该系统课程id下所有知识点关系
     * @param systemCourseId:
     * @return :
     */
    int deleteBySystemCourseId(Long systemCourseId);


    /**
     * 修改知识点的先修关系
     * @param id :当前知识点id
     * @param oldBeforeLearnId : 旧的先修知识点id
     * @param newBeforeLearnId : 新的先修知识点id
     * @return :更新行数
     */
    int updateBeforeLearn(@Param("id") Long id, @Param("oldBeforeLearnId") Long oldBeforeLearnId, @Param("newBeforeLearnId") Long newBeforeLearnId);

    /**
     * 修改知识点的后修关系
     * @param id :
     * @param oldAfterLearnId ：
     * @param newAfterLearnId :
     * @return :
     */
    int updateAfterLearn(@Param("id") Long id, @Param("oldAfterLearnId") Long oldAfterLearnId, @Param("newAfterLearnId") Long newAfterLearnId);

    /**
     * 添加知识点先修关系
     * @param id :
     * @param beforeLearnIds :
     * @return :
     */
    int insertBeforeLearns(@Param("id") Long id, @Param("beforeLearnIds") List<Long> beforeLearnIds);

    /**
     * 添加知识点的后修关系
     * @param id :
     * @param afterLearnIds :
     * @return :
     */
    int insertAfterLearns(@Param("id") Long id, @Param("afterLearnIds") List<Long> afterLearnIds);

    /**
     * 判断计算afterLearnId存在于数据库中的数量
     * @param id ：
     * @param afterLearnIds ：
     * @return ：
     */
    int countAfterLearns(@Param("id") Long id, @Param("afterLearnIds") List<Long> afterLearnIds);

    /**
     * 断计算beforeLearnId存在于数据库中的数量
     * @param id :
     * @param beforeLearnIds :
     * @return ：
     */
    int countBeforeLearns(@Param("id") Long id, @Param("beforeLearnIds") List<Long> beforeLearnIds);
}
