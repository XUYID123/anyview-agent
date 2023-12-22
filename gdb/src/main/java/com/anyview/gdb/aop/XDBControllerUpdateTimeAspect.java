package com.anyview.gdb.aop;

import com.anyview.gdb.exception.webAopLog.Logger.XdbControllerLogger;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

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
        return doUpdate(proceedingJoinPoint);
    }

    public Object doUpdate(ProceedingJoinPoint proceedingJoinPoint) throws Throwable{
        updateHandlerLastOperateTime(createCodeHandlerIdOfCurrentUser());
        return proceedingJoinPoint.proceed();
    }

    @Pointcut("@annotation(com.anyview.gdb.aop.annotation.UpdateLastDebugTime)")
    public void updateXdbLastDebugTime(){}

    /**
     * 更新CodeHandler中上一次调试时间
     * @param proceedingJoinPoint
     * @return
     * @throws Throwable
     */
    @Around("updateXdbLastDebugTime()")
    public Object doUpdateLastDebugTime(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        updateLastDebugTime(createCodeHandlerIdOfCurrentUser());
        return proceedingJoinPoint.proceed();
    }
}
