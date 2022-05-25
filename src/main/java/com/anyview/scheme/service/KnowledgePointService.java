package com.anyview.scheme.service;


import com.anyview.entity.KnowledgePoint;
import com.anyview.scheme.model.dto.KnowledgePointRelationDto;
import com.anyview.scheme.model.map.KnowledgePointMapDto;
import com.anyview.service.BaseService;
import java.util.List;
import java.util.Map;

/**
 * @author pyc fzw
 * @date 2020/11/7 17:45
 */
public interface KnowledgePointService extends BaseService<Long, KnowledgePoint> {

    /**
     * 根据sectionId来获取section下所有知识点
     *
     * @param systemCourseId systemCourseId
     * @return list
     */
    List<KnowledgePoint> findBySectionId(Long systemCourseId);

    /**
     * 删除多个知识点
     *
     * @param knowledgePointIds knowledgePointIds
     * @return 是否删除或者删除不了的提示信息
     */
    String deletes(Long[] knowledgePointIds);


    /**
     * 获取整个知识点树
     * @return 课程列表（中包含章节知识点）
     */
    List<Map<String, Object>> getKnowledgePointTree();

    /**
     * 根据知识点集合id获取知识点地图
     * @param systemCourseId 知识点集合id
     * @return :
     */
    KnowledgePointMapDto getKnowledgePointMapBySystemCourseIds(List<Long> systemCourseId);

    /**
     * 通过知识点id来获取该知识点的先修和后修知识点
     * @param id 知识点id
     * @return 知识点先修List和后修list组成的json
     */
    KnowledgePointRelationDto getRelationKnowledgePoint(Long id);

    /**
     * 更新先修知识点
     * @param id : 当前知识点id
     * @param oldBeforeLearnId 旧的先修知识点Id
     * @param newBeforeLearnId 新的先修知识点id
     * @return :是否更新成功
     */
    String updateBeforeLearn(Long id, Long oldBeforeLearnId, Long newBeforeLearnId);

    /**
     * 更新后修知识点
     * @param id : 当前知识点id
     * @param oldAfterLearnId : 旧的后修知识点id
     * @param newAfterLearnId : 新的后修知识点id
     * @return : 是否更新成功
     */
    String updateAfterLearn(Long id, Long oldAfterLearnId, Long newAfterLearnId);

    /**
     * 删除一个知识点关系
     * @param beforeLearnId :先修的知识点id
     * @param afterLearnId :后修的知识点id
     * @return :是否删除成功
     */
    String deleteRelation(Long beforeLearnId, Long afterLearnId);

    /**
     * 添加知识点先修
     * @param id 要添加的知识点id
     * @param beforeLearnIds :该知识点的先修知识点id
     * @return :
     */
    String insertBeforeLearn(Long id, List<Long> beforeLearnIds);

    /**
     * 添加知识点后修
     * @param id :
     * @param afterLearnIds :
     * @return :
     */
    String insertAfterLearn(Long id, List<Long> afterLearnIds);

    /**
     * 检验知识点是否存在，不存在则抛出RuntimeException
     * @param knowledgePoints :
     */
    void knowledgePointsIsExist(List<KnowledgePoint> knowledgePoints);

    /**
     * 通过知识点number来完善知识点内容
     * @param knowledgePoints:知识点列表
     * @return 新的知识点列表
     */
    List<KnowledgePoint> setKnowledgePointByNumbers(List<KnowledgePoint> knowledgePoints);
}
