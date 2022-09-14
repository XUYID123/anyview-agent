package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author Makonike
 * @date 2022-05-01 19:44
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabSchemeContent implements AnyviewEntity {

    private Long schemeContentId;

    /** 作业表id **/
    private Long schemeId;

    /** 实验题题目id **/
    private Long questionId;

    /** 开始时间 **/
    private Date startTime;

    /** 结束时间 **/
    private Date finishTime;

    /** 分值 **/
    private Float score;

    private boolean enabled = true;
}
