package com.anyview.exam.task;

import com.anyview.exam.websocket.WebsocketServer;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用于定时扫描清除参与session
 *
 * @author Makonike
 * @date 2022-07-15 16:52
 **/
@Slf4j
@Component
public class CleanTask {

    /**
     * 清理残余session
     */
    @XxlJob("cleanUpSessionJobHandler")
    public void cleanSession() {
        log.info("清除残余Session...");
        WebsocketServer.cleanSession();
    }
}



