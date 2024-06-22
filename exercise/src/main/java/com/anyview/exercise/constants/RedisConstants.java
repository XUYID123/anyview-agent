package com.anyview.exercise.constants;


import org.apache.commons.lang.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-09-09 18:03
 **/
public class RedisConstants {

    /** 通用缓存：5mins **/
    public static final long COMMON_CACHE_TIME = 300;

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

    /**
     * 练习通过平均时间缓存
     * accum.time.count:cids:{classIds}:vid:{schemeId}
     */
    public static String getAccumTimeCountKey(List<Long> cids,Long schemeId){
        Collections.sort(cids);
        return "accum.time.count:"+ StringUtils.join(cids,"-") + ":vid:"+schemeId;
    }

}
