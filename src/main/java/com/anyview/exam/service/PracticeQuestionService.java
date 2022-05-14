package com.anyview.exam.service;

import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-01-20 11:27
 **/
public interface PracticeQuestionService {

    /**
     * 获取某一练习下的所有题目
     * @param practiceId     练习id
     * @param isAutoEvaluate 是否是自动批改
     * @return 某一练习下的所有题目
     */
    PracticeQuestionInfo getById(Long practiceId, Boolean isAutoEvaluate);

    /**
     * 添加题目解析
     * @param practiceQuestionListDto 传输数据dto
     * @param pqId 练习题id
     */
    void addSolution(PracticeQuestionListDto practiceQuestionListDto, Long pqId);

    /**
     * 将源选择题的选项拷贝至目标选择题
     * @param srcId 源选择题id
     * @param destId 目标选择题id
     */
    void copyOptionSelect(Long srcId, Long destId);

    /**
     * 将源练习题的知识点关联拷贝至目标练习题
     * @param srcId 源选择题id
     * @param destId 目标选择题id
     */
    void copyKnowledgePoint(Long srcId, Long destId);

    /**
     * 拷贝练习题，返回副本的id
     * @param id 源练习id
     * @return 副本id
     */
    Long copy(Long id);
}
