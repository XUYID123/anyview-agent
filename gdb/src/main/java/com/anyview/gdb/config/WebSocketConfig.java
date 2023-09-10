package com.anyview.gdb.config;

import com.anyview.gdb.handler.XdbWebsocketHandler;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.websocket.WebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;
import org.springframework.web.util.WebAppRootListener;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;

@Configuration
public class WebSocketConfig implements ServletContextInitializer {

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

    /**
     * 修改websocket传输的长度限制，以便gdb传输长字符串
     * @param servletContext
     * @throws ServletException
     */
    @Override
    public void onStartup(ServletContext servletContext) {
        servletContext.addListener(WebAppRootListener.class);
        servletContext.setInitParameter("org.apache.tomcat.websocket.textBufferSize","48000");
        servletContext.setInitParameter("org.apache.tomcat.websocket.binaryBufferSize","48000");
    }


}
