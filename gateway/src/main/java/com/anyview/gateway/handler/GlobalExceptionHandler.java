package com.anyview.gateway.handler;


import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowException;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.gateway.exception.InvalidException;
import com.anyview.gateway.exception.ValidatorException;
import com.anyview.utils.MapUtil;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.web.ErrorProperties;
import org.springframework.boot.autoconfigure.web.ResourceProperties;
import org.springframework.boot.autoconfigure.web.reactive.error.DefaultErrorWebExceptionHandler;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.ErrorAttributes;
import org.springframework.context.ApplicationContext;
import org.springframework.web.reactive.function.server.*;

import java.util.Map;

/**
 * @Author CZM
 * @create 2020/10/21 19:00
 * 自定义异常处理
 */

@Slf4j
public class GlobalExceptionHandler extends DefaultErrorWebExceptionHandler {

    public GlobalExceptionHandler(ErrorAttributes errorAttributes, ResourceProperties resourceProperties,
                                  ErrorProperties errorProperties, ApplicationContext applicationContext) {
        super(errorAttributes, resourceProperties, errorProperties, applicationContext);
    }

    /**
     * 获取异常属性
     */
    @Override
    protected Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        int code = 500;
        String exceptionMessage;
        Throwable error = super.getError(request);
        if (error instanceof org.springframework.cloud.gateway.support.NotFoundException) {
            code = ResultCodeEnum.NOT_FOUND.getCode();
            exceptionMessage = ResultCodeEnum.NOT_FOUND.getMessage();
        } else if (error instanceof ExpiredJwtException || error instanceof InvalidException) {
            code = ResultCodeEnum.IDENTITY_INVALID.getCode();
            exceptionMessage = ResultCodeEnum.IDENTITY_INVALID.getMessage();
        } else if (error instanceof JwtException) {
            code = ResultCodeEnum.NOT_PERMISSION.getCode();
            exceptionMessage = ResultCodeEnum.NOT_PERMISSION.getMessage();
        } else if (error instanceof ValidatorException) {
            code = ResultCodeEnum.NOT_TOKEN_REQUEST.getCode();
            exceptionMessage = error.getMessage();
        } else if (error instanceof ParamFlowException){
            code=ResultCodeEnum.TOO_MANY_REQUEST.getCode();
            exceptionMessage = ResultCodeEnum.TOO_MANY_REQUEST.getMessage();
        }else {
            exceptionMessage = error.getMessage();
        }

        log.error("异常类型：{}，异常信息：{}", error.getClass().getName(), exceptionMessage);
        return response(code, this.buildMessage(request, exceptionMessage));
    }

    /**
     * 指定响应处理方法为JSON处理的方法
     *
     * @param errorAttributes errorAttributes
     */
    @Override
    protected RouterFunction<ServerResponse> getRoutingFunction(ErrorAttributes errorAttributes) {
        return RouterFunctions.route(RequestPredicates.all(), this::renderErrorResponse);
    }

    /**
     * 根据code获取对应的HttpStatus
     *
     * @param errorAttributes errorAttributes
     */
    @Override
    protected int getHttpStatus(Map<String, Object> errorAttributes) {
        return (int) errorAttributes.get("code");
    }

    /**
     * 构建异常信息
     *
     * @param request          请求
     * @param exceptionMessage 异常信息
     * @return 返回构建的异常信息
     */
    private String buildMessage(ServerRequest request, String exceptionMessage) {
        return "Failed to handle request [" + request.methodName() +
                " " +
                request.uri() +
                "]" +
                ": " +
                exceptionMessage;
    }

    /**
     * 构建返回的JSON数据格式
     *
     * @param code         状态码
     * @param errorMessage 异常信息
     * @return 返回JSON数据格式
     */
    public static Map<String, Object> response(Integer code, String errorMessage) {
        ResultDto<?> stringResultDto = ResultDto.buildErrorMessage(code, errorMessage);
        return MapUtil.beanToMap(stringResultDto);
    }

}

