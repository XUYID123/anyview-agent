package com.anyview.test.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 郭程朗
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StuTestResultVo {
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
     * 是否通过
     */
    private String status;
}
