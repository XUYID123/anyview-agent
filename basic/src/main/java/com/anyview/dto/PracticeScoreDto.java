package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用于批改练习赋分的数据传输类
 * @author Makonike
 * @date 2022-01-18 21:36
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeScoreDto {

    /** 练习题id **/
    private Long practiceQuestionId;

    /** 学生id **/
    private Long studentId;

    /** 分数 **/
    private Integer score;

    /** 实验题答案id，用于查找分数表 **/
        private Long labExerciseId;
}
