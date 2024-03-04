package com.anyview.gdb.aop;

import com.anyview.entity.Exercise;
import com.anyview.gdb.exception.webAopLog.Logger.XdbControllerLogger;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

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


    /**
     *
     * 在更新exercise的时候 加入ip地址
     */
    @Pointcut("execution(int com.anyview.dao.ExerciseDao.saveExercise1())")
    public void updateExerciseToAddIp(){}


    @Resource
    private RedisTemplate redisTemplate;

    @Around("updateExerciseToAddIp()")
    @Transactional
    public Object updateExerciseToAddIp(ProceedingJoinPoint pjp) throws Throwable {
        //需要：实现两个账户任意转账操作，并对每次转账操作在数据库中进行留痕

        for (Object arg : pjp.getArgs()) {
            if (arg.getClass()==Exercise.class){
               arg = (Exercise) arg;
               ((Exercise) arg).setIp(String.valueOf(redisTemplate.opsForValue().get( ((Exercise) arg).getSid() )));
            }
        }
        return pjp.proceed();

    }






}
