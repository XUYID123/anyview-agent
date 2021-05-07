package com.anyview.exercise.config;

import com.anyview.exercise.interceptor.UserInfoInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author xql
 * @date 2021.5.5
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new UserInfoInterceptor()).addPathPatterns("/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        //检测报告路径映射
        registry.addResourceHandler("/detection-file/**").addResourceLocations("file:/var/my_anyview1/detection-file/");
        WebMvcConfigurer.super.addResourceHandlers(registry);
    }
}
