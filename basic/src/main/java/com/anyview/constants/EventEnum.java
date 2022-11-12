package com.anyview.constants;

/**
 * @author Makonike
 * @date 2022-11-11 21:20
 **/
public class EventEnum {
    public enum DelayEventEnum {
        /** 学生考试状态 */
        onlineTimeCheck("检测学生在线状态", 0),
        practiceFinish("检测练习结束状态", 1);

        private final String text;

        private final Integer value;

        DelayEventEnum(String desc, int status) {
            text = desc;
            value = status;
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

    public enum CheckEventEnum {
        /** 学生考试状态 */
        online("在线时长统计", 0),
        question("做题时长统计", 1);

        private final String text;

        private final Integer value;

        CheckEventEnum(String desc, int status) {
            text = desc;
            value = status;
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
