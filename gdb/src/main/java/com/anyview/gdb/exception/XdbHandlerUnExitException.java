package com.anyview.gdb.exception;

/**
 * @author 欧家骏
 * XdbHandler不存在时抛出此异常
 */
public class XdbHandlerUnExitException extends RuntimeException{

    String xdbId;

    public XdbHandlerUnExitException(String xdbId){
        this.xdbId = xdbId;
    }

    public XdbHandlerUnExitException(String xdbId,String message) {
        super(message);
        this.xdbId = xdbId;
    }

    public String getXdbId() {
        return xdbId;
    }
}
