package com.anyview.gdb.aop;

import com.anyview.gdb.exception.webAopLog.Logger.XdbControllerLogger;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.updateHandlerLastOperateTime;

/**
 * @author ojj
 */
@Aspect
@Component
@Slf4j
public class XDBControllerUpdateTimeAspect {
    @Pointcut("@annotation(com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime)")
    public void updateXdbLastOperateTime(){}

    @Around("updateXdbLastOperateTime()")
    public Object doAround(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        return new XdbControllerLogger().doAopLog(proceedingJoinPoint);
    }

    public Object doUpdate(ProceedingJoinPoint proceedingJoinPoint) throws Throwable{
        updateHandlerLastOperateTime(createCodeHandlerIdOfCurrentUser());
        return proceedingJoinPoint.proceed();
    }

}
