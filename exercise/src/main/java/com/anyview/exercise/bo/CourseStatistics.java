package com.anyview.exercise.bo;

import com.anyview.entity.Course;
import com.anyview.entity.CourseArrange;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedList;
import java.util.List;

/**
 * 对课程进行数据统计的业务对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseStatistics {

    /**
     * 课程
     */
    private Course course;

    /**
     * 学生已完成题数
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

    /**
     * 课程安排统计列表
     */
    private List<SchemeAndCourseArrangeStatistics> schemeAndCourseArrangeStatisticsList;

    /**
     * 将可以设为0的属性全设置为0
     */
    public void setAllToZero() {
        this.quesPassCount = 0L;
        this.quesDoneCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
    }

    /**
     * 根据课程安排数据统计列表进行统计
     */
    public void statistics() {
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
        this.studentCount = schemeAndCourseArrangeStatisticsList.stream().mapToInt(SchemeAndCourseArrangeStatistics::getStudentCount).sum();
        this.onlineTime = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getOnlineTime).sum();
    }

    public CourseStatistics(Course course) {
        this.course = course;
        this.quesPassCount = 0L;
        this.quesDoneCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }
}
