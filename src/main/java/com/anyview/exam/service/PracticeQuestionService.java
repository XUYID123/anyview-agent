package com.anyview.exam.service;

import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.entity.OptionSelect;
import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestionExercise;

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
     * 根据练习内容初始化一道题目
     * @param e         练习内容
     * @param studentId 学生id
     * @return 初始化完成的练习答案
     */
    PracticeQuestionExercise initSingle(PracticeContent e, Long studentId);

    /**
     * json字符串转换实体
     * @param os 选项实体
     */
    void jsonString2Component(OptionSelect os);

    /**
     * 获取选项列表
     * @param pqId 练习题id
     * @return 选项列表
     */
    List<OptionSelect> getOptionSelectList(Long pqId);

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
