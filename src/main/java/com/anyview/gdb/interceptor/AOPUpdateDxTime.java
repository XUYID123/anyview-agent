package com.anyview.gdb.interceptor;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @author junfu
 * @description
 * @date 2021/9/11 1:46
 */
@Component
@Aspect
@Order(0)
@Slf4j
public class AOPUpdateDxTime {

    @Pointcut(value = "execution(* com.anyview.gdb.controller.DebugController.nextStep(..)) || execution(* com.anyview.gdb.controller.DebugController.changeBreakPoint(..))")
    private void beforePointcutNextStep(){}

    @Around(value = "beforePointcutNextStep()")
    public Object nextStep(ProceedingJoinPoint pjp) {
        Map<String, Long> sidDx = DebugController.SID_DX;
        String sId= DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        Object result = null;
        try {
            result = pjp.proceed(pjp.getArgs());
            if(sidDx.containsKey(sId)) {
                sidDx.put(sId,System.currentTimeMillis());
                log.info("http-gdb-[{}]：刷新Dx存活时间",sId);
            } else {
                //对于空数据返回数据过期状态码
                return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getCode(),
                        ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
            }
        } catch (Throwable e) {
            log.error("Aspect Error:",e);
        }
        return result;
    }
}
