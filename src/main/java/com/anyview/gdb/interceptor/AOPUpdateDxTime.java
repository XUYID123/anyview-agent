package com.anyview.gdb.interceptor;

import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.exception.LackOfSourceException;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Date;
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

    @Pointcut(value = "execution(* com.anyview.gdb.controller.DebugController.nextStep(..))")
    private void beforePointcutNextStep(){}

    @Before(value = "beforePointcutNextStep()")
    public void beforeNextStep(){
        Map<String, Long> sidDx = DebugController.SID_DX;
        String sId= DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        if(sidDx.containsKey(sId)) {
            sidDx.put(sId,System.currentTimeMillis());
            log.info("http-gdb-[{}]：刷新Dx存活时间",sId);
        }else {
            throw new LackOfSourceException("缺少调试相关资源，请尝试重新登录！如未解决请联系管理员");
        }
    }
}
