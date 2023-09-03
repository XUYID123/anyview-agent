package com.anyview.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.CrossOrigin;

import javax.servlet.ServletContext;

@SpringBootApplication              // 当前包(com.anyview.user)下的所有包
@MapperScan(basePackages = {"com.anyview.dao","com.anyview.user.dao"})        // mapper扫描(在basic包)
@EnableDiscoveryClient
@EnableTransactionManagement        // 开启事务支持
public class UserApplication {

    public static void main(String[] args) {
        System.out.println("当前部署路径: " + SpringApplication.run(UserApplication.class, args).getBean(ServletContext.class).getRealPath("/"));
    }

}

