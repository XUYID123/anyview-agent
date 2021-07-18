package com.anyview.exercise.bo;

import com.anyview.entity.College;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 对学院进行数据统计的业务对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollegeStatistics {

    /**
     * 学院
     */
    private College college;

    /**
     * 已完成题数
     */
    private Long quesPassCount;

    /**
     * 学生数
     */
    private Integer studentCount;

    /**
     * 总在线时长
     * 单位：秒
     */
    private Long onlineTime;

    /**
     * 班级数
     */
    private Integer classCount;

    /**
     * 教师数
     */
    private Integer teacherCount;

    /**
     * 课程数
     */
    private Integer courseCount;

    /**
     * 作业表数
     */
    private Integer schemeCount;

    /**
     * 题目数
     */
    private Integer questionCount;

    /**
     * 总做题人次
     */
    private Long quesDoneCount;

    /**
     * 学院下课程列表
     */
    private List<CourseStatistics> courseStatisticsList;

}
