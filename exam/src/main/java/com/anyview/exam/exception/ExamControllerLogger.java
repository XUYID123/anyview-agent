package com.anyview.exam.exception;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.google.gson.Gson;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.Objects;

/**
 * @author Makonike
 * @date 2022-03-27 21:46
 **/
@Slf4j
public class ExamControllerLogger {

    public void doExceptionLog(JoinPoint joinPoint, Exception exception) {
        String className = joinPoint.getTarget().getClass().getName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        log.info("========================================== Start ==========================================");
        log.info("Exception Message :" + exception.getMessage());
        log.info("Class Name        :" + className);
        log.info("Method Name       :" + methodName);
        log.info("Args              :");
        for (Object arg : args) {
            log.info(arg.toString());
        }
        log.info("=========================================== End ===========================================");
    }

    /**
     * aop日志打印
     * @param proceedingJoinPoint 环绕切点
     * @return the result of proceeding
     */
    public Object doAopLog(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {

        // 获取方法请求
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = Objects.requireNonNull(attributes).getRequest();
        // 获取当前用户信息
        UserInfo currentUser = null;
        try {
            currentUser = CurrentUserInfo.get();
        } catch (Exception e) {
            currentUser = new UserInfo("sys");
            currentUser.setId(0L);
        }
        // 获取 @WebLog 注解的描述信息
        String methodDescription = getAspectLogDescription(proceedingJoinPoint);
        // 打印请求相关参数
        log.info("========================================== Start ==========================================");
        // 打印请求 url
        log.info("URL            : {}", request.getRequestURL().toString());
        // 打印描述信息
        log.info("Description    : {}", methodDescription);
        // 打印 Http method
        log.info("HTTP Method    : {}", request.getMethod());
        // 打印调用 controller 的全路径以及执行方法
        log.info("Class Method   : {}.{}", proceedingJoinPoint.getSignature().getDeclaringTypeName(), proceedingJoinPoint.getSignature().getName());
        // 打印请求的 IP
        log.info("IP             : {}", request.getRemoteAddr());
        // 打印请求的用户信息
        log.info("User           : {}","姓名:" + currentUser.getName() + ",ID:" + currentUser.getId());
        // 打印请求入参，这一行可能会导致堆栈溢出
//        log.info("Request Args   : {}", new Gson().toJson(proceedingJoinPoint.getArgs()));
        // 执行Target方法
        long startTime = System.currentTimeMillis();
        Object result = proceedingJoinPoint.proceed();
        // 打印出参
//        log.info("Response Args  : {}", new Gson().toJson(result));
        // 打印耗时
        log.info("Time-Consuming : {}ms",System.currentTimeMillis() - startTime);
        // 方法结束分割
        log.info("=========================================== End ===========================================");
        return result;
    }


    /**
     * 获取切面注解的描述
     * @param proceedingJoinPoint 切点
     * @return 切面描述信息
     * @throws Exception 异常
     */
    public String getAspectLogDescription(ProceedingJoinPoint proceedingJoinPoint) throws Exception {
        String targetName = proceedingJoinPoint.getTarget().getClass().getName();
        String methodName = proceedingJoinPoint.getSignature().getName();
        Object[] arguments = proceedingJoinPoint.getArgs();
        Class<?> targetClass = Class.forName(targetName);
        Method[] methods = targetClass.getMethods();
        StringBuilder description = new StringBuilder();
        for (Method method : methods) {
            if (method.getName().equals(methodName)) {
                Class<?>[] classes = method.getParameterTypes();
                if (classes.length == arguments.length) {
                    description.append(method.getAnnotation(ExamControllerLog.class).description());
                    break;
                }
            }
        }
        return description.toString();
    }
}
