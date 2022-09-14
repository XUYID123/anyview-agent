package com.anyview.user.config;

import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

/**
 * @author Makonike
 * @date 2022-09-14 14:01
 **/
@Configuration
public class DruidConfig {

    /**
     * 解决druid日志报错：discard long time none received connection:xxx
     * see: https://zhuanlan.zhihu.com/p/368683245
     */
    @PostConstruct
    public void setProperties(){
        System.setProperty("druid.mysql.usePingMethod","false");
    }

}
