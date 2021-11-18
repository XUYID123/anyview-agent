package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 练习题库
 * @author fzw
 * @date 2021-10-31 11:40
 */

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionBank extends MultiRoleControllable {

    private Long id;

    private String name;

    /** 所属课程Id */
    private Long courseId;

    private String courseName;

    /** 是否可写 */
    private Boolean isWritable;

    /** 所属学校id */
    private Long schoolId;

    /** 公开级别 */
    private Integer publicLevel;

    private String createdBy;

    private String updatedBy;



}
