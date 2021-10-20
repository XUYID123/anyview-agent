package com.anyview.gdb.utils;

import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * @author junfu
 * @description
 * @date 2021/9/10 17:53
 */
@Slf4j
public class ReleaseSource {

    private static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = Executors.newScheduledThreadPool(2);

    private static final Long CACHE_DX_TIMESTAMP = 30*60*1000L;

    private static final Long CACHE_CODE_SERVICE_TIMESTAMP = 120*60*1000L;

    public static void releaseDx(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            log.info("http-gdb：定时清除过期的Dx进程");
            for(Map.Entry<String,Long> studentIdToDx : DebugController.SID_DX.entrySet()){
                if(System.currentTimeMillis() - studentIdToDx.getValue() >= CACHE_DX_TIMESTAMP){
                    String studentId = studentIdToDx.getKey();
                    log.info("http-gdb-[{}]：用户在规定时间未进行调试相关操作，系统杀死dx进程",studentId);
                    DebugController.SID_CODESERVICE_WITH_CACHE.get(studentId).getCodeService().quitDebug();
                }
            }
            log.info("http-gdb：定时清除过期的Dx进程完毕");
        },0,60*2, TimeUnit.SECONDS);
    }

    public static void releaseCodeService(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            log.info("http-gdb：定时清除过期的CodeService");
            for (Map.Entry<String, CodeServiceWithCache> studentIdToCodeService : DebugController.SID_CODESERVICE_WITH_CACHE.entrySet()) {
                if(System.currentTimeMillis() - studentIdToCodeService.getValue().getCreateOrChangeTime()
                        >= CACHE_CODE_SERVICE_TIMESTAMP){
                    String studentIdInMd5Hex = studentIdToCodeService.getKey();
                    cleanFileAndCodeService(studentIdInMd5Hex);
                    log.info("http-gdb-[{}]：用户在规定时间未进行gdb相关操作，系统清除该用户codeService",studentIdInMd5Hex);
                }
            }
            log.info("http-gdb：定时清除过期的CodeService完毕");
        },0,60*2,TimeUnit.SECONDS);
    }

    public static void cleanFileAndCodeService(String studentIdInMd5Hex) {
        DebugController.SID_CODESERVICE_WITH_CACHE.remove(studentIdInMd5Hex);
        //文件夹形式存储一道题目的所有文件
        String path = "/var/my_anyview1/linux_any/" + studentIdInMd5Hex;
        File filePath = new File(path);
        try {
            FileUtils.deleteDirectory(filePath);
        } catch (IOException e) {
            log.error("文件删除[{}]失败:", filePath.getName());
            log.error("ERROR FOUND:", e);
        }
        Killer.KILLER_THREAD_POOL.submit(new Killer(studentIdInMd5Hex));
    }
}
