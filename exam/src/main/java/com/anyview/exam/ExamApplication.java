package com.anyview.exam;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @author Makonike
 */

@EnableDiscoveryClient
@SpringBootApplication(scanBasePackages = "com.anyview")
@MapperScan(basePackages = {"com.anyview.dao", "com.anyview.exam.dao"})
@EnableScheduling //开启定时任务
public class ExamApplication {

	public static void main(String[] args) {
		SpringApplication.run(ExamApplication.class, args);
	}

}
