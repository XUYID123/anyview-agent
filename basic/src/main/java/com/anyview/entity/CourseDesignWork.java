package com.anyview.entity;

import lombok.Data;

/**
 * 课程设计题内容
 * @author cjm
 * @date 2023-10-25 10:00
 */
@Data
public class CourseDesignWork {

    private Long id;

    private Long courseDesignId;

    private String name;

    private String content;
}
