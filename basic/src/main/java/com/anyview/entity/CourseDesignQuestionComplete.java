package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author cjm
 * @date 2023-10-28 20:57
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseDesignQuestionComplete implements AnyviewEntity {

    /** 自动补全的主键id*/
    private Long id;

    /** 代码提示内容*/
    private String value;

    /** 权重分数*/
    private Integer score;

    /** 对应的课程设计题id*/
    private Long courseDesignQuestionId;
}
