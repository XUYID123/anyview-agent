package com.anyview.gdb.interceptor;

import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.exception.LackOfSourceException;
import com.anyview.gdb.exception.LackOfSourceException;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.Stack;

/**
 * @author junfu
 * @description
 * @date 2021/9/11 1:02
 */
@Component
@Aspect
@Order(-1)
@Slf4j
public class AOPUpdateCodeServiceTime {

    private static final String INIT_METHOD_NAME="initDebug";

    private static final String RELEASE_METHOD_NAME="releaseCodeService";

    @Pointcut(value = "execution(* com.anyview.gdb.controller.DebugController.*(..))")
    private void beforePointcutDebugController(){}

    @Before(value = "beforePointcutDebugController()")
    public void beforeDebugController(JoinPoint joinPoint){
        if(!INIT_METHOD_NAME.equals(joinPoint.getSignature().getName()) || !RELEASE_METHOD_NAME.equals(joinPoint.getSignature().getName())){
            Map<String, CodeServiceWithCache> sidCodeserviceWithCache = DebugController.SID_CODESERVICE_WITH_CACHE;
            String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
            CodeServiceWithCache codeServiceWithCache = sidCodeserviceWithCache.get(sId);
            if(codeServiceWithCache!=null) {
                codeServiceWithCache.setCreateOrChangeTime(System.currentTimeMillis());
                sidCodeserviceWithCache.put(sId,codeServiceWithCache);
                log.info("http-gdb-[{}]：刷新codeService缓存时间",sId);
            }
        }
    }
}
