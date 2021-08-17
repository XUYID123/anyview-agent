package com.anyview.exercise.bo;

import com.anyview.entity.ClassEntity;
import com.anyview.entity.Course;
import com.anyview.entity.Scheme;
import com.anyview.entity.Teacher;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchemeAndCourseArrangeStatistics {

    /**
     * 学期
     */
    private String term;

    /**
     * 课程
     */
    private Course course;

    /**
     * 教师
     */
    private Teacher teacher;

    /**
     * 班级
     */
    private ClassEntity classEntity;

    /**
     * 作业表
     */
    private Scheme scheme;

    /**
     * 已完成题数
     */
    private Long quesPassCount;

    /**
     * 做题人次
     */
    private Long quesDoneCount;

    /**
     * 学生人次数
     */
    private Integer studentCount;

    /**
     * 学生总在线时长
     */
    private Long onlineTime;
}
