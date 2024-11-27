package com.anyview.test.utils;

import lombok.extern.slf4j.Slf4j;

import java.text.DecimalFormat;

/**
 * @author 23217
 */
@Slf4j
public class ExcelUtils {

    /**
     * 用于格式化小数，保留两位小数
     */
    private final static ThreadLocal<DecimalFormat> DECIMALFORMAT = ThreadLocal.withInitial(() -> new DecimalFormat("0.00"));

    /**
     * 返回保留两位小数的字符串
     *
     * @param num
     * @return
     */
    public static String reservedTwoDigits(double num) {
        return DECIMALFORMAT.get().format(num);
    }
}
