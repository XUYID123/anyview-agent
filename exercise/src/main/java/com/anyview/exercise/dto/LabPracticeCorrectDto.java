package com.anyview.exercise.dto;

import com.anyview.entity.LabScore;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.entity.ScoreTable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 实验题批改-代表一个人的数据
 * @author Makonike
 * @date 2022-08-09 0:29
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabPracticeCorrectDto {

    /** 该实验题的所有练习题答案 **/
    private List<PracticeQuestionExercise> exerciseList;

    /** 实验题分数相关信息 **/
    private List<LabScore> labScores;

    /** 对一门课程编排的总体评价 **/
    private ScoreTable scoreTable;
}
