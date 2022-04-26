package com.anyview.scheme;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.client.RestTemplate;
import org.springframework.cloud.openfeign.EnableFeignClients;

import javax.servlet.ServletContext;

@Slf4j
@EnableAsync
@EnableDiscoveryClient
@SpringBootApplication(scanBasePackages = "com.anyview")
@MapperScan("com.anyview.dao")
@EnableTransactionManagement        // 开启事务支持
@EnableFeignClients
public class SchemeApplication {

	public static void main(String[] args) {
	    log.info("当前部署路径: " + SpringApplication.run(SchemeApplication.class, args).getBean(ServletContext.class).getRealPath("/"));
	}

	@Bean
	public RestTemplate restTemplate(){
		return new RestTemplate();
	}
}
