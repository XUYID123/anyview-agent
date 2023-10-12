package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

public class StuPracticeVisualDto {

    /**
     * 学生角度数据
     */
    @Data
    public static class StudentData {

        /**
         * 学生id
         */
        private Long sId;

        /**
         * 学生姓名
         */
        private String name;

        /**
         * 学生完成练习个数
         */
        private Integer finishCount;

        /**
         * 练习列表
         */
        private List<StuPracticeData> stuPracticeDataList;

        @AllArgsConstructor
        @Data
        static class StuPracticeData {

            /**
             * 练习id
             */
            private Long practiceId;

            /**
             * 练习名
             */
            private String practiceName;

            /**
             * 完成题目数
             */
            private Integer finishCount;
        }

        public StudentData(Long sId, String name, Integer finishCount) {
            this.sId = sId;
            this.name = name;
            this.finishCount = finishCount;
        }

        public void putPracticeData(Long pid, String practiceName, Integer finishCount) {
            if (this.stuPracticeDataList == null) {
                this.stuPracticeDataList = new ArrayList<>();
            }
            stuPracticeDataList.add(new StuPracticeData(pid, practiceName, finishCount));
        }
    }

    /**
     * 作业角度数据
     */
    @Data
    public static class PracticeData {
        /**
         * 练习id
         */
        private Long practiceId;

        /**
         * 练习名
         */
        private String practiceName;

        /**
         * 完成人数
         */
        private Integer finishCount;

        /**
         * 练习列表
         */
        private List<PracticeQuestionData> practiceQuestionDataList;

        static class PracticeQuestionData {

            /**
             * 题目id
             */
            private Long questionId;

            /**
             * 题目名字
             */
            private String questionName;

            /**
             * 完成题目人数
             */
            private Integer finishCount;
        }

    }
}
