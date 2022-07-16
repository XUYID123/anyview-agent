package com.anyview.exercise.config;

import com.anyview.exercise.interceptor.UserInfoInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author xql
 * @date 2021.5.5
 */
@Configuration
@Slf4j
public class WebConfig implements WebMvcConfigurer {

    @Value("${detection.location}")
    private String LOCATION;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new UserInfoInterceptor()).addPathPatterns("/**").excludePathPatterns("/detection-file/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        //检测报告路径映射
        registry.addResourceHandler("/**").addResourceLocations(LOCATION);
    }
}
