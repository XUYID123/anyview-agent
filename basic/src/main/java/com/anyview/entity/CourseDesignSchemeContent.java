package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author hxj
 * @date 2023-11-15
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignSchemeContent implements AnyviewEntity {

    private Long schemeContentId;

    /** 作业表id **/
    private Long schemeId;

    /** 课程设计题题目id **/
    private Long questionId;

    /** 开始时间 **/
    private Date startTime;

    /** 结束时间 **/
    private Date finishTime;

    /** 分值 **/
    private Float score;

    private boolean enabled = true;
}
