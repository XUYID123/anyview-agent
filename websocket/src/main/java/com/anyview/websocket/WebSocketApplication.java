package com.anyview.websocket;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @author linjz
 */
@SpringBootApplication(scanBasePackages = "com.anyview")
@MapperScan(basePackages = {"com.anyview.dao", "com.anyview.websocket.dao"})
@EnableDiscoveryClient // nacos服务发现
@EnableFeignClients
public class WebSocketApplication {
    public static void main(String[] args) {
        SpringApplication.run(WebSocketApplication.class, args);
    }
}
