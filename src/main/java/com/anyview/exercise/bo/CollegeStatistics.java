package com.anyview.exercise.bo;

import com.anyview.entity.College;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.LinkedList;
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

    private HashSet<Long> teacherIdSet;

    private HashSet<Long> courseIdSet;

    private HashSet<Long> schemeIdSet;

    private HashSet<Long> classIdSet;

    private List<SchemeAndCourseArrangeStatistics> schemeAndCourseArrangeStatisticsList;

    public CollegeStatistics(College college) {
        this.college = college;
        this.quesPassCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
        this.classCount = 0;
        this.teacherCount = 0;
        this.courseCount = 0;
        this.schemeCount = 0;
        this.questionCount = 0;
        this.quesDoneCount = 0L;
        this.courseStatisticsList = new LinkedList<>();
        this.teacherIdSet = new HashSet<>();
        this.courseIdSet = new HashSet<>();
        this.schemeIdSet = new HashSet<>();
        this.classIdSet = new HashSet<>();
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }

    public void statistics() {
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.studentCount = schemeAndCourseArrangeStatisticsList.stream().mapToInt(SchemeAndCourseArrangeStatistics::getStudentCount).sum();
        this.onlineTime = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getOnlineTime).sum();
    }
}
