package com.anyview.exercise.dto.dataStatistics;

import com.anyview.entity.College;
import com.anyview.exercise.bo.CollegeStatistics;
import com.anyview.exercise.bo.SchoolStatistics;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollegeStatisticsDto {

    /**
     * 学院id
     */
    private Long collegeId;

    /**
     * 学院名
     */
    private String collegeName;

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
     * 学生在线时长
     */
    private Long onlineTime;

    public void setAllToZore() {
        this.classCount = 0;
        this.courseCount = 0;
        this.onlineTime = 0L;
        this.questionCount = 0;
        this.schemeCount = 0;
        this.quesDoneCount = 0L;
        this.quesPassCount = 0L;
        this.studentCount = 0;
        this.teacherCount = 0;
    }

    /**
     * 将学校统计的数据整合
     * @param collegeStatistics 学校数据统计
     */
    public void integrateCollegeStatistics(CollegeStatistics collegeStatistics) {
        this.collegeId = collegeStatistics.getCollege().getId();
        this.collegeName = collegeStatistics.getCollege().getName();
        this.classCount = collegeStatistics.getClassCount();
        this.courseCount = collegeStatistics.getCourseCount();
        this.studentCount = collegeStatistics.getStudentCount();
        this.teacherCount = collegeStatistics.getTeacherCount();
        this.onlineTime = collegeStatistics.getOnlineTime();
        this.questionCount += collegeStatistics.getQuestionCount();
        this.schemeCount += collegeStatistics.getSchemeCount();
        this.quesDoneCount += collegeStatistics.getQuesDoneCount();
        this.quesPassCount += collegeStatistics.getQuesPassCount();
    }

}
