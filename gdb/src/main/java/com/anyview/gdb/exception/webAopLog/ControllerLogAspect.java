package com.anyview.gdb.exception.webAopLog;

import com.anyview.gdb.exception.webAopLog.Logger.XdbControllerLogger;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

/**
 * @author 欧家骏
 * controllerAop日志切面
 */
@Aspect
@Component
@Slf4j
public class ControllerLogAspect {

    @Pointcut("@annotation(com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog)")
    public void xdbControllerLog(){}

    @Around("xdbControllerLog()")
    public Object doAround(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        return new XdbControllerLogger().doAopLog(proceedingJoinPoint);
    }

}
