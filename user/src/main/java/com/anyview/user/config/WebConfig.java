package com.anyview.user.config;

import com.anyview.user.interceptor.ExecuteTimeInterceptor;
import com.anyview.user.interceptor.UserInfoInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author pyc
 * @date 2020/11/22 13:31
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new UserInfoInterceptor()).addPathPatterns("/**");
		registry.addInterceptor(new ExecuteTimeInterceptor()).addPathPatterns("/**");
	}
}
