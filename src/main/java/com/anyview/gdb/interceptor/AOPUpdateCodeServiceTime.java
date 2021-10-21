package com.anyview.gdb.interceptor;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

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
        if(!INIT_METHOD_NAME.equals(joinPoint.getSignature().getName()) && !RELEASE_METHOD_NAME.equals(joinPoint.getSignature().getName())){
            Map<String, CodeServiceWithCache> sidCodeServiceWithCache = DebugController.SID_CODESERVICE_WITH_CACHE;
            String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
            CodeServiceWithCache codeServiceWithCache = sidCodeServiceWithCache.get(sId);
            if(codeServiceWithCache!=null) {
                codeServiceWithCache.setCreateOrChangeTime(System.currentTimeMillis());
                sidCodeServiceWithCache.put(sId,codeServiceWithCache);
                log.info("http-gdb-[{}]：刷新codeService缓存时间",sId);
            }
        }
    }
}
