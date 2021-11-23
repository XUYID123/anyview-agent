package com.anyview.entity;

import com.anyview.entity.cotent.ContentPart;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 学生答案
 * @author fzw
 * @date 2021-11-03 20:26
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionExercise implements AnyviewEntity {

    private Long id;

    private Long studentId;

    /** 练习内容id */
    private Long practiceContentId;

    /** 答案 - 使用json传递 */
    private List<ContentPart> exerciseContent;

    @JsonIgnore
    private String exerciseContentJson;

    /** 该题得分 */
    private Integer score;

    /** 教师评价 */
    private String teacherComment;

    /** 提交时间 */
    private Date submitTime;

    private Boolean enabled = true;

    /* =========== 以下为非数据库字段 ============ */

    /**
     * 练习内容
     * 具体包括：所属练习id、所属练习题id、该题最大分值
     */
    private PracticeContent practiceContent;

}
