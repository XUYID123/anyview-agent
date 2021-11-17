package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 练习题库
 * @author fzw
 * @date 2021-10-31 11:40
 */

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
public class PracticeQuestionBank extends MultiRoleControllable {

    private Long id;

    private String name;

    /** 所属课程Id */
    private Long courseId;

    private String courseName;

    /** 所属学校id */
    private Long schoolId;

    /** 公开级别 */
    private Integer publicLevel;

    /** 是否可写 */
    private boolean isWritable;

}
