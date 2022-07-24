package com.anyview.dao;


import com.anyview.entity.KnowledgePoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 实验题关联知识点dao
 * @author fzw
 * @date 2022-05-09 17:42
 */
public interface LabQuestionAndKnowledgePointDao {

    /**
     * 删除一个实验题-知识点关系
     * @param lId : 实验题id
     * @param kId : 知识点id
     * @param weight: 权重
     * @return :
     */
    int delete(@Param("labQuestionId") Long lId,
               @Param("knowledgePointId") Long kId, @Param("weight") Float weight);

    /**
     * 根据实验题题id来删除关系
     * @param lId: 实验题id
     * @return : 删除的数量
     */
    int deleteByLabQuestionId(@Param("labQuestionId") Long lId);

    /**
     * 添加一个实验题-知识点关系
     * @param lId: 实验题id
     * @param kId: 知识点id
     * @return : 增加的数量
     */
    int insert(@Param("labQuestionId") Long lId, @Param("knowledgePointId") Long kId);

    /**
     * 添加多个关系
     * @param lId: 实验题id
     * @param knowledgePoints: 多个知识点
     * @return : 增加数量
     */
    int insertList(@Param("labQuestionId") Long lId, @Param("knowledgePoints") List<KnowledgePoint> knowledgePoints);

    /**
     * 通过实验题id来获取该实验题关联的知识点集合名称
     * @param lId 实验题id
     * @return 知识点集合名称
     */
    List<String> getKnowledgePointNameByLabQuestionId(@Param("labQuestionId") Long lId);

    /**
     * 通过实验题id来获取知该实验题关联知识点集合id
     * @param lId 实验题id
     * @return 知识点集合id
     */
    List<Long> getKnowledgePointIdByLabQuestionId(@Param("labQuestionId") Long lId);

    /**
     * 通过labQuestionId获取知识点集合
     * @param labQuestionId ：
     * @return ：
     */
    List<KnowledgePoint> findKnowledgePointByLabQuestionId(Long labQuestionId);

}
