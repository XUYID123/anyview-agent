package com.anyview.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

/**
 * @author Makonike
 * @date 2022-10-05 17:22
 **/
@ConfigurationProperties(prefix = "websocket")
@Configuration
public class WebSocketProperties extends Properties {

    private static final long serialVersionUID = -7568982050310381466L;

    @Value("${websocket.service.name}")
    private String serviceName;

    public String getServiceName() {
        return serviceName;
    }
}
