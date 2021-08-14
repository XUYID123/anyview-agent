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
     * 课程安排统计列表
     */
    private List<SchemeAndCourseArrangeStatistics> schemeAndCourseArrangeStatisticsList;

    /**
     * 将可以设为0的属性全设置为0
     */
    public void setAllToZero() {
        this.quesPassCount = 0L;
        this.quesDoneCount = 0L;
    }

    /**
     * 根据课程安排数据统计列表进行统计
     */
    public void statistics() {
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
    }

    public CourseStatistics(Course course) {
        this.course = course;
        this.quesPassCount = 0L;
        this.quesDoneCount = 0L;
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }
}
