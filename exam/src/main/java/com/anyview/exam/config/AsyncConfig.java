package com.anyview.exam.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * @author HONOR
 * @date 2023/2/12 17:18
 */
@Configuration
public class AsyncConfig {
    private final int core = Runtime.getRuntime().availableProcessors();

    @Bean("detectionExecutor")
    public ThreadPoolExecutor detectionExecutor(){
        ThreadPoolExecutor executor = new ThreadPoolExecutor(core/2,(core/2+1),10, TimeUnit.SECONDS,new LinkedBlockingQueue<>(100),new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
