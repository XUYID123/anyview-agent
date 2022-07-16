package com.anyview.exercise.dto.dataStatistics;

import com.anyview.exercise.bo.SchoolStatistics;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 一个学校的数据统计结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchoolStatisticsDto {

    /**
     * 学校id
     */
    private Long schoolId;

    /**
     * 学校名
     */
    private String schoolName;

    /**
     * 课程数
     */
    private Integer courseCount;

    /**
     * 教师数
     */
    private Integer teacherCount;

    /**
     * 作业表数
     */
    private Integer schemeCount;

    /**
     * 班级数
     */
    private Integer classCount;

    /**
     * 学生数
     */
    private Integer studentCount;

    /**
     * 题目数
     */
    private Integer questionCount;

    /**
     * 做题人次总数
     */
    private Long quesDoneCount;

    /**
     * 已完成题数
     */
    private Long quesPassCount;

    /**
     * 总在线时长
     */
    private Long onlineTime;

    /**
     * 将对象所有Integer值设置为0
     */
    public void setAllToZero() {
        this.classCount = 0;
        this.courseCount = 0;
        this.quesDoneCount = 0L;
        this.quesPassCount = 0L;
        this.questionCount = 0;
        this.schemeCount = 0;
        this.studentCount = 0;
        this.teacherCount = 0;
        this.onlineTime = 0L;
    }

    /**
     * 将学校统计的数据整合
     * @param schoolStatistics 学校数据统计
     */
    public void integrateSchoolStatistics(SchoolStatistics schoolStatistics) {
        this.schoolId = schoolStatistics.getSchool().getId();
        this.schoolName = schoolStatistics.getSchool().getName();
        this.classCount = schoolStatistics.getClassCount();
        this.courseCount = schoolStatistics.getCourseCount();
        this.studentCount = schoolStatistics.getStudentCount();
        this.teacherCount = schoolStatistics.getTeacherCount();
        this.onlineTime = schoolStatistics.getOnlineTime();
        this.questionCount += schoolStatistics.getQuestionCount();
        this.schemeCount += schoolStatistics.getSchemeCount();
        this.quesDoneCount += schoolStatistics.getQuesDoneCount();
        this.quesPassCount += schoolStatistics.getQuesPassCount();
    }
}
