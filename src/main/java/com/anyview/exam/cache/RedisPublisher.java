package com.anyview.exam.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * TODO: 废弃
 * @author junfu
 * @description
 * @date 2021/10/16 10:17
 */
@Slf4j
@Component
@Deprecated
public class RedisPublisher {

    @Autowired
    public RedisTemplate<String,Object> redisTemplate;

    public void publish(String channel,String message){
//        log.info("推送到channel：{}消息",channel);
//        redisTemplate.convertAndSend(channel,message);
    }
}
