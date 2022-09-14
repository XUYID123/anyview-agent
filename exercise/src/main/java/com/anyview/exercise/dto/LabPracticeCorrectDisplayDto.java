package com.anyview.exercise.dto;

import com.anyview.entity.LabPracticeContent;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.Student;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 实验题批改-单道练习题-所需要的相关数据
 * 用于为个人提供查询使用
 * @author Makonike
 * @date 2022-08-09 0:29
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabPracticeCorrectDisplayDto {

    /** 学生信息 **/
    private List<Student> studentDataList;

    /** 练习题信息 **/
    private List<LabPracticeContent> contentList;

}
