package com.anyview.gdb;


import com.anyview.gdb.controller.ReleaseSource;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Slf4j
@SpringBootApplication
@Configuration
@MapperScan({"com.anyview.dao", "com.anyview.service.impl"})
@EnableCaching
@EnableDiscoveryClient
@EnableFeignClients
public class GdbApplication {

    public static void main(String[] args) {

        SpringApplication.run(GdbApplication.class, args);
        // ReleaseSource.releaseDx();
        ReleaseSource.releaseDebugService();

    }
}

