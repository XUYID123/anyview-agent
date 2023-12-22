package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ou`zi`ming
 * @date 2023年12月15日18时
 * discription 传输批改课程设计题的数据
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignScoreDto {
    /** 学生id */
    private Long studentId;
    /** 课程设计题id */
    private Long courseDesignQuestionId;
    /** 作业表id */
    private Long schemeId;
    /** 分数 */
    private float score;
}
