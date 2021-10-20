package com.anyview.gdb.handler;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.gdb.exception.CodeServiceReleaseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * @author junfu
 * @description
 * @date 2021/9/24 16:29
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(Throwable.class)
    public ResultDto<?> exceptionHandler(Throwable t){
        log.error("出现异常",t);
        return ResultDto.buildSimpleErrorMessage(t.getMessage());
    }

    @ExceptionHandler(CodeServiceReleaseException.class)
    public ResultDto<?> codeServiceReleaseExceptionHandler(Throwable t){
        log.info("用户数据清除提示:",t);
        return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DATA_OUTDATED.getCode(), ResultCodeEnum.XDB_DATA_OUTDATED.getMessage());
    }
}
