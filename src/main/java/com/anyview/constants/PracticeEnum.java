package com.anyview.constants;

/**
 * 练习用枚举常量类
 * @author Makonike
 * @date 2022-01-19 15:05
 **/
public class PracticeEnum {

    public static final String EMPTY_EXERCISE_CONTENT = "[{\"type\":\"paragraph\",\"children\":[{\"text\":\"\"}]}]";

    public static final String EMPTY_OPTION_CONTENT = "[]";

    public enum PracticeStatusEnum {
        /** 练习状态 */
        starting("进行中", 0),
        notStarted("未进行", 1),
        end("已截止", 2);

        private final String text;

        private final Integer value;

        private PracticeStatusEnum(String status, int desc) {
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

    public enum ExerciseCorrectEnum {
        /** 练习批改状态 */
        notCorrect("未批改", 0),
        correct("已批改", 1);

        private final String text;

        private final Integer value;

        private ExerciseCorrectEnum(String status, int desc) {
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

    public enum ExerciseSubmitEnum {
        /** 练习提交状态 */
        notSubmit("缺交", 0),
        submit("已提交", 1);

        private final String text;

        private final Integer value;

        private ExerciseSubmitEnum(String status, int desc) {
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
