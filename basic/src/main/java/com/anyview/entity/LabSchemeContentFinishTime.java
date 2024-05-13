package com.anyview.entity;

import lombok.Data;

import java.util.Date;

/**
 * @author cjm
 * @date 2024-04-28 17:01
 * 保存关联作业表的实验题的截止时间
 */
@Data
public class LabSchemeContentFinishTime {

    private Long schemeId;

    /** 实验题id **/
    private Long labQuestionId;

    /** 结束时间 **/
    private Date finishTime;
}
