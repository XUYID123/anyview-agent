package com.anyview.gdb.controller;

import com.anyview.gdb.utils.debugger.core.CodeHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getCodeHandlerContainer;

/**
 * @author junfu
 * @description
 * @date 2021/9/10 17:53
 */
@Slf4j
public class ReleaseSource {

    private static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = Executors.newScheduledThreadPool(1);

    public static void releaseDebugService(){
        SCHEDULED_EXECUTOR_SERVICE.scheduleAtFixedRate(()->{
            StringBuilder errorTip = new StringBuilder();
            errorTip.append("\n-------------------CODE_HANDLER数据报告-------------------\n");
            int removeNum = 0;
            int totalNum = 0;
            Map<String, CodeHandler> codeHandlerMap = getCodeHandlerContainer();
            totalNum += codeHandlerMap.size();
            for (Map.Entry<String, CodeHandler> entry : codeHandlerMap.entrySet()) {
                CodeHandler codeHandler = entry.getValue();
                //handler过期
                if(codeHandler.isHandlerOutDated()) {
                    codeHandlerMap.remove(entry.getKey()).cleanFiles();
                    removeNum++;
                }
                //调试超时
                codeHandler.judgeDebugOutDatedAndReleaseDebug();
            }
            errorTip.append("当前CodeHandler数量:").append(totalNum).append("\n");
            errorTip.append("过期数量(已清除):").append(removeNum).append("\n");
            log.info(errorTip.toString());
        },0,2,TimeUnit.MINUTES);

    }
}
