package com.anyview.dto;

import com.anyview.entity.PracticeExerciseScore;
import com.anyview.entity.PracticeQuestionExercise;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-01-20 11:11
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeStudentCorrect {

    /** 学生id **/
    private Long studentId;

    /** 班级号 **/
    private Long classId;

    /** 班级姓名 **/
    private String className;

    /** 学号 **/
    private String studentNo;

    /** 学生姓名 **/
    private String studentName;

    /** 性别 **/
    private String sex;

    /** 总分数 **/
    private PracticeExerciseScore practiceExerciseScore;

    /** 完成题数 **/
    private Integer completeNum;

    /** 各题答案和评分情况 **/
    private List<PracticeQuestionExercise> practiceQuestionExercises;
}
