package com.anyview.gateway.config;

import org.springframework.context.annotation.Configuration;

import java.io.Serializable;
import java.util.Properties;

/**
 * @author Makonike
 * @date 2022-10-05 17:22
 **/
@Configuration
public class WebSocketProperties extends Properties {
    private static final long serialVersionUID = -7568982050310381466L;

    private String nacosServerAddress;

    private String nacosNamespace;

    private Service service;

    public static class Service implements Serializable {

        private static final long serialVersionUID = 4470917617306041628L;

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public Service getService() {
        return service;
    }
}
