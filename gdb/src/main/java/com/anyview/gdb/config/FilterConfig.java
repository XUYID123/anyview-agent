//package com.anyview.gdb.config;
//
//import com.anyview.gdb.filter.ReplaceStreamFilter;
//import org.springframework.boot.web.servlet.FilterRegistrationBean;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import javax.servlet.Filter;
//
///**
// * @author 廖永祺
// * @date 2025/9/2 23:20
// */
//@Configuration
//public class FilterConfig {
//
//    /**
//     * 注册过滤器
//     */
//    @Bean
//    public FilterRegistrationBean someFilterRegistration() {
//        FilterRegistrationBean registration = new FilterRegistrationBean();
//        registration.setFilter(replaceStreamFilter());
//        registration.addUrlPatterns("/*");
//        registration.setName("streamFilter");
//        return registration;
//    }
//
//    @Bean(name = "replaceStreamFilter")
//    public Filter replaceStreamFilter() {
//        return new ReplaceStreamFilter();
//    }
//}
