package com.anyview.gdb.config;

import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.service.impl.StudentServiceImpl;
import com.anyview.gdb.websocket.WebsocketEndpoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;
import org.springframework.web.util.WebAppRootListener;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;

/**
 * @Maintainer lrd
 */
@Configuration
public class WebsocketConfiguration  implements ServletContextInitializer {
    @Bean
    public ServerEndpointExporter serverEndpointExporter(){
        return  new ServerEndpointExporter();
    }

    @Autowired
    public void setAccessControlService(AccessControlService accessControlService){
        WebsocketEndpoint.accessControlService=accessControlService;
    }

    @Autowired
    public void setAccessControlService(StudentServiceImpl studentService){
        WebsocketEndpoint.studentService = studentService;
    }

    @Override
    public void onStartup(ServletContext servletContext) {
        servletContext.addListener(WebAppRootListener.class);
        servletContext.setInitParameter("org.apache.tomcat.websocket.textBufferSize","16384");
        servletContext.setInitParameter("org.apache.tomcat.websocket.binaryBufferSize","16384");
    }
}
