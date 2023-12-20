package com.anyview.exercise.dto;

import com.anyview.entity.CourseDesignCodeContent;
import com.anyview.entity.CourseDesignScore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2023年12月09日17时
 * discription 批改学生页面的Dto
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CorrectStuCourseDesignDto {
    /** 学生代码 */
    private List<CourseDesignCodeContent> eContent;

    /** 课程设计题成绩相关信息 */
    private CourseDesignScore score;
    /** 是否提交 */
    private Integer isSubmit = 0;
    /** 是否批改 */
    private Integer isCorrect = 0;
    /** 学生数据 */
    private float stuScore;

}
