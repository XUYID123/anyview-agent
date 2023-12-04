package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2023/12/4 20:35
 * @description:
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class StuExamVisualFromExamDto {
    /**
     *
     * 测验名字
     */
    private String examName;

    /**
     *
     * 测验编号
     */
    private Integer examId;

    /**
     * 班级
     *
     */
    private Integer classId;

    /**
     *
     * 通过人数
     */
    private Integer passPeopleNum;

    /**
     * 总人数
     *
     */
    private Integer totalPeople;

    /**
     * 课程名字
     *
     */
    private String courseName;

    /**
     *
     * 课程id
     */
    private Integer courseId;





}
