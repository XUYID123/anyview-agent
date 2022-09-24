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

        StringBuilder sb = new StringBuilder();
        // 打印请求相关参数
        sb.append("========================================== Start ==========================================").append("\n");
        // 打印请求 url
        sb.append("URL            : ").append(request.getRequestURL().toString()).append("\n");
        // 打印描述信息
        sb.append("Description    : ").append(methodDescription).append("\n");
        // 打印 Http method
        sb.append("HTTP Method    : {}").append(request.getMethod()).append("\n");
        // 打印调用 controller 的全路径以及执行方法
        sb.append("Class Method   : ").append(proceedingJoinPoint.getSignature().getDeclaringTypeName()).append(".").append(proceedingJoinPoint.getSignature().getName()).append("\n");
        // 打印请求的 IP
        sb.append("IP             : ").append(request.getRemoteAddr()).append("\n");
        // 打印请求的用户信息
        sb.append("User           : 姓名:").append(currentUser.getName()).append(",ID:").append(currentUser.getId()).append("\n");
        // 打印请求入参
        sb.append("Request Args   : ").append(new Gson().toJson(proceedingJoinPoint.getArgs())).append("\n");

        // 执行Target方法
        long startTime = System.currentTimeMillis();
        Object result = proceedingJoinPoint.proceed();

        // 打印出参
        sb.append("Response Args  : ").append(new Gson().toJson(result)).append("\n");
        // 打印耗时
        sb.append("Time-Consuming : ").append(System.currentTimeMillis() - startTime).append("ms").append("\n");
        // 方法结束分割
        sb.append("=========================================== End ===========================================").append("\n");
        log.info(sb.toString());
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
