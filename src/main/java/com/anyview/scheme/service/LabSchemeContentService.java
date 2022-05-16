package com.anyview.scheme.service;

import com.anyview.entity.LabSchemeContent;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * 实验作业表内容的service
 * @author fzw
 * @date 2022-05-16 15:46
 */
public interface LabSchemeContentService extends BaseService<Long, LabSchemeContent> {

    /**
     * 添加编程题到作业表
     * @param schemeId: 作业表id
     * @param questionIds: 题目id
     * @param scores: 题目分值
     * @return 添加题目数量
     */
    Integer addLabQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores);

    /**
     * 删除scheme中多个题目
     * @param schemeId schemeId
     * @param questionIdList 题目ids
     */
    void deleteAll(Long schemeId, List<Long> questionIdList);

}
