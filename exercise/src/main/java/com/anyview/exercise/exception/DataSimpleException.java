package com.anyview.exercise.exception;

/**
 * 数据异常
 * 当数据出现异常时使用
 * @author xql
 */
public class DataSimpleException extends RuntimeException {
    public DataSimpleException(String errorMsg) {
        super(errorMsg);
    }
}
