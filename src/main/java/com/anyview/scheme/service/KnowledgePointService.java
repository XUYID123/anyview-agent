package com.anyview.scheme.service;


import com.anyview.entity.KnowledgePoint;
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
    KnowledgePointMapDto getKnowledgePointMapBySystemCourseId(Long systemCourseId);

}
