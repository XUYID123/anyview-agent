package com.anyview.exercise.bo;

import com.anyview.entity.Scheme;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedList;
import java.util.List;

/**
 * 对作业表进行数据统计的业务对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchemeStatistics {

    /**
     * 作业表
     */
    private Scheme scheme;

    /**
     * 学生已完成题数
     */
    private Long quesPassCount;

    /**
     * 题数
     */
    private Integer questionCount;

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

    public void setAllToZero() {
        this.quesDoneCount = 0L;
        this.quesPassCount = 0L;
        this.questionCount = 0;
        this.studentCount = 0;
        this.onlineTime = 0L;
    }

    public void statistics() {
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
        this.studentCount = schemeAndCourseArrangeStatisticsList.stream().mapToInt(SchemeAndCourseArrangeStatistics::getStudentCount).sum();
        this.onlineTime = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getOnlineTime).sum();
    }

    public SchemeStatistics(Scheme scheme) {
        this.scheme = scheme;
        this.quesPassCount = 0L;
        this.questionCount = Math.toIntExact(scheme.getQuestionCount());
        this.quesDoneCount = 0L;
        this.studentCount = 0;
        this.onlineTime = 0L;
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }
}
