package com.anyview.gdb.utils;

import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author junfu
 * @description
 * @date 2021/9/10 17:53
 */
@Slf4j
public class ReleaseSource {

    private static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = Executors.newScheduledThreadPool(2);

    private static final Long CACHE_DX_TIMESTAMP = 15*60*1000L;

    private static final Long CACHE_CODESERVICE_TIMESTAMP = 120*60*1000L;

    public static void releaseDx(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            log.info("http-gdb：定时清除过期的Dx进程");
            for(Map.Entry<String,Long> dx:DebugController.SID_DX.entrySet()){
                if(System.currentTimeMillis() - dx.getValue() >= CACHE_DX_TIMESTAMP){
                    String sId = dx.getKey();
                    log.info("http-gdb-[{}]：用户在规定时间未进行调试相关操作，系统杀死dx进程",sId);
                    DebugController.SID_CODESERVICE_WITH_CACHE.get(sId).getCodeService().quitDebug();
                    DebugController.SID_DX.remove(dx.getKey());
                }
            }
            log.info("http-gdb：定时清除过期的Dx进程完毕");
        },0,60*2, TimeUnit.SECONDS);
    }

    public static void releaseCodeService(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            log.info("http-gdb：定时清除过期的CodeService");
            for (Map.Entry<String, CodeServiceWithCache> stringCodeServiceWithCacheEntry : DebugController.SID_CODESERVICE_WITH_CACHE.entrySet()) {
                if(System.currentTimeMillis()
                        - stringCodeServiceWithCacheEntry.getValue().getCreateOrChangeTime()
                        >= CACHE_CODESERVICE_TIMESTAMP){
                    String sId = stringCodeServiceWithCacheEntry.getKey();
                    log.info("http-gdb-[{}]：用户在规定时间未进行gdb相关操作，系统清除该用户codeService",sId);
                    DebugController.SID_CODESERVICE_WITH_CACHE
                            .remove(sId);
                }
            }
            log.info("http-gdb：定时清除过期的CodeService完毕");
        },0,60*2,TimeUnit.SECONDS);
    }
}
