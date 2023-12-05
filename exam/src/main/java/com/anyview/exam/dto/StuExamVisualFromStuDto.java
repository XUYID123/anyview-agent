package com.anyview.exam.dto;

import com.anyview.entity.AnyviewEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Data
@NoArgsConstructor

public class StuExamVisualFromStuDto implements AnyviewEntity {

    /**
     * 作业表id
     */
    private Long vId;

    /**
     * 测验id
     */
    private Long ExamId;

    /**
     * 课程id
     */
    private Long courseId;

    /**
     * 班级id
     *
     */
    private Long classId;


    /**
     * 学号
     */
    private  String username;

    /**
     * 学生名字
     *
     */
    private String studentName;

    /**
     * 学生id
     */
    private Long studentId;

   /**
     * 通过测验数
     */
    private Integer passNum;

    /**
     * 测验题目总数
     */
    private Integer totalNum;
    /**
    *
    * 没有通过测验数
     */
    private Integer noPassNum;

/**
 *
 *
 */



}
