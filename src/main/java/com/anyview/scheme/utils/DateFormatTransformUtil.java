package com.anyview.scheme.utils;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

/**
 * @author dada
 * @date 2021/3/29-22:54
 */
public class DateFormatTransformUtil {

    /**
     * 存储至xml的格式
     */
    private static final DateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     * zipEntry中的时间格式之一
     * 较为常见
     */
    private static final DateFormat DATE_FORMAT_OF_FILE_COMMON =  new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");


    /**
     * zipEntry中的时间格式之二
     */
    private static final DateFormat DATE_FORMAT_OF_FILE_SPECIFIC =  new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    /**
     * date的tostring获取到的字符串格式
     */
    private static final DateFormat DATE_FORMAT_OF_ORIGINAL = new SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy");
    static {
        TimeZone zhTime = TimeZone.getTimeZone("GMT+8");
        DATE_FORMAT.setTimeZone(zhTime);
        DATE_FORMAT_OF_FILE_COMMON.setTimeZone(zhTime);
    }

    public static Date getDateFromString(String date) {
        try {
            return DATE_FORMAT.parse(date);
        } catch (ParseException e) {
            throw new RuntimeException("日期转换异常");
        }
    }

    public static Date getDateFromStringAndAddEightHours(String date) {
        try {
            Date formatDate = getDateFromString(date);
            long rightTime = formatDate.getTime() + 8 * 60 * 60 * 1000;
            return DATE_FORMAT.parse(DATE_FORMAT.format(rightTime));
        } catch (ParseException e) {
            throw new RuntimeException("日期转换异常");
        }
    }

    public static Date getDateFromFileDate(String date) {
        try {
            return getDateFromString(DATE_FORMAT.format(DATE_FORMAT_OF_FILE_COMMON.parse(date)));
        } catch (ParseException e) {
            throw new RuntimeException("日期转换异常");
        }
    }

    public static Date getDateFromFileDateAndAddEightHours(String date) {
        try {
            String point = ".";
            if (date.contains(point)) {
                return getDateFromStringAndAddEightHours(DATE_FORMAT.format(DATE_FORMAT_OF_FILE_SPECIFIC.parse(date)));
            } else {
                return getDateFromStringAndAddEightHours(DATE_FORMAT.format(DATE_FORMAT_OF_FILE_COMMON.parse(date)));
            }
        } catch (ParseException e) {
            throw new RuntimeException("日期转换异常");
        }
    }

    public static Date getDateFromOriginString(String date) {
        try {
            return DATE_FORMAT_OF_ORIGINAL.parse(date);
        } catch (ParseException e) {
            throw new RuntimeException("日期转换异常");
        }
    }

    public static String getDateFormatStringFromDate(Date date) {
        return DATE_FORMAT.format(date);
    }
}
