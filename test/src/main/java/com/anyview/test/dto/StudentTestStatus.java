package com.anyview.test.dto;

import com.anyview.test.entity.TestScore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudentTestStatus {

    private List<Score> scores;
    private Test test;
    private int finished;
    private Long finishAt;
    private Long takeTime;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Score {
        private Long pid;
        private int passed;

        public static Score of(TestScore testScore) {
            return new Score(testScore.getPId().longValue(), testScore.getPassed());
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Test {

        // 考试持续时间
        private Integer duration;

        // 考试开始时间（时间戳）
        private Long startTime;

        // 考试开始准备时间（时间戳）
        private Long prepareTime;

        // 类型 0手动 1自动
        private Integer kind;

        public static Test of(com.anyview.test.entity.Test test) {
            return new Test(test.getDuration(), test.getStartTime(), test.getPrepareTime(), test.getKind());
        }
    }
}
