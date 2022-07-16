package com.anyview.constants;

/**
 * @author 欧家骏
 * @date 2021/11/27 21:11:00
 */
public class UserEnum {


    public enum StateEnum {
        /** 作业表状态 */
        NORMAL("正常", 1),
        DISABLE("禁用", 0);

        private final String stateString;
        private final Integer value;
        StateEnum(
                String status,
                Integer desc
        ) {
            stateString = status;
            value = desc;
        }
        public Integer getValue() {
            return value;
        }
        public String getStateString() {
            return stateString;
        }
    }
}
