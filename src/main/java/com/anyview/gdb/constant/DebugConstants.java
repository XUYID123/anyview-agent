package com.anyview.gdb.constant;

/**
 * @author oujiajun
 * @date 2021/12/4
 */
public abstract class DebugConstants {

    public static final String RESULT = "result";
    public static final String COMMA = ",";

    public static class CompileConstants {
        public static final String COMPILE_INTERRUPT = "编译中断";
        public static final String COMPILE_INTERRUPT_BR = "编译中断!<br>";
        public static final String COMPILE_SUCCESS = "编译成功";
        public static final String COMPILE_RIGHT_COUNT = "cmprightcount";
        public static final String COMPILE_ERROR_COUNT = "cmperrorcount";
    }

    public static class RunConstants {
        public static final String CURLY_BRACKET = "{}";
        public static final String PASS = "passed";
        public static final String RUN_RIGHT_COUNT = "runrightcount";
        public static final String RUN_ERROR_COUNT = "runerrcount";
    }
}
