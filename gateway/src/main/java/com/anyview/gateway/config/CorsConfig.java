package com.anyview.gateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * 跨域配置
 * @author CZM
 * @date 2020/10/28
 */
@Configuration
public class CorsConfig {

    private static final Logger logger = LoggerFactory.getLogger(CorsConfig.class);

    @Bean
    public CorsWebFilter corsFilter() {
        logger.debug("配置 CORS");
        //org.springframework.web.cors.reactive.CorsConfigurationSource的实现类
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        //跨域配置类
        CorsConfiguration corsConfiguration = new CorsConfiguration();
        // 配置跨域
        //允许哪些头跨域
        corsConfiguration.addAllowedHeader("*");
        //允许哪些请求跨域
        corsConfiguration.addAllowedMethod("*");
        //允许哪些请求来源跨域 如果不实用*，可以配置多个添加请求来源
        corsConfiguration.addAllowedOrigin("*");
        //是否允许携带cookie进行跨域
        corsConfiguration.setAllowCredentials(true);
        //设置一天只发一次预检请求
        corsConfiguration.setMaxAge(86400L);
        //对接口进行配置，“/*”代表所有，“/**”代表适配的所有接口
        source.registerCorsConfiguration("/**", corsConfiguration);
        return new CorsWebFilter(source);
    }
}
