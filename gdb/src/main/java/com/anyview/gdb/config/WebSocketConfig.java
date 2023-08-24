package com.anyview.gdb.config;

import com.anyview.gdb.handler.XdbWebsocketHandler;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.websocket.WebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

@Configuration
public class WebSocketConfig {

    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    @Autowired
    public void setAccessControlService(AccessControlService accessControlService) {
        WebSocketServer.accessControlService = accessControlService;
    }

    @Autowired
    public void setXdbWebsocketHandler(XdbWebsocketHandler xdbWebsocketHandler) {
        WebSocketServer.xdbWebsocketHandler = xdbWebsocketHandler;
    }

}
