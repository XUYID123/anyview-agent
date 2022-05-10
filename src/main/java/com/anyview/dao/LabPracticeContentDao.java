package com.anyview.dao;

import com.anyview.entity.LabPracticeContent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-10 14:17
 **/
public interface LabPracticeContentDao {

    /**
     * 查找实验练习题内容
     * @param practiceQuestionId 练习题id
     * @param labQuestionId      实验题题目id
     * @return 练习题内容
     */
    LabPracticeContent findByPracticeQuestionIdAndLabQuestionId(@Param("practiceQuestionId") Long practiceQuestionId,
                                                                @Param("labQuestionId") Long labQuestionId);

    /**
     * 查找一道实验题的所有练习题内容
     * @param labQuestionId 实验题题目id
     * @return 练习题内容集合
     */
    List<LabPracticeContent> findByLabQuestionId(@Param("labQuestionId") Long labQuestionId);
}
