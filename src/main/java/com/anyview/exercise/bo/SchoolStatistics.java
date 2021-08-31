package com.anyview.exercise.bo;

import com.anyview.entity.College;
import com.anyview.entity.School;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

/**
 * 对学校数据统计的业务对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchoolStatistics {

    /**
     * 学校
     */
    private School school;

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
     * 所包含的学院列表
     */
    private List<CollegeStatistics> collegeStatisticsList;

    /**
     * 涉及的教师id
     */
    private HashSet<Long> teacherIdSet;

    /**
     * 涉及的课程id
     */
    private HashSet<Long> courseIdSet;

    /**
     * 涉及的作业表id
     */
    private HashSet<Long> schemeIdSet;

    /**
     * 涉及的班级id
     */
    private HashSet<Long> classIdSet;

    /**
     * 初始化构造器
     * @param school 学校
     */
    public SchoolStatistics(School school) {
        this.school = school;
        this.quesPassCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
        this.classCount = 0;
        this.teacherCount = 0;
        this.courseCount = 0;
        this.schemeCount = 0;
        this.questionCount = 0;
        this.quesDoneCount = 0L;
        this.collegeStatisticsList = new LinkedList<>();
        this.teacherIdSet = new HashSet<>();
        this.courseIdSet = new HashSet<>();
        this.schemeIdSet = new HashSet<>();
        this.classIdSet = new HashSet<>();
    }

    /**
     * 统计
     */
    public void statistics() {
        this.quesPassCount = collegeStatisticsList.stream().mapToLong(CollegeStatistics::getQuesPassCount).sum();
        this.quesDoneCount = collegeStatisticsList.stream().mapToLong(CollegeStatistics::getQuesDoneCount).sum();
        this.studentCount = collegeStatisticsList.stream().mapToInt(CollegeStatistics::getStudentCount).sum();
        this.onlineTime = collegeStatisticsList.stream().mapToLong(CollegeStatistics::getOnlineTime).sum();
        for (CollegeStatistics collegeStatistics : collegeStatisticsList) {
            this.schemeIdSet.addAll(collegeStatistics.getSchemeIdSet());
            this.teacherIdSet.addAll(collegeStatistics.getTeacherIdSet());
            this.courseIdSet.addAll(collegeStatistics.getCourseIdSet());
            this.classIdSet.addAll(collegeStatistics.getClassIdSet());
        }
    }
}
