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
public class StuTextResultDto {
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
     * 是否完成
     */
    private Integer kind;
}
