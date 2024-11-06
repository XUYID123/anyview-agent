package com.anyview.test.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
     * 考试名称
     */
    private String testName;
    /**
     * 考试问题名称
     */
    private String problemName;
    /**
     * 是否通过（1：是，2：否）
     */
    private Integer kind;
    /**
     * 习题的状态：0:表示未完成（未开始做题）；1：表示进行中2：表示已完成
     */
    private Byte exerciseStatus;
}
