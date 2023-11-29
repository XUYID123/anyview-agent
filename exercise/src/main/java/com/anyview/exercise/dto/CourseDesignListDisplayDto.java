package com.anyview.exercise.dto;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.LabQuestion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2023年11月26日20时
 * discription
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignListDisplayDto {
    private AnyviewPageInfo<StuCourseDesignScore> studentData;

    /** 作业表id **/
    private Long schemeId;

    /** 作业表名 **/
    private String schemeName;

    private Long courseId;

    private String courseName;

    /** 题目信息 **/
    private List<CourseDesignQuestion> courseDesignQuestions;
}
