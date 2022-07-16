package com.anyview.scheme.config;

import com.anyview.scheme.interceptor.ExecuteTimeInterceptor;
import com.anyview.scheme.interceptor.UseInfoInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author pyc
 * @date 2020/11/22 13:06
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new UseInfoInterceptor()).addPathPatterns("/**");
		registry.addInterceptor(new ExecuteTimeInterceptor()).addPathPatterns("/**");
	}


}
