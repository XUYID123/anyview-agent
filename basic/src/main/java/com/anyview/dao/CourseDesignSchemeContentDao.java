package com.anyview.dao;

import com.anyview.entity.CourseDesignSchemeContent;
import com.anyview.entity.LabSchemeContent;
import org.apache.ibatis.annotations.Param;

/**
 * 课程设计题的schemeContentDao
 * @author hxj
 * @date 2023-11-15
 */
public interface CourseDesignSchemeContentDao extends BaseDao<Long, CourseDesignSchemeContent> {

    /**
     * 更新课程设计题作业表中的题目的分值
     * @param questionId：题目id
     * @param schemeId： 作业表id
     * @param score 分值
     * @return 更新条数
     */
    Long updateScoreByCourseDesignQuestionIdAndSchemeId(@Param("questionId") Long questionId, @Param("schemeId") Long schemeId, @Param("score") Float score);

    /**
     * 根据schemeId和课程设计题id，删除一个courseDesignSchemeContent
     * @param schemeId ： 作业表id
     * @param questionId ：课程设计题id
     */
    void deleteBySchemeIdAndQuestionId(Long schemeId, Long questionId);
}
