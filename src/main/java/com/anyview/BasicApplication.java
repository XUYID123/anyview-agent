package com.anyview;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * @author nbzw
 */
@Slf4j
@EnableAsync
@SpringBootApplication
@MapperScan("com.anyview.dao")
@EnableTransactionManagement
public class BasicApplication {
	public static void main(String[] args) {

	}
}
