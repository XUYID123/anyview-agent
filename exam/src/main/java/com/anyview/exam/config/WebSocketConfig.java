package com.anyview.exam.config;

import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.AccessControlService;
import com.anyview.exam.util.RedisUtil;
import com.anyview.exam.websocket.WebsocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;


/**
 * @Author CZM
 * @create 2020/10/19 20:58
 */
@Configuration
public class WebSocketConfig{

    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    @Autowired
    public void setAccessControlService(AccessControlService accessControlService){
        WebsocketServer.accessControlService=accessControlService;
    }

    @Autowired
    public void setExamWebSocketMessageHandler(ExamWebSocketMessageHandler examWebSocketMessageHandler){
        WebsocketServer.examWebSocketMessageHandler=examWebSocketMessageHandler;
    }

    @Autowired
    public void initCount(RedisUtil redisUtil){
        // 初始化redis连接数，每次启动应用时将全部初始为0
        redisUtil.set(RedisConstants.ONLINE_STUDENT_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_TEACHER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_SCHOOL_MANAGER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_SUPER_MANAGER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
    }
}
