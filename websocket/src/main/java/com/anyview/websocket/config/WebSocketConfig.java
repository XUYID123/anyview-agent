package com.anyview.websocket.config;

import com.anyview.websocket.handler.WebSocketMessageHandler;
import com.anyview.websocket.service.AccessControlService;
import com.anyview.websocket.server.WebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;



/**
 * @author linjz
 */
@Configuration
public class WebSocketConfig {

    /**
     * ServerEndpointExporter 作用
     * 如果是你采用springboot内置容器启动项目的，则需要配置一个Bean。如果是采用外部的容器，则可以不需要配置。
     * 这个Bean会自动注册使用@ServerEndpoint注解声明的websocket endpoint
     *
     * @return
     */
    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    @Autowired
    public void setAccessControlService(AccessControlService accessControlService){
        WebSocketServer.accessControlService=accessControlService;
    }

    @Autowired
    public void setWebSocketMessageHandler(WebSocketMessageHandler webSocketMessageHandler){
        WebSocketServer.WebSocketMessageHandler=webSocketMessageHandler;
    }

}
