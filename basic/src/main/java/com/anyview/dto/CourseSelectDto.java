package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 可选课程下拉框元素
 * @author Makonike
 * @date 2021-11-26 20:04
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseSelectDto {

    /** 课程id */
    private Long courseId;

    /** 课程名 */
    private String courseName;
}
