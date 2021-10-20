package com.anyview.exam.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * @author junfu
 * @description
 * @date 2021/10/16 10:17
 */
@Slf4j
public class RedisPublisher {

    public static RedisTemplate<String,Object> redisTemplate;

    public static void publish(String channel,String message){
        log.info("推送到channel：{}消息",channel);
        redisTemplate.convertAndSend(channel,message);
    }
}
