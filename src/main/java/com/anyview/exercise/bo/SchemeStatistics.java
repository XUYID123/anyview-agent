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
     * 课程安排统计列表
     */
    private List<SchemeAndCourseArrangeStatistics> schemeAndCourseArrangeStatisticsList;

    public void setAllToZero() {
        this.quesDoneCount = 0L;
        this.quesPassCount = 0L;
        this.questionCount = 0;
    }

    public void statistics() {
        this.quesDoneCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesDoneCount).sum();
        this.quesPassCount = schemeAndCourseArrangeStatisticsList.stream().mapToLong(SchemeAndCourseArrangeStatistics::getQuesPassCount).sum();
    }

    public SchemeStatistics(Scheme scheme) {
        this.scheme = scheme;
        this.quesPassCount = 0L;
        this.questionCount = Math.toIntExact(scheme.getQuestionCount());
        this.quesDoneCount = 0L;
        this.schemeAndCourseArrangeStatisticsList = new LinkedList<>();
    }
}
