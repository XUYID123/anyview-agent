package com.anyview.gdb.controller;

import com.anyview.debugger.core.Debugger;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.utils.Killer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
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

    private static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = Executors.newScheduledThreadPool(1);

//    private static final Long CACHE_DX_TIMESTAMP = TimeUnit.MINUTES.toMillis(30);
//
//    private static final Long CACHE_CODE_SERVICE_TIMESTAMP = TimeUnit.MINUTES.toMillis(40);

//    public static void releaseDx(){
//        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
//            StringBuilder errorTip = new StringBuilder();
//            errorTip.append("\n-------------------Dx数据报告-------------------\n");
//            errorTip.append("当前Dx数量:").append(DebugController.SID_DX.size()).append("\n");
//            int removeNum = 0;
//
//            for(Map.Entry<String,Long> studentIdToDx : DebugController.SID_DX.entrySet()){
//                if(System.currentTimeMillis() - studentIdToDx.getValue() >= CACHE_DX_TIMESTAMP){
//                    String studentId = studentIdToDx.getKey();
//                    DebugController.SID_DX.remove(studentId);
//                    removeNum++;
//                }
//            }
//            errorTip.append("过期数量(已清除):").append(removeNum).append("\n");
//            log.info(errorTip.toString());
//        },0,2, TimeUnit.MINUTES);
//    }

    public static void releaseCodeService(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            StringBuilder errorTip = new StringBuilder();
            errorTip.append("\n-------------------CODE_SERVICE数据报告-------------------\n");
            int removeNum = 0;
            int totalNum = 0;

            for (Map.Entry<Integer, Map<String, Debugger>> languageIdToMap : DebugController.LANGUAGE_ID_TO_TOKEN_TO_DEBUGGER.entrySet()) {
                totalNum += languageIdToMap.getValue().size();
                Map<String, Debugger> tokenToDebuggerMap = languageIdToMap.getValue();
                for (Map.Entry<String, Debugger> tokenToDebugger : tokenToDebuggerMap.entrySet()) {
                    //debug资源超时
                    Debugger debugger = tokenToDebugger.getValue();
                    if(debugger.isDebuggerOutDated()) {
                        tokenToDebuggerMap.remove(tokenToDebugger.getKey()).releaseDebug();
                    }
                    //调试超时
                    debugger.judgeDxOutDatedAndReleaseDx();
                }
            }
            errorTip.append("当前CODE_SERVICE数量:").append(totalNum).append("\n");
            errorTip.append("过期数量(已清除):").append(removeNum).append("\n");
            log.info(errorTip.toString());
        },0,2,TimeUnit.MINUTES);

    }

//    public static void cleanFileAndCodeService(String studentIdInMd5Hex) {
//        log.info("正在清除学生[{}]文件和数据",studentIdInMd5Hex);
//        DebugController.SID_CODESERVICE_WITH_CACHE.remove(studentIdInMd5Hex);
//        //删除该用户文件
//        String path = "/var/my_anyview1/linux_any/" + studentIdInMd5Hex;
//        File filePath = new File(path);
//        try {
//            FileUtils.deleteDirectory(filePath);
//        } catch (IOException e) {
//            log.error("文件删除[{}]失败:", filePath.getName());
//            log.error("ERROR FOUND:", e);
//        }
//        Killer.KILLER_THREAD_POOL.submit(new Killer(studentIdInMd5Hex));
//        log.info("清除学生[{}]文件和数据完毕",studentIdInMd5Hex);
//    }
}
