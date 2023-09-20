package com.anyview.gdb.event;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.alibaba.fastjson.JSON;
import com.anyview.constants.HashRingConstant;
import com.anyview.constants.MessageTypeEnum;
import com.anyview.hashring.ConsistentHashingMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 监听服务下线的处理器
 * @author Makonike,kyr
 * @date 2023-09-18
 **/
@Component
public class ServerDownEventHandler implements ApplicationListener<ContextClosedEvent> {

    @Resource
    private NacosDiscoveryProperties nacosDiscoveryProperties;

    private static final Logger logger = LoggerFactory.getLogger(ServerDownEventHandler.class);

    final StringRedisTemplate stringRedisTemplate;

    public ServerDownEventHandler(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent contextClosedEvent) {
        logger.info("本机IP：{}", nacosDiscoveryProperties.getIp());
        logger.debug("当前 XDB 实例 - 准备下线 {}", contextClosedEvent.getApplicationContext().getDisplayName());
        logger.info("Redis 发布服务下线消息，通知网关移除相关节点");
        stringRedisTemplate.convertAndSend(HashRingConstant.REDIS_TOPIC_CHANNEL,
                JSON.toJSONString(ConsistentHashingMessage.toUserOrServerMessage(
                        MessageTypeEnum.FOR_SERVER, HashRingConstant.SERVER_DOWN_MESSAGE, nacosDiscoveryProperties.getIp()))
        );
    }
}

