package com.anyview.exercise.utils;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;

/**
 * excel的工具类
 * creator: xql
 * created time: 2021.3.6
 */
public class ExcelUtil {
    /**
     * 时间格式
     */
    private final static ThreadLocal<SimpleDateFormat> simpleDateFormat = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));

    /**
     * 用于格式化小数，保留两位小数
     */
    private final static ThreadLocal<DecimalFormat> DECIMAL_FORMAT = ThreadLocal.withInitial(() -> new DecimalFormat("0.00"));

    /**
     * 返回保留两位小数的字符串
     * @param num
     * @return
     */
    public static String keepTwoDecimalPlaces(double num) {
        return DECIMAL_FORMAT.get().format(num);
    }
}
