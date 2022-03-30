package com.anyview.gdb.exception.webAopLog.Logger;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.google.gson.Gson;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Objects;


/**
 * Xdb相关接口日志打印
 * @author 欧家骏
 */
@Slf4j
public class XdbControllerLogger {

    /**
     * Aop日志打印
     * @param proceedingJoinPoint 环绕切点
     * @return 返回
     * @throws Throwable 异常
     */
    public Object doAopLog(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        // 获取方法请求
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = Objects.requireNonNull(attributes).getRequest();
        // 获取当前用户信息
        UserInfo currentUser = CurrentUserInfo.get();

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
        // 打印请求入参
        log.info("Request Args   : {}", new Gson().toJson(proceedingJoinPoint.getArgs()));

        // 执行Target方法
        long startTime = System.currentTimeMillis();
        Object result = proceedingJoinPoint.proceed();


        // 打印出参
        log.info("Response Args  : {}", new Gson().toJson(result));
        // 打印耗时
        log.info("Time-Consuming : {}ms",System.currentTimeMillis() - startTime);
        // 方法结束分割
        log.info("=========================================== End ===========================================");

        return result;
    }

    /**
     * 获取切面注解的描述
     *
     * @param proceedingJoinPoint 切点
     * @return 描述信息
     * @throws Exception 异常
     */
    public String getAspectLogDescription(ProceedingJoinPoint proceedingJoinPoint)
            throws Exception {
        String targetName = proceedingJoinPoint.getTarget().getClass().getName();
        String methodName = proceedingJoinPoint.getSignature().getName();
        Object[] arguments = proceedingJoinPoint.getArgs();
        Class<?> targetClass = Class.forName(targetName);
        Method[] methods = targetClass.getMethods();
        StringBuilder description = new StringBuilder();
        for (Method method : methods) {
            if (method.getName().equals(methodName)) {
                Class<?>[] clazzs = method.getParameterTypes();
                if (clazzs.length == arguments.length) {
                    description.append(method.getAnnotation(XdbControllerLog.class).description());
                    break;
                }
            }
        }
        return description.toString();
    }
}
