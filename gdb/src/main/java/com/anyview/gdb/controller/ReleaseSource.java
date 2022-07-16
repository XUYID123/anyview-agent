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

            int removeNum = 0;
            int totalNum = 0;
            // 记录之前的数值,若无变动则不进行重复次的日志输出
            int preRemoveNum = removeNum;
            int preTotalNum = totalNum;
            // 清楚过期handler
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
            // 若数值无变化,则不进行重复次的日志输出
            if(preRemoveNum == removeNum && preTotalNum == totalNum){
                return;
            }
            String errorTip = "\n-------------------CODE_HANDLER数据报告-------------------\n" +
                    "当前CodeHandler数量:" + totalNum + "\n" +
                    "过期数量(已清除):" + removeNum + "\n";
            log.info(errorTip);
        },0,2,TimeUnit.MINUTES);

    }
}
