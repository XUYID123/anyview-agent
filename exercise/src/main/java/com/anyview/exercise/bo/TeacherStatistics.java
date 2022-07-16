package com.anyview.exercise.bo;

import com.anyview.entity.Teacher;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedList;
import java.util.List;

/**
 * 对教师的数据统计的业务对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeacherStatistics {

    /**
     * 教师
     */
    private Teacher teacher;

    /**
     * 所教学生已完成题数
     * 对每个学生所完成的题数进行累加
     */
    private Long quesPassCount;

    /**
     * 做题人次
     * 对每个学生所需做的题数进行累加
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

    public void setAllToZero() {
        this.quesDoneCount = 0L;
        this.quesPassCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
    }

    public void statistics() {
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
        this.studentCount = schemeAndCourseArrangeStatisticsList.stream().mapToInt(SchemeAndCourseArrangeStatistics::getStudentCount).sum();
        this.onlineTime = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getOnlineTime).sum();
    }

    public TeacherStatistics(Teacher teacher) {
        this.teacher = teacher;
        this.quesPassCount = 0L;
        this.quesDoneCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }
}
