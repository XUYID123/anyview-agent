package com.anyview.entity;

import com.anyview.dto.PracticeQuestionListDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实验题的练习题内容
 * 包含了题目的次序，联系id，最大分值
 * @author Makonike
 * @date 2022-05-10 14:11
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabPracticeContent {

    private Long labPracticeContentId;

    /** 在一道实验题中的次序，是连续的 **/
    private Integer order;

    private Long labQuestionId;

    private Long practiceQuestionId;

    /** 最大分值 **/
    private Integer point;

    /* 非数据库字段 */

    private PracticeQuestionExercise pqe;

    private PracticeQuestionListDto pqd;

    private PracticeQuestion pq;
}
