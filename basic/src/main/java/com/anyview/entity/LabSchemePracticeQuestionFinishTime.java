package com.anyview.entity;

import lombok.Data;

import java.util.Date;

/**
 * @author fzw
 * 保存截至时间的
 * @date 2022-08-05 21:44
 */
@Data
public class LabSchemePracticeQuestionFinishTime {
    private Long schemeContentId;

    /** 练习题id **/
    private Long practiceQuestionId;

    /** 结束时间 **/
    private Date finishTime;

}
