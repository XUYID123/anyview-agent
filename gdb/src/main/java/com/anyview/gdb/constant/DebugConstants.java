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

    public static class HandleErrorOrderConstants {
        public static final String DISABLE = "disable";
        public static final String FAILED = "failed";
        public static final String REMOVE = "remove";
        public static final String SUCCESS = "success";
        public static final int ZERO = 0;
        public static final int TWO = 2;
    }

    public static class ExeInputConstants{
        public static final String RUN = "Run";
    }

    public static class DataConstants {
        public static final String END = "end";
        public static final String OUTPUT = "output";
        public static final String EXCEPTION = "exception";
        public static final String NEED_INPUT = "needInput";
        public static final String ORDER = "order";
        public static final String BACKTRACE = "backtrace";
        public static final String LINE_NUM = "lineNum";
        public static final String PATH = "path";
        public static final String VARIABLES = "variables";
        public static final String WATCH_POINT = "watchPoint";
        public static final String ADDITIONAL_INFO = "additionalInfo";
    }

    public static class DelConstants {
        public static final int CAN_DEL = 1;
        public static final int CANNOT_DEL = 0;
    }
}
