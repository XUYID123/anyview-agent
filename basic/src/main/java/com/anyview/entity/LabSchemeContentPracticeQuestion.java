package com.anyview.entity;

import com.anyview.entity.base.Recoverable;
import lombok.Data;

import java.util.Date;

/**
 * @author fzw
 * @date 2022-08-05 21:44
 */
@Data
public class LabSchemeContentPracticeQuestion {
    private Long schemeContentId;

    /** 练习题id **/
    private Long practiceQuestionId;

    /** 结束时间 **/
    private Date finishTime;

}
