package com.anyview.exercise;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.web.servlet.MultipartAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@EnableTransactionManagement
@EnableDiscoveryClient//nacos
@SpringBootApplication(exclude = {MultipartAutoConfiguration.class})
@MapperScan(basePackages = {"com.anyview.dao", "com.anyview.exercise.dao"})
@EnableAsync
@EnableScheduling
public class ExerciseApplication {



	public static void main(String[] args) {
		SpringApplication.run(ExerciseApplication.class, args);
		//防止发送邮件的附件名过长而导致乱码
		System.getProperties().setProperty("mail.mime.splitlongparameters", "false");
	}

}
