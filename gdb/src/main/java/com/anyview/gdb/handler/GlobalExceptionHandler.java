package com.anyview.gdb.handler;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.exception.NullBackTraceInfoException;
import com.anyview.gdb.exception.XdbHandlerUnExitException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResultDto<?> handleValidException(MethodArgumentNotValidException e){
        ObjectError objectError = e.getBindingResult().getAllErrors().get(0);
        log.error("入参异常: "+ e.getMessage() + "| " + objectError.toString());
        return ResultDto.buildSimpleErrorMessage(objectError.getDefaultMessage());
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ResultDto<?> unsupportedOperationExceptionHandler(UnsupportedOperationException t){
        log.error("服务异常: "+ t.getMessage() +"方法为不被支持的操作");
        return ResultDto.buildSimpleErrorMessage("服务异常");
    }

    @ExceptionHandler(XdbHandlerUnExitException.class)
    public ResultDto<?> xdbHandlerUnExitExceptionHandler(XdbHandlerUnExitException t){
        UserInfo currentUser = getCurrentUserInfo();
        if(currentUser != null){
            log.error("用户:{},获取XdbHandler(id = {})失败,原因为:{}",
                    currentUser.getRoleId() + "_" + currentUser.getId(),
                    t.getXdbId(),
                    t.getMessage()
            );
        }else {
            log.error("用户信息获取失败 该操作获取XdbHandler(id = {})失败,原因为:{}",
                    t.getXdbId(),
                    t.getMessage());
        }
        return ResultDto.buildSimpleErrorMessage("连接已断开");
    }

    @ExceptionHandler(Throwable.class)
    public ResultDto<?> exceptionHandler(Throwable t){
        log.error("出现异常",t);
        return ResultDto.buildSimpleErrorMessage(t.getMessage());
    }

    @ExceptionHandler(NullBackTraceInfoException.class)
    public ResultDto<?> nullBackTraceInfoException(NullBackTraceInfoException t){
        log.error(t.getMessage());
        return ResultDto.buildSimpleErrorMessage("调试异常");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResultDto<?> illegalArgumentExceptionHandler(IllegalArgumentException t){
        log.error(t.getMessage());
        return ResultDto.buildSimpleErrorMessage("调试异常");
    }
}
