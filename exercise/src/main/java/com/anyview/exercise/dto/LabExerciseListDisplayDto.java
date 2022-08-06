package com.anyview.exercise.dto;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.StuLabScore;
import com.anyview.entity.LabQuestion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-08-06 22:28
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabExerciseListDisplayDto {

    /** 学生做题信息 **/
    private AnyviewPageInfo<StuLabScore> studentData;

    /** 作业表id **/
    private Long schemeId;

    /** 作业表名 **/
    private String schemeName;

    private Long courseId;

    private String courseName;

    /** 题目信息 **/
    private List<LabQuestion> labQuestions;
}
