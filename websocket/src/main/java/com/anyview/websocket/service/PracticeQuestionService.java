package com.anyview.websocket.service;

import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.entity.OptionSelect;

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


}
