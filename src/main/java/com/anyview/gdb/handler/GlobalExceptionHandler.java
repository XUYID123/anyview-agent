package com.anyview.gdb.handler;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.exception.XdbHandlerUnExitException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import static com.anyview.gdb.utils.GdbApplicationHelper.getCurrentUserInfo;

/**
 * @author junfu
 * @description
 * @date 2021/9/24 16:29
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(XdbHandlerUnExitException.class)
    public ResultDto<?> xdbHandlerUnExitExceptionHandler(XdbHandlerUnExitException t){
        UserInfo currentUser = getCurrentUserInfo();
        if(currentUser == null){
            return null;
        }
        log.error("用户:{},获取XdbHandler(id = {})失败,原因为:{}",
                currentUser.getRoleId() + "_" + currentUser.getId(),
                t.getXdbId(),
                t.getMessage()
        );
        return ResultDto.buildSimpleErrorMessage("连接已断开");
    }

    @ExceptionHandler(Throwable.class)
    public ResultDto<?> exceptionHandler(Throwable t){
        log.error("出现异常",t);
        return ResultDto.buildSimpleErrorMessage(t.getMessage());
    }
}
