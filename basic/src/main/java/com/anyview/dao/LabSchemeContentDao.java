package com.anyview.dao;

import com.anyview.entity.LabSchemeContent;
import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;

import java.util.List;
import java.util.Map;

/**
 * 实验题的schemeContentDao
 * @author fzw
 * @date 2022-05-16 11:50
 */
public interface LabSchemeContentDao extends BaseDao<Long, LabSchemeContent> {

    /**
     * 更新实验题作业表中的题目的分值
     * @param questionId：题目id
     * @param schemeId： 作业表id
     * @param score 分值
     * @return 更新条数
     */
    Long updateScoreByLabQuestionIdAndSchemeId(
            Long questionId,
            Long schemeId,
            Float score
    );


    /**
     * 根据schemeId和实验题id，删除一个labSchemeContent
     * @param schemeId ： 作业表id
     * @param questionId ：实验题id
     */
    void deleteBySchemeIdAndQuestionId(Long schemeId, Long questionId);

}
