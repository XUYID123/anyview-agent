package com.anyview.test.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 郭程朗
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StuTestResultDto {
    /**
     * 班级名称
     */
    private String className;

    /**
     * 学生名称
     */
    private String studentName;

    /**
     * 学号
     */
    private String studentNum;
    /**
     * 考试名称
     */
    private String testName;
    /**
     * 考试问题名称
     */
    private String problemName;

    /**
     * 第一次通过时间
     */
    private Date firstPastTime;
}
