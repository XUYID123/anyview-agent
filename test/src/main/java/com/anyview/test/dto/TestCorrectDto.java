package com.anyview.test.dto;

import com.anyview.dto.ExamCorrectDto;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 23217
 */
@Data
@NoArgsConstructor
public class TestCorrectDto {
    /**
     * 学生id
     */
    private Long id;

    /**
     * 班级名
     */
    private String className;

    /**
     * 班级id
     */
    private Long classId;

    /**
     * 学生登录用户名(学号)
     */
    private String username;

    /**
     * 学生姓名
     */
    private String name;

    /**
     * 学生性别
     */
    private String sex;

    /**
     * 完成题数
     */
    private Integer completedNum;

    /**
     * 得分
     */
    private Float score;

    /**
     * IP地址
     */
    private String ipAddress;

    /**
     * 做题情况
     */
    private TestCorrectDto.AnswerStatus[] answerStatuses;

    /**
     * 编译正确次数
     */
    private Integer cmpRightCount;

    /**
     * 编译错误次数
     */
    private Integer cmpErrorCount;

    /**
     * 运行正确次数
     */
    private Integer runRightCount;

    /**
     * 运行错误次数
     */
    private Integer runErrorCount;
    /**
     * 是否提早交卷 true-是 false-否
     **/
    private Boolean isSubmitAhead;

    public Integer getCompletedNum() {
        return completedNum == null ? 0 : completedNum;
    }

    public Float getScore() {
        return score == null ? 0f : score;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AnswerStatus {

        /**
         * 用于导出excel时
         */
        @JsonIgnore
        private Long questionId;

        /**
         * 作业答案ID
         */
        private Long eid;
        /**
         * 答题状态
         */
        private Integer exerciseStatus;
        /**
         * 答题时间
         */
        private Float accumTime;

        public AnswerStatus(Long pid, Long eid, Integer exerciseStatus, Long accumTime) {
            this.questionId = pid;
            this.eid = eid;
            this.exerciseStatus = exerciseStatus;
            if (null == accumTime) {
                this.accumTime = 0f;
            } else {
                this.accumTime = accumTime.floatValue() / 60;
            }
        }
    }
}
