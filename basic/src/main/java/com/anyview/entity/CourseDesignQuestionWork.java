package com.anyview.entity;

import lombok.Data;

/**
 * 课程设计题旁边除了subject以外的作业
 * @author hxj
 * @date 2023-10-23
 */
@Data
public class CourseDesignQuestionWork {

    private Long id;

    private Long courseDesignQuestionId;

    private String name;

    private String content;
}
