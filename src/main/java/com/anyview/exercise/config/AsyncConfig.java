package com.anyview.exercise.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 线程池配置
 * @Author hwy
 * @Date 2021/4/23
 */

@Configuration
public class AsyncConfig {

    private final int core = Runtime.getRuntime().availableProcessors();

    /**
     * 固定大小的线程池（CPU密集型，只使用1/2的资源）
     */
    @Bean(name = "fixedThreadExecutor")
    public AsyncTaskExecutor fixedThreadExecutor(){
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("fixed-thread-");
        executor.setCorePoolSize(core/2);
        executor.setMaxPoolSize(core/2+1);
        executor.setQueueCapacity(50);
        executor.setAllowCoreThreadTimeOut(true);
        executor.setKeepAliveSeconds(10);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }

    /**
     * 单线程线程池（顺序执行任务）
     */
    @Bean(name = "singleThreadExecutor")
    public AsyncTaskExecutor singleThreadExecutor(){
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("single-thread-");
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(50);
        executor.setAllowCoreThreadTimeOut(true);
        executor.setKeepAliveSeconds(10);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
