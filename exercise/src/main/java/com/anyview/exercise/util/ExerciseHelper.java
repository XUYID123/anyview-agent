package com.anyview.exercise.util;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.SchemeDetailDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.SchemeContentTable;
import com.anyview.utils.AnyviewSystemUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;

import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;

/**
 * exercise工具类
 * @Author xql
 */
@Slf4j
public abstract class ExerciseHelper {

    /** 计划任务线程池 , 可执行计划任务 , 也可执行普通任务 */
    public static final ScheduledThreadPoolExecutor SCHEDULED_THREAD_POOL = new ScheduledThreadPoolExecutor(16);

    /**
     * 对空值的转化
     * @param o 需要判断的对象
     * @param defaultValue 被判断的对象为空时，返回的默认值
     * @param <T> 泛形
     * @return
     */
    public static <T> T parseIfNull(T o, T defaultValue) {
        return o == null ? defaultValue : o;
    }

    /**
     * 获取当前学期
     * @return
     */
    public static String getCurrentTerm(){
        return AnyviewSystemUtil.getThisTerm();
    }

    /**
     * 没有权限
     * @return
     */
    public static ResultDto<?> notPermission() {
        return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
    }
}
