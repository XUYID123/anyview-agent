package com.anyview.exercise.handler;

import com.anyview.dto.ResultDto;
import com.anyview.exercise.controller.StatisticsController;
import com.anyview.exercise.service.StatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 只拦截数据统计的空指针
 */
@RestControllerAdvice(basePackageClasses = StatisticsController.class)
@Slf4j
public class MyExceptionHandler {

    @Autowired
    private StatisticsService statisticsService;

    /**
     * 拦截空指针，用于重新统计
     * @param exception
     */
    @ExceptionHandler(NullPointerException.class)
    public ResultDto<?> nullPointerExceptionHandler(NullPointerException exception) {
        log.info("statistics模块统计失效（新部署导致丢失数据）");
        return ResultDto.buildSimpleErrorMessage("模块更新！原统计失效！请重新统计！");
    }

}
