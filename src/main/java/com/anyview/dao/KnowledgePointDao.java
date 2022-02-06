package com.anyview.dao;

import com.anyview.entity.KnowledgePoint;
import java.util.List;
import java.util.Map;

/**
 * 知识点dao
 * @author fzw
 */
public interface KnowledgePointDao extends BaseDao<Long, KnowledgePoint>{


    /**
     * 知识点的等值查询，用于获取需要知识点
     * @param params 知识点可以传递的查询的参数，可以选传
     * systemCourseId 知识点集合id
     * name: 知识点名称
     * id: 知识点id
     * number: 知识点编号模糊查询
     * numbers: 知识点编号集合，这个传递一个知识点的编号的list
     * sectionId: 知识点所属的节id
     * chapterId: 知识点所属的节id
     * questionId: 用到该知识点的题库id
     * sortPropertyName: 用于排序的列名
     * sortRule: 排序规则
     * @return 需要的知识点list
     */
    @Override
    List<KnowledgePoint> findByPage(Map<String, ?> params);

    /**
     * 通过章id来获取该章下所有知识点
     * @param sectionId sectionId
     * @return list
     */
    List<KnowledgePoint> findBySectionId(Long sectionId);

    /**
     * 通过多个ChapterNumber来获取知识点
     * @param numbers 多个ChapterNumber
     * @return 合适这些chapterNumber下的知识点
     */
    List<KnowledgePoint> findByChapterNumbers(List<String> numbers);

    /**
     * 通过多个SectionNumber来获取知识点
     * @param numbers 多个SectionNumber
     * @return 这些sectionNumbers下所有知识点
     */
    List<KnowledgePoint> findBySectionNumbers(List<String> numbers);

    /**
     * 通过知识点id来获取该知识点对应的节id
     * @param knowledgePointId knowledgePointId
     * @return 该知识点对应的节id
     */
    Long findSectionIdByKnowledgePointId(Long knowledgePointId);

    /**
     * 通过节id来获取该节下所含有的知识点id
     * @param sectionId sectionId
     * @return 该节下所有知识点id
     */
    List<Long> findKnowledgePointIdBySectionId(Long sectionId);

    /**
     * 根据练习题id来获取与之相关的所有知识点
     * @param practiceQuestionId:
     * @return :
     */
    List<KnowledgePoint> findByPracticeQuestionId(Long practiceQuestionId);

    /**
     * 根据知识点number来获取该number对应的id
     * @param number :
     * @return :
     */
    Long findIdByNumber(String number);

    /**
     * 通过id来获取这个知识点的先修知识点
     * @param id : 知识点id
     * @return ：该知识点的先修知识点
     */
    List<KnowledgePoint> findBeforeLearnKnowledgePoint(Long id);

    /**
     * 获取根据id来获取这个知识点的后修知识点
     * @param id : 知识点id
     * @return : 该知识点的后修知识点
     */
    List<KnowledgePoint> findAfterLearnKnowledgePoint(Long id);

}
