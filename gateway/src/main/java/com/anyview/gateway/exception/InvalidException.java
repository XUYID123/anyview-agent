package com.anyview.gateway.exception;

/**
 * @Author CZM
 * @create 2020/11/18
 * 解决单点登陆问题
 */
public class InvalidException extends RuntimeException{
    public InvalidException(String message) {
        super(message);
    }
}
