package com.anyview.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.servlet.ServletContext;

@SpringBootApplication              // 当前包(com.anyview.user)下的所有包
@MapperScan("com.anyview.dao")        // mapper扫描(在basic包)
@EnableDiscoveryClient
@EnableTransactionManagement        // 开启事务支持
public class UserApplication {

	public static void main(String[] args) {
		System.out.println("当前部署路径: " + SpringApplication.run(UserApplication.class, args).getBean(ServletContext.class).getRealPath("/"));
	}

}
