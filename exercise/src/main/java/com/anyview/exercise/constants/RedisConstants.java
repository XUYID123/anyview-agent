package com.anyview.exercise.constants;

/**
 * @author Makonike
 * @date 2022-09-09 18:03
 **/
public class RedisConstants {

    /** 通用缓存：5mins */
    public static final long COMMON_CACHE_TIME = 5 * 1000;

    /** 实验练习题缓存 **/
    public static final String REDIS_LAB_CORRECT_CLASS_DATA_CACHE = "lab:correct:class:";

    /**
     * 学生操作：调试
     */
    public static final String DEBUG_STRING = "debug";

    /**
     * 学生操作：运行
     */
    public static final String RUN_STRING = "run";

    /**
     * 学生操作：编译
     */
    public static final String COMPILE_STRING = "compile";

}
