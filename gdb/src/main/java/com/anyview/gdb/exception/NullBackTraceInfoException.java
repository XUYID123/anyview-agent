package com.anyview.gdb.exception;

/**
 * @author kyr
 * @date 2022/9/28 18:42
 * 获取不到栈信息时抛出此异常
 */
public class NullBackTraceInfoException extends RuntimeException{
    public NullBackTraceInfoException(String message){
        super(message);
    }
}
