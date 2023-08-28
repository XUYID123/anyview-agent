package com.anyview.exercise.handler;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.exercise.exception.DataSimpleException;
import io.jsonwebtoken.ExpiredJwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.datetime.DateFormatter;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

// copy from czm ._.
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String PACKAGE_PREFIX = "com.anyview";

    @ExceptionHandler(Exception.class)
    public ResultDto<?> exceptionHandler(Exception exception) {
        log.error("未知错误：{},{} {}", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.ERROR.getCode(), ResultCodeEnum.ERROR.getMessage());
    }

    /**
     * 数据异常处理
     *
     * @param exception DataSimpleException
     * @return ResultDto.buildSimpleErrorMessage(exception.getMessage ())
     */
    @ExceptionHandler(DataSimpleException.class)
    public ResultDto<?> dataSimpleExceptionHandler(DataSimpleException exception) {
        log.error("数据异常：{},{} {}", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildSimpleErrorMessage(exception.getMessage());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResultDto<?> methodNotSupportException(HttpRequestMethodNotSupportedException exception) {
        log.error("错误请求: {},{} {}", exception.getClass().getName(), exception.getMethod(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.BAG_REQUEST.getCode(), ResultCodeEnum.BAG_REQUEST.getMessage());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResultDto<?> parameterExceptionHandler(MissingServletRequestParameterException exception) {
        log.error("错误请求：{},{} {}", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.BAG_REQUEST.getCode(), ResultCodeEnum.BAG_REQUEST.getMessage());
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResultDto<?> notFountHandler(NoHandlerFoundException exception) {
        log.error("404错误:{},{} {}", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_FOUND.getCode(), ResultCodeEnum.NOT_FOUND.getMessage());
    }


    @ExceptionHandler(ExpiredJwtException.class)
    public ResultDto<?> expiredHandler(ExpiredJwtException exception) {
        log.error("token超时错误:{},{} {}", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.IDENTITY_INVALID.getCode(), ResultCodeEnum.IDENTITY_INVALID.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResultDto<?> illegalArgumentHandler(IllegalArgumentException exception) {
        log.error("非法参数:{},{} {} ", exception.getClass().getName(), exception.getMessage(), getStackTrace(exception));
        return ResultDto.buildErrorMessage(ResultCodeEnum.BAG_REQUEST.getCode(), ResultCodeEnum.BAG_REQUEST.getMessage());
    }

    @InitBinder
    public void handleException(WebDataBinder binder) {
        binder.addCustomFormatter(new DateFormatter("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 获取以指定包名为前缀的堆栈信息
     *
     * @param e 异常
     * @return 堆栈信息
     */
    public static String getStackTrace(Throwable e) {
        StringBuilder s = new StringBuilder("\n").append(e);
        for (StackTraceElement traceElement : e.getStackTrace()) {
            if (!traceElement.getClassName().startsWith(PACKAGE_PREFIX)) {
                break;
            }
            s.append("\n\tat ").append(traceElement);
        }
        return s.toString();
    }
}
