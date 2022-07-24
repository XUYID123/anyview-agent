package com.anyview.dao;


import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.PracticeQuestionKnowledgePoint;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 练习题和知识关联的dao
 * @author fzw
 * @date 2021-11-02 19:25
 */
public interface PracticeQuestionAndKnowledgePointDao {


    /**
     * 删除一个练习题-知识点关系
     * @param practiceQuestionId :
     * @param knowledgePointId   :
     * @return :
     */
    int delete(@Param("practiceQuestionId") Long practiceQuestionId,
               @Param("knowledgePointId") Long knowledgePointId, @Param("weight") Float weight);

    /**
     * 根据练习题id来删除关系
     *
     * @param practiceQuestionId:
     * @return :
     */
    int deleteByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 添加一个练习题-知识点关系
     *
     * @param practiceQuestionId:
     * @param knowledgePointId:
     * @return :
     */
    int insert(@Param("practiceQuestionId") Long practiceQuestionId,
               @Param("knowledgePointId") Long knowledgePointId);

    /**
     * 添加多个关系
     *
     * @param practiceQuestionId:
     * @param knowledgePoints:
     * @return :
     */
    int insertList(@Param("practiceQuestionId") Long practiceQuestionId,
                   @Param("knowledgePoints") List<KnowledgePoint> knowledgePoints);

    /**
     * 批量插入
     * @param practiceQuestionKnowledgePoints 知识点关联
     */
    void insertBatch(@Param("practiceQuestionKnowledgePoints") List<PracticeQuestionKnowledgePoint> practiceQuestionKnowledgePoints);

    /**
     * 通过练习题id来获取该练习题关联的知识点集合名称
     * @param practiceQuestionId 练习题id
     * @return 知识点集合名称
     */
    List<String> getKnowledgePointNameByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 通过练习题id来获取知该练习题关联知识点集合id
     * @param practiceQuestionId 练习题id
     * @return 知识点集合id
     */
    List<Long> getKnowledgePointIdByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据练习题id来获取与之相关的所有知识点
     * @param practiceQuestionId:
     * @return :
     */
    List<KnowledgePoint> findKnowledgePointByPracticeQuestionId(Long practiceQuestionId);

     /** 获取权重
     * @param id 练习题id
     * @return 知识点集合
     */
    List<PracticeQuestionKnowledgePoint> findByPracticeQuestionId(@Param("id") Long id);
}