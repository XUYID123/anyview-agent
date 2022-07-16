package com.anyview.exam.handler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNullApi;
import org.springframework.stereotype.Component;
import org.springframework.util.ErrorHandler;

import javax.annotation.Nonnull;

/**
 * 监听错误处理器
 * @author Makonike
 * @date 2022-02-10 12:45
 **/
@Slf4j
@Component
public class RedisListenerErrorHandler implements ErrorHandler {

    @Override
    public void handleError(@Nonnull Throwable t) {
        log.error("Error in listener", t);
    }
}
