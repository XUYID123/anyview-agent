package com.anyview.exam.exception;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

/**
 * @author Makonike
 * @date 2022-03-27 21:53
 **/
@Aspect
@Component
@Slf4j
public class ControllerLogAspect {

    @Pointcut("@annotation(com.anyview.exam.exception.ExamControllerLog)")
    public void examControllerLog(){}

    @Around("examControllerLog()")
    public Object doAround(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        return new ExamControllerLogger().doAopLog(proceedingJoinPoint);
    }

    @AfterThrowing(value = "examControllerLog()", throwing = "exception")
    public void doCatch(JoinPoint joinPoint, Exception exception) {

        new ExamControllerLogger().doExceptionLog(joinPoint, exception);
    }
}
