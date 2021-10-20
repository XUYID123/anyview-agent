package com.anyview.gdb.interceptor;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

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

    @Around(value = "beforePointcutDebugController()")
    public Object beforeDebugController(ProceedingJoinPoint pjp) {
        Object result = null;
        if(!INIT_METHOD_NAME.equals(pjp.getSignature().getName()) && !RELEASE_METHOD_NAME.equals(pjp.getSignature().getName())){
            String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
            CodeServiceWithCache codeServiceWithCache = DebugController.SID_CODESERVICE_WITH_CACHE.get(sId);
            if(codeServiceWithCache != null) {
                codeServiceWithCache.setCreateOrChangeTime(System.currentTimeMillis());
                DebugController.SID_CODESERVICE_WITH_CACHE.put(sId,codeServiceWithCache);
                log.info("http-gdb-[{}]：刷新codeService缓存时间",sId);
            } else {
                //对于空数据返回数据过期状态码
                return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DATA_OUTDATED.getCode(),
                        ResultCodeEnum.XDB_DATA_OUTDATED.getMessage());
            }
        }
        try {
            result = pjp.proceed(pjp.getArgs());
        } catch (Throwable e) {
            log.error("Aspect Error:",e);
        }
        return result;
    }
}
