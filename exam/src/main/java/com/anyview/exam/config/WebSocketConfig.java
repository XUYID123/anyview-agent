package com.anyview.exam.config;

import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.AccessControlService;
import com.anyview.exam.websocket.WebsocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;


/**
 * @author CZM & Makonike
 * @date 2020/10/19 20:58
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
}
