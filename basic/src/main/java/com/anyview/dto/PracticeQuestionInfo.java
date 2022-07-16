package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 单个练习的所有题目的信息
 * @author Makonike
 * @date 2022-03-17 22:28
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionInfo {

    /** 封装了练习的每一道问题信息 **/
    private List<PracticeQuestionListDto> practiceQuestionList;

    /** 课程名 **/
    private String courseName;

    /** 练习作业名 **/
    private String practiceName;

}
