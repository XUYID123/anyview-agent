package com.anyview.test.constants;

/**
 * @author 23217
 */
public class TestEnum {
    public enum StudentTestExerciseStatusEnum {

        /**
         * 学生考试做题状态
         */
        notStarted("未开始", 0),
        starting("进行中", 1),
        pass("已通过", 2);

        private String text;

        private Integer value;

        private StudentTestExerciseStatusEnum(String status, int desc) {
            text = status;
            value = desc;
        }

        /**
         * @return 当前枚举对象的值。
         */
        public Integer getValue() {
            return value;
        }

        /**
         * @return 当前状态的中文描述。
         */
        public String getText() {
            return text;
        }
    }
}
